package ml.docilealligator.infinityforreddit.settings

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.PreferenceScreen
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class ImmersiveInterfacePreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.immersive_interface_preferences, rootKey)

        onToggle(Keys.IMMERSIVE_INTERFACE_KEY) { EventBus.getDefault().post(RecreateActivityEvent()) }
        onToggle(Keys.DISABLE_IMMERSIVE_INTERFACE_IN_LANDSCAPE_MODE) {
            EventBus.getDefault().post(RecreateActivityEvent())
        }
    }
}

@Composable
fun ImmersiveInterfaceSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
