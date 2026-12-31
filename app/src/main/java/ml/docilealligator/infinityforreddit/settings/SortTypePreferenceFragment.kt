package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.ui.components.Choice
import ml.docilealligator.infinityforreddit.ui.settings.ListPreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceCategoryHeader
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceString
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class SortTypePreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.sort_type_preferences, rootKey)
    }
}

@Composable
fun SortTypePreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    PreferenceScreen(modifier) {
        settingCategory(R.string.settings_sort_category_post_feeds)
        settingSwitch(
            preferences, Keys.SAVE_POST_SORT, R.string.settings_save_post_sort_title, default = true,
            summary = R.string.settings_save_post_sort_summary,
        )
        settingList(
            preferences, Keys.SUBREDDIT_DEFAULT_SORT_TYPE,
            R.string.settings_subreddit_default_sort_type_title, "HOT",
            R.array.settings_subreddit_default_sort_type,
            R.array.settings_subreddit_default_sort_type_values,
        )
        settingList(
            preferences, Keys.SUBREDDIT_DEFAULT_SORT_TIME,
            R.string.settings_subreddit_default_sort_time_title, "ALL", R.array.settings_default_sort_time,
            R.array.settings_default_sort_time_values,
        )
        settingList(
            preferences, Keys.USER_DEFAULT_SORT_TYPE, R.string.settings_user_default_sort_type_title, "NEW",
            R.array.settings_user_default_sort_type, R.array.settings_user_default_sort_type_values,
        )
        settingList(
            preferences, Keys.USER_DEFAULT_SORT_TIME, R.string.settings_user_default_sort_time_title, "ALL",
            R.array.settings_default_sort_time, R.array.settings_default_sort_time_values,
        )
        settingCategory(R.string.settings_sort_category_comments)
        settingSwitch(
            preferences, Keys.SAVE_COMMENT_SORT, R.string.settings_save_comment_sort_title, default = true,
            summary = R.string.settings_save_comment_sort_summary,
        )
        settingList(
            preferences, Keys.COMMENT_DEFAULT_SORT_TYPE, R.string.settings_comment_default_sort_type_title,
            "CONFIDENCE", R.array.settings_comment_default_sort_type,
            R.array.settings_comment_default_sort_type_values,
        )
        settingSwitch(
            preferences, Keys.RESPECT_SUBREDDIT_RECOMMENDED_COMMENT_SORT_TYPE,
            R.string.settings_respect_subreddit_recommended_comment_sort_type_title,
            summary = R.string.settings_respect_subreddit_recommended_comment_sort_type_summary,
        )
    }
}

internal fun LazyListScope.settingCategory(@StringRes title: Int) {
    item(key = title, contentType = "category") { PreferenceCategoryHeader(stringResource(title)) }
}

internal fun LazyListScope.settingSwitch(
    preferences: SharedPreferences,
    key: String,
    @StringRes title: Int,
    default: Boolean = false,
    @StringRes summary: Int? = null,
    icon: Int? = null,
    onChanged: (Boolean) -> Unit = {},
) {
    item(key = key, contentType = "switch") {
        StoredSwitch(preferences, key, title, default, summary?.let { stringResource(it) }, icon, onChanged)
    }
}

internal fun LazyListScope.settingList(
    preferences: SharedPreferences,
    key: String,
    @StringRes title: Int,
    default: String,
    @ArrayRes entries: Int,
    @ArrayRes entryValues: Int,
    @StringRes summary: Int? = null,
    icon: Int? = null,
    onChanged: (String) -> Unit = {},
) {
    item(key = key, contentType = "list") {
        val value by rememberSharedPreferenceString(preferences, key, default)
        val resources = LocalResources.current
        val choices = remember(resources, entries, entryValues) {
            val labels = resources.getStringArray(entries)
            resources.getStringArray(entryValues).zip(labels) { v, label -> Choice(v, label) }
        }
        ListPreferenceItem(
            title = stringResource(title),
            choices = choices,
            value = value,
            summary = summary?.let { stringResource(it, choices.firstOrNull { it.value == value }?.label.orEmpty()) },
            icon = icon,
            onValueChange = {
                preferences.edit().putString(key, it).apply()
                onChanged(it)
            },
        )
    }
}
