package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.preference.ListPreference
import androidx.preference.SwitchPreference
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.*
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceNavigationItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class PostPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.post_preferences, rootKey)
        findPreference<ListPreference>(Keys.DEFAULT_POST_LAYOUT_UNFOLDED_KEY)?.isVisible =
            mActivity.defaultSharedPreferences.getBoolean(Keys.ENABLE_FOLD_SUPPORT, false)

        bindLayout(Keys.DEFAULT_POST_LAYOUT_KEY, ::ChangeDefaultPostLayoutEvent)
        bindLayout(Keys.DEFAULT_POST_LAYOUT_UNFOLDED_KEY, ::ChangeDefaultPostLayoutUnfoldedEvent)
        bindLayout(Keys.DEFAULT_LINK_POST_LAYOUT_KEY, ::ChangeDefaultLinkPostLayoutEvent)
        bindSwitch(Keys.SHOW_DIVIDER_IN_COMPACT_LAYOUT, ::ShowDividerInCompactLayoutPreferenceEvent)
        bindSwitch(Keys.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, ::ShowThumbnailOnTheLeftInCompactLayoutEvent)
        bindSwitch(Keys.SHOW_ABSOLUTE_NUMBER_OF_VOTES, ::ChangeShowAbsoluteNumberOfVotesEvent)
        bindSwitch(Keys.LONG_PRESS_TO_HIDE_TOOLBAR_IN_COMPACT_LAYOUT, ::ChangeLongPressToHideToolbarInCompactLayoutEvent)
        bindSwitch(Keys.POST_COMPACT_LAYOUT_TOOLBAR_HIDDEN_BY_DEFAULT, ::ChangeCompactLayoutToolbarHiddenByDefaultEvent)
        bindSwitch(Keys.HIDE_POST_TYPE, ::ChangeHidePostTypeEvent)
        bindSwitch(Keys.HIDE_POST_FLAIR, ::ChangeHidePostFlairEvent)
        bindSwitch(Keys.HIDE_SUBREDDIT_AND_USER_PREFIX, ::ChangeHideSubredditAndUserPrefixEvent)
        bindSwitch(Keys.HIDE_THE_NUMBER_OF_VOTES, ::ChangeHideTheNumberOfVotesEvent)
        bindSwitch(Keys.HIDE_THE_NUMBER_OF_COMMENTS, ::ChangeHideTheNumberOfCommentsEvent)
        bindSwitch(Keys.HIDE_TEXT_POST_CONTENT, ::ChangeHideTextPostContent)
        bindSwitch(Keys.FIXED_HEIGHT_PREVIEW_IN_CARD, ::ChangeFixedHeightPreviewInCardEvent)
    }

    private fun bindLayout(key: String, event: (Int) -> Any) {
        findPreference<ListPreference>(key)?.setOnPreferenceChangeListener { _, raw ->
            val value = (raw as? String)?.toIntOrNull() ?: return@setOnPreferenceChangeListener false
            EventBus.getDefault().post(event(value))
            true
        }
    }
}

internal fun CustomFontPreferenceFragmentCompat.bindSwitch(key: String, event: (Boolean) -> Any) {
    findPreference<SwitchPreference>(key)?.setOnPreferenceChangeListener { _, raw ->
        if (raw !is Boolean) return@setOnPreferenceChangeListener false
        EventBus.getDefault().post(event(raw))
        true
    }
}

