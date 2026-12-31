package ml.docilealligator.infinityforreddit.settings

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.PreferenceScreen
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class CreditsPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.credits_preferences, rootKey)

        val links = mapOf(
            Keys.CROSSPOST_ICON_KEY to "https://www.flaticon.com/free-icon/crossed-arrows_2291",
            Keys.THUMBTACK_ICON_KEY to "https://www.flaticon.com/free-icon/tack-save-button_61845#term=thumbtack&page=1&position=3",
            Keys.BEST_ROCKET_ICON_KEY to "https://www.flaticon.com/free-icon/spring-swing-rocket_2929322?term=space%20ship&page=1&position=18",
            Keys.MATERIAL_ICONS_KEY to "https://material.io/resources/icons/",
            Keys.NATIONAL_FLAGS to "https://www.flaticon.com/packs/countrys-flags",
            Keys.UFO_CAPTURING_ANIMATION to "https://lottiefiles.com/33858-ufo-capturing-animation",
            Keys.LOVE_ANIMATION to "https://lottiefiles.com/52103-love",
            Keys.LOCK_SCREEN_ANIMATION to "https://lottiefiles.com/69178-cool",
        )
        links.forEach { (key, url) -> onSettingClick(key) { openSettingsLink(url) } }
    }
}

@Composable
fun CreditsSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
