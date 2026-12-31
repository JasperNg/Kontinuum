package ml.docilealligator.infinityforreddit.customviews.slidr.model

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.FloatRange

class SlidrConfig private constructor() {
    @set:JvmName("setColorPrimary")
    var primaryColor = -1
    @set:JvmName("setColorSecondary")
    var secondaryColor = -1
    var touchSize = -1f
    var sensitivity = 1f
    @get:ColorInt
    @setparam:ColorInt
    var scrimColor = Color.BLACK
    var scrimStartAlpha = 0.8f
    var scrimEndAlpha = 0f
    var velocityThreshold = 5f
    var distanceThreshold = 0.25f
    var isEdgeOnly = false
        private set
    private var edgeSize = 0.18f
    var position = SlidrPosition.LEFT
        private set
    var listener: SlidrListener? = null
        private set

    fun getEdgeSize(size: Float) = edgeSize * size

    class Builder {
        private val config = SlidrConfig()

        fun primaryColor(@ColorInt color: Int) = apply { config.primaryColor = color }
        fun secondaryColor(@ColorInt color: Int) = apply { config.secondaryColor = color }
        fun position(position: SlidrPosition) = apply { config.position = position }
        fun touchSize(size: Float) = apply { config.touchSize = size }
        fun sensitivity(sensitivity: Float) = apply { config.sensitivity = sensitivity }
        fun scrimColor(@ColorInt color: Int) = apply { config.scrimColor = color }
        fun scrimStartAlpha(@FloatRange(from = 0.0, to = 1.0) alpha: Float) = apply { config.scrimStartAlpha = alpha }
        fun scrimEndAlpha(@FloatRange(from = 0.0, to = 1.0) alpha: Float) = apply { config.scrimEndAlpha = alpha }
        fun velocityThreshold(threshold: Float) = apply { config.velocityThreshold = threshold }
        fun distanceThreshold(@FloatRange(from = 0.1, to = 0.9) threshold: Float) = apply {
            config.distanceThreshold = threshold
        }
        fun edge(flag: Boolean) = apply { config.isEdgeOnly = flag }
        fun edgeSize(@FloatRange(from = 0.0, to = 1.0) edgeSize: Float) = apply { config.edgeSize = edgeSize }
        fun listener(listener: SlidrListener?) = apply { config.listener = listener }
        fun build() = config
    }
}
