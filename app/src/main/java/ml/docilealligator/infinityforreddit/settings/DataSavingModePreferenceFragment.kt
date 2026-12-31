package ml.docilealligator.infinityforreddit.settings

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.ListPreference
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreference
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeDataSavingModeEvent
import ml.docilealligator.infinityforreddit.events.ChangeDisableImagePreviewEvent
import ml.docilealligator.infinityforreddit.events.ChangeOnlyDisablePreviewInVideoAndGifPostsEvent
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class DataSavingModePreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.data_saving_mode_preferences, rootKey)

        val events = EventBus.getDefault()
        val images = findPreference<SwitchPreference>(Keys.DISABLE_IMAGE_PREVIEW)
        val video = findPreference<SwitchPreference>(Keys.ONLY_DISABLE_PREVIEW_IN_VIDEO_AND_GIF_POSTS)
        val options = listOfNotNull(
            images, video,
            findPreference<ListPreference>(Keys.REDDIT_VIDEO_DEFAULT_RESOLUTION),
            findPreference<ListPreference>(Keys.REDGIFS_VIDEO_DEFAULT_RESOLUTION),
            findPreference<ListPreference>(Keys.MLB_VIDEO_DEFAULT_BITRATE),
        )
        findPreference<ListPreference>(Keys.DATA_SAVING_MODE)?.apply {
            options.forEach { it.isVisible = value != "0" }
            setOnPreferenceChangeListener { _, mode ->
                if (mode !is String) return@setOnPreferenceChangeListener false
                events.post(ChangeDataSavingModeEvent(mode))
                options.forEach { it.isVisible = mode != "0" }
                true
            }
        }
        onToggle(Keys.DISABLE_IMAGE_PREVIEW) { disabled ->
            events.post(ChangeDisableImagePreviewEvent(disabled))
            if (disabled) {
                events.post(ChangeOnlyDisablePreviewInVideoAndGifPostsEvent(false))
                video?.isChecked = false
            }
        }
        onToggle(Keys.ONLY_DISABLE_PREVIEW_IN_VIDEO_AND_GIF_POSTS) { disabled ->
            events.post(ChangeOnlyDisablePreviewInVideoAndGifPostsEvent(disabled))
            if (disabled) {
                events.post(ChangeDisableImagePreviewEvent(false))
                images?.isChecked = false
            }
        }
    }
}

@Composable
fun DataSavingModeSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
