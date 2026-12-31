package ml.docilealligator.infinityforreddit.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.text.Html
import android.widget.TextView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.Request
import com.bumptech.glide.request.target.SizeReadyCallback
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import java.lang.ref.WeakReference

class GlideImageGetter : Html.ImageGetter {
    private val container: WeakReference<TextView>
    private var enlargeImage = false
    private val imagesHandler: HtmlImagesHandler?
    private var density: Float = 1.0f
    private val textSize: Float

    constructor(textView: TextView, enlargeImage: Boolean) : this(textView, false, null) {
        this.enlargeImage = enlargeImage
    }

    constructor(textView: TextView, densityAware: Boolean, imagesHandler: HtmlImagesHandler?) {
        this.container = WeakReference(textView)
        this.imagesHandler = imagesHandler
        if (densityAware) {
            density = textView.resources.getDisplayMetrics().density
        }
        textSize = textView.textSize
    }

    override fun getDrawable(source: String): Drawable {
        if (imagesHandler != null) {
            imagesHandler.addImage(source)
        }

        val drawable = BitmapDrawablePlaceholder()

        val containerView = container.get()
        if (containerView != null) {
            containerView.post {
                val textView = container.get()
                if (textView != null) {
                    val context = textView.context
                    val activity = findActivity(context)
                    if (!(activity != null && (activity.isFinishing || activity.isDestroyed))) {
                        Glide.with(context).asBitmap().load(source).into(drawable)
                    }
                }
            }
        }

        return drawable
    }

    private inner class BitmapDrawablePlaceholder : BitmapDrawable, Target<Bitmap> {
        private var drawable: Drawable? = null

        constructor() :
            super(
                container.get()?.resources ?: Resources.getSystem(),
                Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888),
            ) {
            // Reserve the line box before the bitmap arrives. Until setBounds runs the drawable is
            // empty, and ImageSpan takes the span's width and line ascent straight from its bounds,
            // so a flair icon occupies nothing until it loads and then snaps to full size, growing
            // the line, the header and the row, and shifting everything below it. The height
            // displayDrawable() settles on comes from the text size and never from the bitmap, so
            // it is
            // already known here and reserving it is exact. Only the width depends on the bitmap's
            // aspect ratio, and correcting that moves text along the line instead of moving rows.
            val reservedSize = (((if (enlargeImage) textSize * 1.5 else textSize)).toInt())
            setBounds(0, 0, reservedSize, reservedSize)
        }

        override fun draw(canvas: Canvas) {
            drawable?.draw(canvas)
        }

        private fun displayDrawable(drawable: Drawable) {
            this.drawable = drawable
            var drawableWidth = ((drawable.intrinsicWidth * density).toInt())
            var drawableHeight = ((drawable.intrinsicHeight * density).toInt())
            val ratio = drawableWidth.coerceAtLeast(1).toFloat() / drawableHeight.coerceAtLeast(1)
            drawableHeight = (if (enlargeImage) ((textSize * 1.5).toInt()) else (textSize.toInt()))
            drawableWidth = ((drawableHeight * ratio).toInt())
            drawable.setBounds(0, 0, drawableWidth, drawableHeight)
            setBounds(0, 0, drawableWidth, drawableHeight)

            val textView = container.get()
            if (textView != null) {
                textView.setText(textView.text)
            }
        }

        override fun onLoadStarted(placeholderDrawable: Drawable?) {
            if (placeholderDrawable != null) {
                displayDrawable(placeholderDrawable)
            }
        }

        override fun onLoadFailed(errorDrawable: Drawable?) {
            if (errorDrawable != null) {
                displayDrawable(errorDrawable)
            }
        }

        override fun onResourceReady(bitmap: Bitmap, transition: Transition<in Bitmap>?) {
            val view = container.get() ?: return
            displayDrawable(BitmapDrawable(view.resources, bitmap))
        }

        override fun onLoadCleared(placeholderDrawable: Drawable?) {
            if (placeholderDrawable != null) {
                displayDrawable(placeholderDrawable)
            }
        }

        override fun getSize(cb: SizeReadyCallback) {
            cb.onSizeReady(Target.SIZE_ORIGINAL, Target.SIZE_ORIGINAL)
        }

        override fun removeCallback(cb: SizeReadyCallback) {}

        override fun setRequest(request: Request?) {}

        override fun getRequest(): Request? = null

        override fun onStart() {}

        override fun onStop() {}

        override fun onDestroy() {}
    }

    fun interface HtmlImagesHandler {
        fun addImage(uri: String)
    }

    companion object {
        /**
         * The Activity behind `context`. A view in a dialog or bottom sheet has a
         * ContextThemeWrapper around the Activity rather than the Activity itself, and Glide
         * unwraps that wrapper and throws for a destroyed Activity, so the check above has to see
         * through it.
         */
        @JvmStatic
        private fun findActivity(context: Context): Activity? {
            var current: Context? = context
            while (current is ContextWrapper) {
                if (current is Activity) {
                    return current
                }
                current = current.baseContext
            }
            return null
        }
    }
}
