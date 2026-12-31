package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.ListPreference
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeShowElapsedTimeEvent
import ml.docilealligator.infinityforreddit.events.ChangeTimeFormatEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class TimeFormatPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.time_format_preferences, rootKey)
        bindSwitch(Keys.SHOW_ELAPSED_TIME_KEY, ::ChangeShowElapsedTimeEvent)
        findPreference<ListPreference>(Keys.TIME_FORMAT_KEY)?.setOnPreferenceChangeListener { _, value ->
            if (value !is String) return@setOnPreferenceChangeListener false
            EventBus.getDefault().post(ChangeTimeFormatEvent(value))
            true
        }
    }
}

@Composable
fun TimeFormatPreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    PreferenceScreen(modifier) {
        settingSwitch(
            preferences, Keys.SHOW_ELAPSED_TIME_KEY, R.string.settings_show_elapsed_time,
        ) { EventBus.getDefault().post(ChangeShowElapsedTimeEvent(it)) }
        settingList(
            preferences, Keys.TIME_FORMAT_KEY, R.string.settings_time_format_title, Keys.TIME_FORMAT_DEFAULT_VALUE,
            R.array.settings_time_format, R.array.settings_time_format_values,
        ) { EventBus.getDefault().post(ChangeTimeFormatEvent(it)) }
    }
}
