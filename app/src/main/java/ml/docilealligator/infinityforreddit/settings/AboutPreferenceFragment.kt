package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class AboutPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.about_preferences, rootKey)

        onSettingClick(Keys.OPEN_SOURCE_KEY) { openSettingsLink(PROJECT_URL) }
        onSettingClick(Keys.SHARE_KEY) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_this_app))
            }
            if (intent.resolveActivity(mActivity.packageManager) != null) {
                startActivity(intent)
            } else {
                Toast.makeText(mActivity, R.string.no_app, Toast.LENGTH_SHORT).show()
            }
        }
        findPreference<Preference>(Keys.VERSION_KEY)?.summary =
            "${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})"
        var taps = 0
        onSettingClick(Keys.VERSION_KEY) {
            if (++taps == 7) {
                Toast.makeText(mActivity, R.string.no_developer_easter_egg, Toast.LENGTH_SHORT).show()
                taps = 0
            }
        }
    }
}

@Composable
fun AboutSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
