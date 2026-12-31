package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class PostTypeIndicatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var baseColor = Color.TRANSPARENT
    private var shaderColor = 0
    private var shaderWidth = 0
    private var shaderHeight = 0

    fun setIndicatorColor(color: Int) {
        if (color == baseColor) return
        baseColor = color
        paint.color = color
        updateShader()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShader()
    }

    private fun updateShader() {
        if (width <= 0 || height <= 0) return
        if (baseColor == shaderColor && width == shaderWidth && height == shaderHeight) return
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)
        fun lighten(channel: Int) = (channel + (255 - channel) * 0.30f).toInt()
        fun darken(channel: Int) = (channel * 0.55f).toInt()
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            Color.rgb(lighten(r), lighten(g), lighten(b)),
            Color.rgb(darken(r), darken(g), darken(b)), Shader.TileMode.CLAMP,
        )
        shaderColor = baseColor
        shaderWidth = width
        shaderHeight = height
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        path.reset()
        path.moveTo(width.toFloat(), 0f)
        path.lineTo(width.toFloat(), height.toFloat())
        path.lineTo(0f, height.toFloat())
        path.close()
        canvas.drawPath(path, paint)
    }
}
