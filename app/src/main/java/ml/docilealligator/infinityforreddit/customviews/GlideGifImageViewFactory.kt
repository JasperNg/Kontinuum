package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.net.Uri
import android.view.View
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.github.piasy.biv.metadata.ImageInfoExtractor
import com.github.piasy.biv.view.ImageViewFactory
import java.io.File
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy

class GlideGifImageViewFactory(
    private val strategy: SaveMemoryCenterInisdeDownsampleStrategy,
) : ImageViewFactory() {
    override fun createAnimatedImageView(context: Context, imageType: Int, initScaleType: Int): View? =
        when (imageType) {
            // The zoom engine owns the MATRIX scale type.
            ImageInfoExtractor.TYPE_GIF, ImageInfoExtractor.TYPE_ANIMATED_WEBP -> ZoomableGifImageView(context)
            else -> super.createAnimatedImageView(context, imageType, initScaleType)
        }

    override fun loadAnimatedContent(view: View, imageType: Int, imageFile: File) {
        when (imageType) {
            ImageInfoExtractor.TYPE_GIF, ImageInfoExtractor.TYPE_ANIMATED_WEBP -> {
                if (view is ImageView) {
                    Glide.with(view.context).load(imageFile).centerInside().downsample(strategy).into(view)
                }
            }
            else -> super.loadAnimatedContent(view, imageType, imageFile)
        }
    }

    override fun loadThumbnailContent(view: View, thumbnail: Uri) {
        if (view is ImageView) Glide.with(view.context).load(thumbnail).into(view)
    }
}
