package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import androidx.preference.TwoStatePreference
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.update.UpdateViewModel
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class AboutPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    private val updates by viewModels<UpdateViewModel> { UpdateViewModel.factory }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        // The AndroidX data store initializes switches during inflation, before we can set a variant default.
        val prereleases = updates.includePrereleases
        setPreferencesFromResource(R.xml.about_preferences, rootKey)
        findPreference<TwoStatePreference>(Keys.INCLUDE_PRERELEASE_UPDATES)?.isChecked = prereleases
        onSettingClick(Keys.CHECK_FOR_UPDATES) { updates.check(automatic = false) }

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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        updates.observeOffers(viewLifecycleOwner, childFragmentManager, automatic = false)
        val check = requireNotNull(findPreference<Preference>(Keys.CHECK_FOR_UPDATES))
        viewLifecycleOwner.lifecycleScope.launch {
            updates.status.collect { status ->
                check.setSummary(status)
                check.isEnabled = status != R.string.update_checking
            }
        }
    }
}

@Composable
fun AboutSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
