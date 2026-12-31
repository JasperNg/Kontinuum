package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Bundle
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.preference.ListPreference
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.roundToInt
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.customviews.preference.SliderPreference
import ml.docilealligator.infinityforreddit.events.*
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.SliderPreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceInt
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class VideoPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.video_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)
        findPreference<ListPreference>(Keys.VIDEO_AUTOPLAY)?.setOnPreferenceChangeListener { _, value ->
            if (value !is String) return@setOnPreferenceChangeListener false
            EventBus.getDefault().post(ChangeVideoAutoplayEvent(value))
            true
        }
        bindSwitch(Keys.MUTE_AUTOPLAYING_VIDEOS, ::ChangeMuteAutoplayingVideosEvent)
        bindSwitch(Keys.REMEMBER_MUTING_OPTION_IN_POST_FEED, ::ChangeRememberMutingOptionInPostFeedEvent)
        bindSwitch(Keys.MUTE_NSFW_VIDEO, ::ChangeMuteNSFWVideoEvent)
        bindSwitch(Keys.AUTOPLAY_NSFW_VIDEOS, ::ChangeAutoplayNsfwVideosEvent)
        bindSwitch(Keys.AUTOPLAY_COMMENT_GIF, ::ChangeAutoplayCommentGifEvent)
        bindSwitch(Keys.EASIER_TO_WATCH_IN_FULL_SCREEN, ::ChangeEasierToWatchInFullScreenEvent)
        bindSwitch(Keys.LEGACY_AUTOPLAY_VIDEO_CONTROLLER_UI, ::ChangeAutoplayVideoControllerUIEvent)
        bindOffset(
            Keys.START_AUTOPLAY_VISIBLE_AREA_OFFSET_PORTRAIT,
            R.string.settings_start_autoplay_visible_area_offset_portrait_summary, Configuration.ORIENTATION_PORTRAIT,
        )
        bindOffset(
            Keys.START_AUTOPLAY_VISIBLE_AREA_OFFSET_LANDSCAPE,
            R.string.settings_start_autoplay_visible_area_offset_landscape_summary, Configuration.ORIENTATION_LANDSCAPE,
        )
    }

    private fun bindOffset(key: String, summary: Int, orientation: Int) {
        findPreference<SliderPreference>(key)?.apply {
            setSummaryTemplate(summary)
            setOnPreferenceChangeListener { _, value ->
                if (value !is Int) return@setOnPreferenceChangeListener false
                if (resources.configuration.orientation == orientation) notifyOffset(value)
                true
            }
        }
    }
}

private fun notifyOffset(value: Int) {
    EventBus.getDefault().post(ChangeStartAutoplayVisibleAreaOffsetEvent(value.toDouble()))
}

