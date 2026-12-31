package ml.docilealligator.infinityforreddit.markdown.imageandgif

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.URLSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterInside
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import io.noties.markwon.Markwon
import io.noties.markwon.recycler.MarkwonAdapter
import jp.wasabeef.glide.transformations.BlurTransformation
import me.saket.bettermovementmethod.BetterLinkMovementMethod
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.customviews.AspectRatioGifImageView
import ml.docilealligator.infinityforreddit.databinding.MarkdownImageAndGifBlockBinding
import ml.docilealligator.infinityforreddit.markdown.isMarkdownDataSavingEnabled
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils

open class ImageAndGifEntry(
    private val baseActivity: BaseActivity,
    private val glide: RequestManager,
    embeddedMediaType: Int,
    private var dataSavingMode: Boolean,
    private val disableImagePreview: Boolean,
    private var blurImage: Boolean,
    private val onItemClickListener: OnItemClickListener,
) : MarkwonAdapter.Entry<ImageAndGifBlock, ImageAndGifEntry.Holder>() {
    private val prefs = baseActivity.getDefaultSharedPreferences()
    private val downsampleStrategy = SaveMemoryCenterInisdeDownsampleStrategy(
        SharedPreferencesUtils.getInt(prefs, SharedPreferencesUtils.POST_FEED_MAX_RESOLUTION, "5000000")
    )
    private val centerInside = RequestOptions.bitmapTransform(CenterInside())
    private val blur by lazy { RequestOptions.bitmapTransform(BlurTransformation(100, 4)) }
    private val theme = baseActivity.getCustomThemeWrapper()
    private val colorAccent = theme.getColorAccent()
    private val primaryTextColor = theme.getPrimaryTextColor()
    private val postContentColor = theme.getPostContentColor()
    private val linkColor = theme.getLinkColor()
    private val canShowImage = SharedPreferencesUtils.canShowImage(embeddedMediaType)
    private val canShowGif = SharedPreferencesUtils.canShowGif(embeddedMediaType)
    private var autoplayCommentGif = prefs.getBoolean(SharedPreferencesUtils.AUTOPLAY_COMMENT_GIF, true)
    private var currentCommentId: String? = null
    private var currentPostId: String? = null
    private var currentPostTitle: String? = null

    @JvmOverloads
    constructor(
        baseActivity: BaseActivity,
        glide: RequestManager,
        embeddedMediaType: Int,
        blurImage: Boolean = false,
        onItemClickListener: OnItemClickListener,
    ) : this(
        baseActivity, glide, embeddedMediaType, baseActivity.isMarkdownDataSavingEnabled(),
        baseActivity.getDefaultSharedPreferences().getBoolean(SharedPreferencesUtils.DISABLE_IMAGE_PREVIEW, false),
        blurImage, onItemClickListener,
    )

    override fun createHolder(inflater: LayoutInflater, parent: ViewGroup) =
        Holder(MarkdownImageAndGifBlockBinding.inflate(inflater, parent, false))

    override fun bindHolder(markwon: Markwon, holder: Holder, node: ImageAndGifBlock) {
        // These IDs change on each bind. A click must use the IDs of the row actually tapped.
        holder.imageAndGifBlock = node
        holder.commentId = currentCommentId
        holder.postId = currentPostId
        holder.postTitle = currentPostTitle

        val binding = holder.binding
        val metadata = node.mediaMetadata
        val image = binding.imageViewMarkdownImageAndGifBlock
        val caption = binding.captionTextViewMarkdownImageAndGifBlock
        binding.loadImageErrorTextViewMarkdownImageAndGifBlock.visibility = View.GONE
        val showPreview = when {
            dataSavingMode -> !disableImagePreview
            metadata.isGIF -> canShowGif
            else -> canShowImage
        }
        if (!showPreview) {
            glide.clear(image)
            binding.imageWrapperRelativeLayoutMarkdownImageAndGifBlock.visibility = View.GONE
            caption.visibility = View.VISIBLE
            caption.gravity = Gravity.NO_GRAVITY
            val url = metadata.original.url
            caption.text = SpannableString(metadata.caption ?: url).apply {
                setSpan(URLSpan(url), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            return
        }

        binding.imageWrapperRelativeLayoutMarkdownImageAndGifBlock.visibility = View.VISIBLE
        binding.progressBarMarkdownImageAndGifBlock.visibility = View.VISIBLE
        val source = if (dataSavingMode) metadata.downscaled else metadata.original
        applyFullWidthSize(image, source.x, source.y)

        if (metadata.isGIF && !autoplayCommentGif) {
            // Animated decoders may ignore dontAnimate(). A bitmap always gives a single frame.
            glide.asBitmap().load(source.url).listener(holder.bitmapRequestListener)
                .apply(centerInside).downsample(downsampleStrategy).into(image)
        } else {
            val request = glide.load(source.url).listener(holder.requestListener)
            if (blurImage && !metadata.isGIF) {
                request.apply(blur).into(image)
            } else {
                request.apply(centerInside).downsample(downsampleStrategy).into(image)
            }
        }
        caption.gravity = Gravity.CENTER_HORIZONTAL
        caption.text = metadata.caption
        caption.visibility = if (metadata.caption == null) View.GONE else View.VISIBLE
    }

    private fun applyFullWidthSize(image: AspectRatioGifImageView, width: Int, height: Int) {
        // A retained tab can outlive both a settings change and an account switch.
        val fixed = prefs.getBoolean(SharedPreferencesUtils.FIXED_HEIGHT_PREVIEW_IN_CARD, false)
        MarkdownMediaSize.applyTo(image, width, height, fixed, baseActivity.resources.displayMetrics.heightPixels / 2)
    }

    override fun onViewRecycled(holder: Holder) {
        super.onViewRecycled(holder)
        holder.imageAndGifBlock = null
        with(holder.binding) {
            imageWrapperRelativeLayoutMarkdownImageAndGifBlock.visibility = View.VISIBLE
            val image = imageViewMarkdownImageAndGifBlock
            (image.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.width = ViewGroup.LayoutParams.MATCH_PARENT
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT
                params.gravity = Gravity.NO_GRAVITY
                image.layoutParams = params
            }
            image.setRatioMaxHeight(0)
            image.setRatio(0f)
            glide.clear(image)
            progressBarMarkdownImageAndGifBlock.visibility = View.GONE
            loadImageErrorTextViewMarkdownImageAndGifBlock.visibility = View.GONE
            captionTextViewMarkdownImageAndGifBlock.visibility = View.GONE
            captionTextViewMarkdownImageAndGifBlock.gravity = Gravity.CENTER_HORIZONTAL
        }
    }

    fun setCurrentCommentId(commentId: String?) {
        currentCommentId = commentId
    }

    fun setCurrentPostId(postId: String?) {
        currentPostId = postId
    }

    fun setCurrentPostTitle(postTitle: String?) {
        currentPostTitle = postTitle
    }

    fun setDataSavingMode(dataSavingMode: Boolean): Boolean {
        if (this.dataSavingMode == dataSavingMode) return false
        this.dataSavingMode = dataSavingMode
        return true
    }

    fun setBlurImage(blurImage: Boolean) {
        this.blurImage = blurImage
    }

    fun setAutoplayCommentGif(autoplayCommentGif: Boolean) {
        this.autoplayCommentGif = autoplayCommentGif
    }

    inner class Holder(@JvmField val binding: MarkdownImageAndGifBlockBinding) : MarkwonAdapter.Holder(binding.root) {
        internal var imageAndGifBlock: ImageAndGifBlock? = null
        internal var commentId: String? = null
        internal var postId: String? = null
        internal var postTitle: String? = null
        internal val requestListener = mediaListener<Drawable>()
        internal val bitmapRequestListener = mediaListener<Bitmap>()

        init {
            binding.progressBarMarkdownImageAndGifBlock.setIndicatorColor(colorAccent)
            val error = binding.loadImageErrorTextViewMarkdownImageAndGifBlock
            val caption = binding.captionTextViewMarkdownImageAndGifBlock
            error.setTextColor(primaryTextColor)
            caption.setTextColor(postContentColor)
            caption.setLinkTextColor(linkColor)
            baseActivity.typeface?.let { error.typeface = it }
            baseActivity.contentTypeface?.let { caption.typeface = it }

            // Clip at the view level so animated GIFs get the same corners as static images.
            val radius = Utils.convertDpToPixel(8f, baseActivity)
            val image = binding.imageViewMarkdownImageAndGifBlock
            image.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
                }
            }
            image.clipToOutline = true
            image.setOnClickListener {
                imageAndGifBlock?.let { onItemClickListener.onItemClick(it.mediaMetadata, commentId, postId, postTitle) }
            }
            caption.movementMethod = BetterLinkMovementMethod.newInstance()
                .setOnLinkClickListener { _, url ->
                    val intent = Intent(baseActivity, LinkResolverActivity::class.java).setData(Uri.parse(url))
                    baseActivity.startActivity(intent)
                    true
                }
                .setOnLinkLongClickListener { _, url ->
                    val menu = UrlMenuBottomSheetFragment.newInstance(url)
                    val manager = baseActivity.supportFragmentManager
                    if (!manager.isStateSaved && !manager.isDestroyed) menu.show(manager, menu.tag)
                    true
                }
        }

        private fun <T : Any> mediaListener() = object : RequestListener<T> {
            override fun onLoadFailed(
                e: GlideException?, model: Any?, target: Target<T>, isFirstResource: Boolean,
            ): Boolean {
                binding.progressBarMarkdownImageAndGifBlock.visibility = View.GONE
                binding.loadImageErrorTextViewMarkdownImageAndGifBlock.visibility = View.VISIBLE
                return false
            }

            override fun onResourceReady(
                resource: T, model: Any, target: Target<T>, dataSource: DataSource, isFirstResource: Boolean,
            ): Boolean {
                binding.progressBarMarkdownImageAndGifBlock.visibility = View.GONE
                // Giphy sometimes reports a square for widescreen GIFs. Trust the decoded dimensions.
                val image = binding.imageViewMarkdownImageAndGifBlock
                when (resource) {
                    is Drawable -> if (resource.intrinsicWidth > 0 && resource.intrinsicHeight > 0) {
                        applyFullWidthSize(image, resource.intrinsicWidth, resource.intrinsicHeight)
                    }
                    is Bitmap -> if (resource.width > 0 && resource.height > 0) {
                        applyFullWidthSize(image, resource.width, resource.height)
                    }
                }
                return false
            }
        }
    }

    fun interface OnItemClickListener {
        fun onItemClick(mediaMetadata: MediaMetadata, commentId: String?, postId: String?, postTitle: String?)
    }
}
