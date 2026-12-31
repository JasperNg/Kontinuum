package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.preference.ListPreference
import kotlin.math.abs
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeDisableSwipingBetweenTabsEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionThresholdEvent
import ml.docilealligator.infinityforreddit.events.ChangeVibrateWhenActionTriggeredEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceNavigationItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceString
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class SwipeActionPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.swipe_action_preferences, rootKey)
        bindSwitch(Keys.VIBRATE_WHEN_ACTION_TRIGGERED, ::ChangeVibrateWhenActionTriggeredEvent)
        bindSwitch(Keys.DISABLE_SWIPING_BETWEEN_TABS, ::ChangeDisableSwipingBetweenTabsEvent)
        findPreference<ListPreference>(Keys.SWIPE_ACTION_THRESHOLD)?.apply {
            nearestThreshold(value, entryValues.orEmpty().map { it.toString() })?.let {
                value = it
                // Programmatic changes bypass the preference listener.
                notifyThreshold(it)
            }
            setOnPreferenceChangeListener { _, raw -> raw is String && notifyThreshold(raw) }
        }
    }
}

// Migrate retired choices to the nearest offered threshold, retaining the first on ties.
private fun nearestThreshold(stored: String?, offered: List<String>): String? {
    if (stored in offered) return null
    val number = stored?.toFloatOrNull()?.takeIf { it.isFinite() } ?: return offered.firstOrNull()
    return offered.minByOrNull { abs(it.toFloat() - number) }
}

private fun notifyThreshold(value: String): Boolean {
    val threshold = value.toFloatOrNull() ?: return false
    EventBus.getDefault().post(ChangeSwipeActionThresholdEvent(threshold))
    return true
}

@Composable
fun SwipeActionPreferenceScreen(
    preferences: SharedPreferences,
    onPostActions: () -> Unit,
    onCommentActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stored by rememberSharedPreferenceString(preferences, Keys.SWIPE_ACTION_THRESHOLD, "0.3")
    val offered = stringArrayResource(R.array.settings_swipe_actions_threshold_values).toList()
    LaunchedEffect(preferences, stored, offered) {
        nearestThreshold(stored, offered)?.let {
            preferences.edit().putString(Keys.SWIPE_ACTION_THRESHOLD, it).apply()
            notifyThreshold(it)
        }
    }
    PreferenceScreen(modifier) {
        item(key = "info", contentType = "info") {
            PreferenceItem(
                stringResource(R.string.settings_swipe_actions_info_summary),
                icon = R.drawable.ic_info_preference_day_night_24dp,
            )
        }
        item(key = "post", contentType = "navigation") {
            PreferenceNavigationItem(stringResource(R.string.settings_post_swipe_actions_title), onClick = onPostActions)
        }
        item(key = "comment", contentType = "navigation") {
            PreferenceNavigationItem(stringResource(R.string.settings_comment_swipe_actions_title), onClick = onCommentActions)
        }
        settingList(
            preferences, Keys.SWIPE_ACTION_THRESHOLD, R.string.settings_swipe_actions_threshold, "0.3",
            R.array.settings_swipe_actions_threshold, R.array.settings_swipe_actions_threshold_values,
            summary = R.string.settings_swipe_actions_threshold_summary,
        ) { notifyThreshold(it) }
        settingSwitch(
            preferences, Keys.VIBRATE_WHEN_ACTION_TRIGGERED,
            R.string.settings_swipe_actions_haptic_feedback_title, default = true,
        ) { EventBus.getDefault().post(ChangeVibrateWhenActionTriggeredEvent(it)) }
        settingSwitch(
            preferences, Keys.DISABLE_SWIPING_BETWEEN_TABS,
            R.string.settings_disable_swiping_between_tabs_title,
        ) { EventBus.getDefault().post(ChangeDisableSwipingBetweenTabsEvent(it)) }
    }
}
