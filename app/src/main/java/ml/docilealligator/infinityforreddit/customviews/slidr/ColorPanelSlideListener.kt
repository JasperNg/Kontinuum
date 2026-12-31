package ml.docilealligator.infinityforreddit.customviews.slidr

import android.animation.ArgbEvaluator
import android.app.Activity
import android.os.Build
import androidx.annotation.ColorInt
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel

internal open class ColorPanelSlideListener(
    private val activity: Activity,
    @ColorInt protected open val primaryColor: Int,
    @ColorInt protected open val secondaryColor: Int,
) : SliderPanel.OnPanelSlideListener {
    private val evaluator = ArgbEvaluator()

    override fun onStateChanged(state: Int) {}

    override fun onClosed() {
        activity.finish()
        activity.overridePendingTransition(0, 0)
    }

    override fun onOpened() {}

    override fun onSlideChange(percent: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && areColorsValid()) {
            activity.window.statusBarColor = evaluator.evaluate(percent, primaryColor, secondaryColor) as Int
        }
    }

    protected fun areColorsValid() = primaryColor != -1 && secondaryColor != -1
}
