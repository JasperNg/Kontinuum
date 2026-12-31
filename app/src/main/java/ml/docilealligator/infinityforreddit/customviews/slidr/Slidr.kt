package ml.docilealligator.infinityforreddit.customviews.slidr

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorInt
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrConfig
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrInterface
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel

object Slidr {
    @JvmStatic
    fun attach(activity: Activity, sensitivity: Float): SliderPanel = attach(activity, sensitivity, -1, -1)

    @JvmStatic
    fun attach(
        activity: Activity,
        sensitivity: Float,
        @ColorInt statusBarColor1: Int,
        @ColorInt statusBarColor2: Int,
    ): SliderPanel {
        val panel = attachSliderPanel(activity, SlidrConfig.Builder().sensitivity(sensitivity).build())
        panel.setOnPanelSlideListener(ColorPanelSlideListener(activity, statusBarColor1, statusBarColor2))
        return panel
    }

    @JvmStatic
    fun attach(activity: Activity, config: SlidrConfig): SlidrInterface {
        val panel = attachSliderPanel(activity, config)
        panel.setOnPanelSlideListener(ConfigPanelSlideListener(activity, config))
        return panel.getDefaultInterface()
    }

    private fun attachSliderPanel(activity: Activity, config: SlidrConfig): SliderPanel {
        val decor = activity.window.decorView as ViewGroup
        val screen = checkNotNull(decor.getChildAt(0))
        decor.removeViewAt(0)
        val panel = SliderPanel(activity, screen, config)
        panel.id = R.id.slidable_panel
        screen.id = R.id.slidable_content
        panel.addView(screen)
        decor.addView(panel, 0)
        return panel
    }

    @JvmStatic
    fun replace(oldScreen: View, config: SlidrConfig): SlidrInterface {
        val parent = oldScreen.parent as ViewGroup
        val params = oldScreen.layoutParams
        parent.removeView(oldScreen)
        val panel = SliderPanel(oldScreen.context, oldScreen, config)
        panel.id = R.id.slidable_panel
        oldScreen.id = R.id.slidable_content
        panel.addView(oldScreen)
        parent.addView(panel, 0, params)
        panel.setOnPanelSlideListener(FragmentPanelSlideListener(oldScreen, config))
        return panel.getDefaultInterface()
    }
}
