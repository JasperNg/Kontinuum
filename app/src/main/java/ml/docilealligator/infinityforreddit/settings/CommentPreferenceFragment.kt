package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.ListPreference
import androidx.preference.PreferenceScreen
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class CommentPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.comment_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        val divider = findPreference<ListPreference>(Keys.COMMENT_DIVIDER_TYPE)
        divider?.isVisible = sharedPreferences.getBoolean(Keys.SHOW_COMMENT_DIVIDER, false)
        onToggle(Keys.SHOW_COMMENT_DIVIDER) { divider?.isVisible = it }
    }
}

@Composable
fun CommentSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
