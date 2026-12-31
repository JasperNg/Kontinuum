package ml.docilealligator.infinityforreddit.settings

import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeHideFabInPostFeedEvent
import ml.docilealligator.infinityforreddit.events.ChangeVoteButtonsPositionEvent
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class InterfacePreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.interface_preferences, rootKey)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            findPreference<Preference>(Keys.IMMERSIVE_INTERFACE_ENTRY_KEY)?.isVisible = true
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            findPreference<Preference>("display_category")?.isVisible = false
            findPreference<Preference>(Keys.FORCE_MAX_REFRESH_RATE_KEY)?.isVisible = false
        }
        val events = EventBus.getDefault()
        onToggle(Keys.FORCE_MAX_REFRESH_RATE_KEY) { events.post(RecreateActivityEvent()) }
        onToggle(Keys.HIDE_FAB_IN_POST_FEED) { events.post(ChangeHideFabInPostFeedEvent(it)) }
        onToggle(Keys.BOTTOM_APP_BAR_KEY) { events.post(RecreateActivityEvent()) }
        onToggle(Keys.VOTE_BUTTONS_ON_THE_RIGHT_KEY) { events.post(ChangeVoteButtonsPositionEvent(it)) }
    }
}

@Composable
fun InterfaceSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