@Composable
fun VideoPreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    PreferenceScreen(modifier) {
        settingSwitch(
            preferences, Keys.MUTE_VIDEO, R.string.settings_mute_video_title,
            icon = R.drawable.ic_mute_preferences_day_night_24dp,
        )
        settingSwitch(
            preferences, Keys.MUTE_NSFW_VIDEO, R.string.settings_mute_nsfw_video_title,
            icon = R.drawable.ic_mute_preferences_day_night_24dp,
        ) { EventBus.getDefault().post(ChangeMuteNSFWVideoEvent(it)) }
        settingSwitch(
            preferences, Keys.VIDEO_PLAYER_IGNORE_NAV_BAR,
            R.string.settings_video_player_ignore_nav_bar_title,
            summary = R.string.settings_video_player_ignore_nav_bar_summary,
        )
        settingSwitch(
            preferences, Keys.VIDEO_PLAYER_AUTOMATIC_LANDSCAPE_ORIENTATION,
            R.string.settings_video_player_automatic_landscape_orientation,
        )
        settingSwitch(
            preferences, Keys.PLAY_SHORT_CLIP_HOSTS_INLINE,
            R.string.settings_play_short_clip_hosts_inline_title, default = true,
            summary = R.string.settings_play_short_clip_hosts_inline_summary,
        )
        settingSwitch(preferences, Keys.LOOP_VIDEO, R.string.settings_loop_video_title, default = true)
        settingList(
            preferences, Keys.DEFAULT_PLAYBACK_SPEED, R.string.settings_default_playback_speed_title, "100",
            R.array.default_playback_speed, R.array.default_playback_speed_values,
        )
        settingList(
            preferences, Keys.REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING,
            R.string.settings_reddit_video_default_resolution, "0",
            R.array.settings_reddit_video_default_resolution,
            R.array.settings_reddit_video_default_resolution_values,
        )
        settingCategory(R.string.settings_video_autoplay_title)
        settingList(
            preferences, Keys.VIDEO_AUTOPLAY, R.string.settings_video_autoplay_title, "0",
            R.array.settings_video_autoplay, R.array.settings_video_autoplay_values,
        ) { EventBus.getDefault().post(ChangeVideoAutoplayEvent(it)) }
        settingList(
            preferences, Keys.SIMULTANEOUS_AUTOPLAY_LIMIT,
            R.string.settings_simultaneous_autoplay_limit_title, "1",
            R.array.settings_simultaneous_autoplay_limit,
            R.array.settings_simultaneous_autoplay_limit_values,
        )
        settingSwitch(
            preferences, Keys.LEGACY_AUTOPLAY_VIDEO_CONTROLLER_UI,
            R.string.settings_legacy_autoplay_video_controller_ui_title,
        ) { EventBus.getDefault().post(ChangeAutoplayVideoControllerUIEvent(it)) }
        settingSwitch(
            preferences, Keys.MUTE_AUTOPLAYING_VIDEOS, R.string.settings_mute_autoplaying_videos_title,
            default = true, icon = R.drawable.ic_mute_preferences_day_night_24dp,
        ) { EventBus.getDefault().post(ChangeMuteAutoplayingVideosEvent(it)) }
        settingSwitch(
            preferences, Keys.REMEMBER_MUTING_OPTION_IN_POST_FEED, R.string.settings_remember_mute,
        ) { EventBus.getDefault().post(ChangeRememberMutingOptionInPostFeedEvent(it)) }
        settingSwitch(
            preferences, Keys.AUTOPLAY_NSFW_VIDEOS, R.string.settings_autoplay_nsfw_videos_title,
            default = true,
        ) { EventBus.getDefault().post(ChangeAutoplayNsfwVideosEvent(it)) }
        settingSwitch(
            preferences, Keys.AUTOPLAY_COMMENT_GIF, R.string.settings_autoplay_comment_gif_title,
            default = true, summary = R.string.settings_autoplay_comment_gif_summary,
        ) { EventBus.getDefault().post(ChangeAutoplayCommentGifEvent(it)) }
        settingSwitch(
            preferences, Keys.EASIER_TO_WATCH_IN_FULL_SCREEN,
            R.string.settings_easier_to_watch_in_full_screen_title,
        ) { EventBus.getDefault().post(ChangeEasierToWatchInFullScreenEvent(it)) }
        item(key = Keys.START_AUTOPLAY_VISIBLE_AREA_OFFSET_PORTRAIT, contentType = "slider") {
            AutoplayOffset(
                preferences, Keys.START_AUTOPLAY_VISIBLE_AREA_OFFSET_PORTRAIT, 75,
                R.string.settings_start_autoplay_visible_area_offset_portrait_title,
                R.string.settings_start_autoplay_visible_area_offset_portrait_summary,
                Configuration.ORIENTATION_PORTRAIT,
            )
        }
        item(key = Keys.START_AUTOPLAY_VISIBLE_AREA_OFFSET_LANDSCAPE, contentType = "slider") {
            AutoplayOffset(
                preferences, Keys.START_AUTOPLAY_VISIBLE_AREA_OFFSET_LANDSCAPE, 50,
                R.string.settings_start_autoplay_visible_area_offset_landscape_title,
                R.string.settings_start_autoplay_visible_area_offset_landscape_summary,
                Configuration.ORIENTATION_LANDSCAPE,
            )
        }
    }
}

@Composable
private fun AutoplayOffset(
    preferences: SharedPreferences,
    key: String,
    default: Int,
    title: Int,
    summary: Int,
    orientation: Int,
) {
    val currentOrientation = LocalConfiguration.current.orientation
    val stored by rememberSharedPreferenceInt(preferences, key, default)
    var value by remember(stored) { mutableFloatStateOf(stored.toFloat()) }
    SliderPreferenceItem(
        title = stringResource(title),
        value = value,
        onValueChange = { value = it },
        valueRange = 0f..100f,
        steps = 99,
        summary = stringResource(summary, value.roundToInt()),
        valueLabel = { "${it.roundToInt()}%" },
        onValueChangeFinished = {
            val offset = value.roundToInt()
            preferences.edit().putInt(key, offset).apply()
            if (currentOrientation == orientation) notifyOffset(offset)
        },
    )
}
