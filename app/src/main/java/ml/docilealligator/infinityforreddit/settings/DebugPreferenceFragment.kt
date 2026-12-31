package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ApiStatisticsActivity
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class DebugPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.debug_preferences, rootKey)

        val config = resources.configuration
        findPreference<Preference>(Keys.SCREEN_WIDTH_DP_KEY)?.summary =
            getString(R.string.settings_screen_width_dp_summary, config.screenWidthDp)
        findPreference<Preference>(Keys.SMALLEST_SCREEN_WIDTH_DP_KEY)?.summary =
            getString(R.string.settings_smallest_screen_width_dp_summary, config.smallestScreenWidthDp)
        findPreference<Preference>(Keys.IS_TABLET_KEY)?.setSummary(
            if (resources.getBoolean(R.bool.isTablet)) R.string.settings_is_tablet_summary_true
            else R.string.settings_is_tablet_summary_false
        )
        onSettingClick(Keys.API_STATISTICS) {
            startActivity(Intent(mActivity, ApiStatisticsActivity::class.java))
        }
    }
}

@Composable
fun DebugSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