@Composable
fun PostPreferenceScreen(
    preferences: SharedPreferences,
    modifier: Modifier = Modifier,
    onOpenColumns: () -> Unit,
) {
    val foldEnabled by rememberSharedPreferenceBoolean(preferences, Keys.ENABLE_FOLD_SUPPORT)
    PreferenceScreen(modifier) {
        settingList(
            preferences, Keys.DEFAULT_POST_LAYOUT_KEY, R.string.settings_default_post_layout, "0",
            R.array.settings_default_post_layout, R.array.settings_default_post_layout_values,
        ) { EventBus.getDefault().post(ChangeDefaultPostLayoutEvent(it.toInt())) }
        if (foldEnabled) {
            settingList(
                preferences, Keys.DEFAULT_POST_LAYOUT_UNFOLDED_KEY,
                R.string.settings_default_post_layout_unfolded, "0", R.array.settings_default_post_layout,
                R.array.settings_default_post_layout_values,
            ) { EventBus.getDefault().post(ChangeDefaultPostLayoutUnfoldedEvent(it.toInt())) }
        }
        settingList(
            preferences, Keys.DEFAULT_LINK_POST_LAYOUT_KEY, R.string.settings_default_link_post_layout,
            "-1", R.array.settings_default_link_post_layout,
            R.array.settings_default_link_post_layout_values,
        ) { EventBus.getDefault().post(ChangeDefaultLinkPostLayoutEvent(it.toInt())) }
        settingList(
            preferences, Keys.POST_FEED_TOP_BUFFER, R.string.settings_post_feed_top_buffer_title, "0",
            R.array.settings_post_feed_top_buffer, R.array.settings_post_feed_top_buffer_values,
            summary = R.string.settings_post_feed_top_buffer_summary,
        )
        item(key = "columns", contentType = "navigation") {
            PreferenceNavigationItem(stringResource(R.string.settings_number_of_columns_in_post_feed_title), onClick = onOpenColumns)
        }
        settingSwitch(
            preferences, Keys.HIDE_POST_TYPE, R.string.settings_hide_post_type,
        ) { EventBus.getDefault().post(ChangeHidePostTypeEvent(it)) }
        settingSwitch(
            preferences, Keys.POST_TYPE_TRIANGLE_INDICATOR, R.string.settings_post_type_triangle_indicator,
            summary = R.string.settings_post_type_triangle_indicator_summary,
        )
        settingSwitch(
            preferences, Keys.HIDE_POST_TYPE_INDICATOR, R.string.settings_hide_post_type_indicator_title,
            summary = R.string.settings_hide_post_type_indicator_summary,
        )
        settingSwitch(
            preferences, Keys.HIDE_IMAGE_COUNT_IN_GALLERY,
            R.string.settings_hide_image_count_in_gallery_title,
            summary = R.string.settings_hide_image_count_in_gallery_summary,
        )
        settingSwitch(
            preferences, Keys.HIDE_POST_FLAIR, R.string.settings_hide_post_flair,
        ) { EventBus.getDefault().post(ChangeHidePostFlairEvent(it)) }
        settingSwitch(
            preferences, Keys.HIDE_SUBREDDIT_AND_USER_PREFIX,
            R.string.settings_hide_subreddit_and_user_prefix,
        ) { EventBus.getDefault().post(ChangeHideSubredditAndUserPrefixEvent(it)) }
        settingSwitch(
            preferences, Keys.HIDE_THE_NUMBER_OF_VOTES, R.string.settings_hide_the_number_of_votes,
        ) { EventBus.getDefault().post(ChangeHideTheNumberOfVotesEvent(it)) }
        settingSwitch(
            preferences, Keys.HIDE_THE_NUMBER_OF_COMMENTS, R.string.settings_hide_the_number_of_comments,
        ) { EventBus.getDefault().post(ChangeHideTheNumberOfCommentsEvent(it)) }
        settingSwitch(
            preferences, Keys.HIDE_TEXT_POST_CONTENT, R.string.settings_hide_text_post_content,
        ) { EventBus.getDefault().post(ChangeHideTextPostContent(it)) }
        settingSwitch(
            preferences, Keys.FIXED_HEIGHT_PREVIEW_IN_CARD,
            R.string.settings_fixed_height_preview_in_card_title,
        ) { EventBus.getDefault().post(ChangeFixedHeightPreviewInCardEvent(it)) }
        settingSwitch(
            preferences, Keys.SHOW_GALLERY_MEDIA_AS_GRID, R.string.settings_show_gallery_media_as_grid,
            default = true,
        )
        settingCategory(R.string.post_layout_compact)
        settingList(
            preferences, Keys.POST_COMPACT_THUMBNAIL_SIZE, R.string.settings_post_compact_thumbnail_size,
            "112", R.array.settings_post_compact_thumbnail_size,
            R.array.settings_post_compact_thumbnail_size_values,
        )
        settingSwitch(
            preferences, Keys.SHOW_DIVIDER_IN_COMPACT_LAYOUT,
            R.string.settings_show_divider_in_compact_layout, default = true,
        ) { EventBus.getDefault().post(ShowDividerInCompactLayoutPreferenceEvent(it)) }
        settingSwitch(
            preferences, Keys.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT,
            R.string.settings_show_thumbnail_on_the_left_in_compact_layout,
        ) { EventBus.getDefault().post(ShowThumbnailOnTheLeftInCompactLayoutEvent(it)) }
        settingSwitch(
            preferences, Keys.LONG_PRESS_TO_HIDE_TOOLBAR_IN_COMPACT_LAYOUT,
            R.string.settings_long_press_to_hide_toolbar_in_compact_layout_title,
        ) { EventBus.getDefault().post(ChangeLongPressToHideToolbarInCompactLayoutEvent(it)) }
        settingSwitch(
            preferences, Keys.POST_COMPACT_LAYOUT_TOOLBAR_HIDDEN_BY_DEFAULT,
            R.string.settings_post_compact_layout_toolbar_hidden_by_default_title,
        ) { EventBus.getDefault().post(ChangeCompactLayoutToolbarHiddenByDefaultEvent(it)) }
        settingCategory(R.string.post_layout_gallery)
        settingSwitch(
            preferences, Keys.CLICK_TO_SHOW_MEDIA_IN_GALLERY_LAYOUT,
            R.string.settings_click_to_show_media_in_gallery_layout, default = true,
            summary = R.string.settings_click_to_show_media_in_gallery_layout_summary,
        )
        settingSwitch(
            preferences, Keys.MEDIA_ONLY_POSTS_IN_GALLERY_LAYOUT,
            R.string.settings_media_only_posts_in_gallery_layout_title, default = true,
            summary = R.string.settings_media_only_posts_in_gallery_layout_summary,
        )
    }
}
