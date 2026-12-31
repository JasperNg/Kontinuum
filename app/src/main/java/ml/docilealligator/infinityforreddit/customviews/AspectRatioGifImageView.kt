package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.util.AttributeSet
import com.santalu.aspectratioimageview.R
import kotlin.math.abs
import pl.droidsonroids.gif.GifImageView

class AspectRatioGifImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GifImageView(context, attrs, defStyleAttr) {
    private var ratio = 1f
    private var ratioMaxHeight = 0

    init {
        if (attrs != null) {
            val values = context.obtainStyledAttributes(attrs, R.styleable.AspectRatioImageView)
            try {
                ratio = values.getFloat(R.styleable.AspectRatioImageView_ari_ratio, 1f)
            } finally {
                values.recycle()
            }
        }
    }

    fun getRatio() = ratio

    fun setRatio(value: Float) {
        if (abs(ratio - value) > 0.0001) {
            ratio = value
            requestLayout()
            invalidate()
        }
    }

    /** Only cap height derived from width. Zero leaves the preview uncapped. */
    fun setRatioMaxHeight(value: Int) {
        if (ratioMaxHeight != value) {
            ratioMaxHeight = value
            requestLayout()
            invalidate()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (ratio > 0) {
            if (measuredWidth > 0) {
                val height = (measuredWidth * ratio).toInt()
                setMeasuredDimension(measuredWidth, if (ratioMaxHeight > 0) minOf(height, ratioMaxHeight) else height)
            } else if (measuredHeight != 0) {
                setMeasuredDimension((measuredHeight / ratio).toInt(), measuredHeight)
            }
        }
    }
}
