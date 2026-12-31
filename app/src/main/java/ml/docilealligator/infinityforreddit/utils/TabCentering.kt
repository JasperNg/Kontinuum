package ml.docilealligator.infinityforreddit.utils

import android.content.SharedPreferences
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
import androidx.core.view.doOnNextLayout
import androidx.lifecycle.LifecycleOwner
import com.google.android.material.tabs.TabLayout

// PrimaryScrollableTabRow fills its constraints internally. Limit them to the tabs' combined
// width when they fit, keeping the viewport as the upper bound when they don't.
internal fun Modifier.centerTabsIfEnabled(enabled: Boolean): Modifier =
    if (enabled) wrapContentWidth().width(IntrinsicSize.Max) else this

/** Bind once after the screen has set its normal tab mode and gravity. */
internal fun TabLayout.observeTabCentering(owner: LifecycleOwner, preferences: SharedPreferences) {
    val originalMode = tabMode
    val originalGravity = tabGravity
    preferences.booleanLiveData(SharedPreferencesUtils.CENTER_TABS, false).observe(owner) { center ->
        // AUTO centers the group when it fits and scrolls it otherwise. It also stays distinct
        // from both original modes if Material changes the gravity to FILL during measurement.
        val mode = if (center) TabLayout.MODE_AUTO else originalMode
        val gravity = if (center) TabLayout.GRAVITY_CENTER else originalGravity
        if (tabMode == mode && tabGravity == gravity) return@observe
        tabGravity = gravity
        tabMode = mode
        // A previously fixed strip may now need to scroll to show the selected tab.
        doOnNextLayout {
            if (selectedTabPosition >= 0) setScrollPosition(selectedTabPosition, 0f, false)
        }
    }
}
