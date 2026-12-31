package ml.docilealligator.infinityforreddit.customviews.slidr

import android.app.Activity
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrConfig

internal class ConfigPanelSlideListener(
    activity: Activity,
    private val config: SlidrConfig,
) : ColorPanelSlideListener(activity, -1, -1) {
    override val primaryColor get() = config.primaryColor
    override val secondaryColor get() = config.secondaryColor

    override fun onStateChanged(state: Int) {
        config.listener?.onSlideStateChanged(state)
    }

    override fun onClosed() {
        if (config.listener?.onSlideClosed() != true) super.onClosed()
    }

    override fun onOpened() {
        config.listener?.onSlideOpened()
    }

    override fun onSlideChange(percent: Float) {
        super.onSlideChange(percent)
        config.listener?.onSlideChange(percent)
    }
}
