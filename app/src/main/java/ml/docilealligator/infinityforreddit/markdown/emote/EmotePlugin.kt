package ml.docilealligator.infinityforreddit.markdown.emote

import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.MarkwonVisitor
import io.noties.markwon.core.CoreProps
import io.noties.markwon.image.AsyncDrawable
import io.noties.markwon.image.AsyncDrawableLoader
import io.noties.markwon.image.AsyncDrawableScheduler
import io.noties.markwon.image.DrawableUtils
import io.noties.markwon.image.ImageProps
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.markdown.isMarkdownDataSavingEnabled
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.commonmark.node.Link

class EmotePlugin private constructor(
    store: GlideStore? = null,
    private val canShowEmote: Boolean = false,
    private var dataSavingMode: Boolean = false,
    private val disableImagePreview: Boolean = false,
    private var autoplayCommentGif: Boolean = true,
    private val onEmoteClickListener: OnEmoteClickListener = OnEmoteClickListener {},
) : AbstractMarkwonPlugin() {
    private val loader = if (store == null) {
        AsyncDrawableLoader.noOp()
    } else {
        GlideAsyncDrawableLoader(store) { autoplayCommentGif }
    }

    interface GlideStore {
        fun load(drawable: AsyncDrawable): RequestBuilder<Drawable>
        fun cancel(target: Target<*>)
    }

    fun interface OnEmoteClickListener {
        fun onEmoteClick(mediaMetadata: MediaMetadata)
    }

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        builder.setFactory(Emote::class.java, EmoteSpanFactory())
    }

    override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
        builder.asyncDrawableLoader(loader)
    }

    override fun configureVisitor(builder: MarkwonVisitor.Builder) {
        builder.on(Emote::class.java) { visitor, emote ->
            val metadata = emote.mediaMetadata
            val start = visitor.length()
            if ((dataSavingMode && disableImagePreview) || !canShowEmote) {
                val link = Link(metadata.original.url, emote.title)
                visitor.visitChildren(emote)
                CoreProps.LINK_DESTINATION.set(visitor.renderProps(), link.destination)
                visitor.setSpansForNodeOptional(link, start)
                return@on
            }

            val config = visitor.configuration()
            val factory = config.spansFactory().get(Emote::class.java)
            visitor.visitChildren(emote)
            if (factory == null) return@on
            if (visitor.length() == start) visitor.builder().append('\uFFFC')

            val props = visitor.renderProps()
            ImageProps.DESTINATION.set(props, config.imageDestinationProcessor().process(metadata.original.url))
            ImageProps.REPLACEMENT_TEXT_IS_LINK.set(props, emote.parent is Link)
            // RenderProps is reused. Don't inherit a size from an earlier image.
            ImageProps.IMAGE_SIZE.set(props, null)
            visitor.setSpans(start, factory.getSpans(config, props))
            visitor.setSpans(start, object : ClickableSpan() {
                override fun onClick(widget: View) = onEmoteClickListener.onEmoteClick(metadata)
            })
        }
    }

    override fun beforeSetText(textView: TextView, markdown: Spanned) {
        AsyncDrawableScheduler.unschedule(textView)
    }

    override fun afterSetText(textView: TextView) {
        AsyncDrawableScheduler.schedule(textView)
    }

    fun setDataSavingMode(dataSavingMode: Boolean): Boolean {
        if (this.dataSavingMode == dataSavingMode) return false
        this.dataSavingMode = dataSavingMode
        return true
    }

    fun setAutoplayCommentGif(autoplayCommentGif: Boolean) {
        this.autoplayCommentGif = autoplayCommentGif
    }

    private class GlideAsyncDrawableLoader(
        private val store: GlideStore,
        private val autoplay: () -> Boolean,
    ) : AsyncDrawableLoader() {
        private val cache = HashMap<AsyncDrawable, Target<*>>(2)

        override fun load(drawable: AsyncDrawable) {
            val target = AsyncDrawableTarget(drawable)
            cache[drawable] = target
            val request = store.load(drawable)
            (if (autoplay()) request else request.dontAnimate()).into(target)
        }

        override fun cancel(drawable: AsyncDrawable) {
            cache.remove(drawable)?.let(store::cancel)
        }

        override fun placeholder(drawable: AsyncDrawable): Drawable? = null

        private inner class AsyncDrawableTarget(private val drawable: AsyncDrawable) : CustomTarget<Drawable>() {
            override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                if (cache[drawable] !== this) return
                cache.remove(drawable)
                if (!drawable.isAttached) return
                show(resource)
                // Some animated decoders ignore dontAnimate(). Leave their result unstarted.
                if (resource is Animatable && autoplay()) resource.start()
            }

            override fun onLoadStarted(placeholder: Drawable?) {
                if (placeholder != null && drawable.isAttached) show(placeholder)
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                if (cache[drawable] !== this) return
                cache.remove(drawable)
                if (errorDrawable != null && drawable.isAttached) show(errorDrawable)
            }

            private fun show(result: Drawable) {
                DrawableUtils.applyIntrinsicBoundsIfEmpty(result)
                drawable.setResult(result)
            }

            override fun onLoadCleared(placeholder: Drawable?) {
                if (drawable.isAttached) drawable.clearResult()
            }
        }
    }

    companion object {
        @JvmStatic
        fun create(
            baseActivity: BaseActivity,
            embeddedMediaType: Int,
            onEmoteClickListener: OnEmoteClickListener,
        ): EmotePlugin {
            if (baseActivity.isFinishing || baseActivity.isDestroyed) return EmotePlugin()
            val prefs = baseActivity.getDefaultSharedPreferences()
            val saving = baseActivity.isMarkdownDataSavingEnabled()
            return create(
                baseActivity, embeddedMediaType, saving,
                prefs.getBoolean(SharedPreferencesUtils.DISABLE_IMAGE_PREVIEW, false), onEmoteClickListener,
            )
        }

        @JvmStatic
        fun create(
            baseActivity: BaseActivity,
            embeddedMediaType: Int,
            dataSavingMode: Boolean,
            disableImagePreview: Boolean,
            onEmoteClickListener: OnEmoteClickListener,
        ): EmotePlugin {
            // Glide rejects requests bound to a destroyed activity.
            if (baseActivity.isFinishing || baseActivity.isDestroyed) return EmotePlugin()
            val manager = Glide.with(baseActivity)
            val store = object : GlideStore {
                override fun load(drawable: AsyncDrawable) = manager.load(drawable.destination)
                override fun cancel(target: Target<*>) = manager.clear(target)
            }
            return EmotePlugin(
                store, SharedPreferencesUtils.canShowEmote(embeddedMediaType), dataSavingMode, disableImagePreview,
                baseActivity.getDefaultSharedPreferences().getBoolean(SharedPreferencesUtils.AUTOPLAY_COMMENT_GIF, true),
                onEmoteClickListener,
            )
        }
    }
}
