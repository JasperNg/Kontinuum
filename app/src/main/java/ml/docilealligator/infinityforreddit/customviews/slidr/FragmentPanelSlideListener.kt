package ml.docilealligator.infinityforreddit.customviews.slidr

import android.view.View
import androidx.fragment.app.FragmentActivity
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrConfig
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel

internal class FragmentPanelSlideListener(
    private val view: View,
    private val config: SlidrConfig,
) : SliderPanel.OnPanelSlideListener {
    override fun onStateChanged(state: Int) {
        config.listener?.onSlideStateChanged(state)
    }

    override fun onClosed() {
        if (config.listener?.onSlideClosed() == true) return
        val activity = view.context as? FragmentActivity ?: return
        if (activity.supportFragmentManager.backStackEntryCount == 0) {
            activity.finish()
            activity.overridePendingTransition(0, 0)
        } else {
            activity.supportFragmentManager.popBackStack()
        }
    }

    override fun onOpened() {
        config.listener?.onSlideOpened()
    }

    override fun onSlideChange(percent: Float) {
        config.listener?.onSlideChange(percent)
    }
}
