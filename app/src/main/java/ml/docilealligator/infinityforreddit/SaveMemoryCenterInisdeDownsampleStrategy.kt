package ml.docilealligator.infinityforreddit

import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy

class SaveMemoryCenterInisdeDownsampleStrategy(var threshold: Int) : DownsampleStrategy() {
    // Glide compares the option by identity. Preloads and visible rows must use the same instance.
    private val filling = object : DownsampleStrategy() {
        override fun getScaleFactor(
            sourceWidth: Int, sourceHeight: Int, requestedWidth: Int, requestedHeight: Int,
        ): Float = scaleFactor(sourceWidth, sourceHeight, requestedWidth, requestedHeight, fill = true)

        override fun getSampleSizeRounding(
            sourceWidth: Int, sourceHeight: Int, requestedWidth: Int, requestedHeight: Int,
        ): SampleSizeRounding = SampleSizeRounding.QUALITY
    }

    /** Decode to cover the crop area while still respecting the preview pixel limit. */
    fun filling(): DownsampleStrategy = filling

    override fun getScaleFactor(
        sourceWidth: Int, sourceHeight: Int, requestedWidth: Int, requestedHeight: Int,
    ): Float = scaleFactor(sourceWidth, sourceHeight, requestedWidth, requestedHeight, fill = false)

    // Rounding down the initial sample size keeps enough detail for density scaling.
    override fun getSampleSizeRounding(
        sourceWidth: Int, sourceHeight: Int, requestedWidth: Int, requestedHeight: Int,
    ): SampleSizeRounding = SampleSizeRounding.QUALITY

    private fun scaleFactor(
        sourceWidth: Int,
        sourceHeight: Int,
        requestedWidth: Int,
        requestedHeight: Int,
        fill: Boolean,
    ): Float {
        if (sourceWidth <= 0 || sourceHeight <= 0) return 1f
        var width = sourceWidth
        var height = sourceHeight
        val limit = threshold.coerceAtLeast(1)
        while (width.toLong() * height > limit) {
            width = (width / 2).coerceAtLeast(1)
            height = (height / 2).coerceAtLeast(1)
        }
        val widthRatio = requestedWidth.toFloat() / width
        val heightRatio = requestedHeight.toFloat() / height
        val fit = if (fill) maxOf(widthRatio, heightRatio) else minOf(widthRatio, heightRatio)
        val scale = minOf(width.toFloat() / sourceWidth, height.toFloat() / sourceHeight)
        return scale * minOf(1f, fit)
    }
}
