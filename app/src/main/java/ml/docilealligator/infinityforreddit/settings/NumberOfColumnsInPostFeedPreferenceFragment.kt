package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.preference.Preference
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeNColumnsEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

@Immutable
private data class ColumnSetting(val key: String, val title: Int, val default: String, val unfolded: Boolean = false)

private val layouts = listOf(
    R.string.post_layout_card to listOf(
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT,
            R.string.settings_number_of_columns_in_post_feed_portrait_title, "1",
        ),
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE,
            R.string.settings_number_of_columns_in_post_feed_landscape_title, "2",
        ),
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_UNFOLDED,
            R.string.settings_number_of_columns_in_post_feed_unfolded_portrait_title, "2", unfolded = true,
        ),
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_UNFOLDED,
            R.string.settings_number_of_columns_in_post_feed_unfolded_landscape_title, "2", unfolded = true,
        ),
    ),
    R.string.post_layout_card_2 to listOf(
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_CARD_LAYOUT_2,
            R.string.settings_number_of_columns_in_post_feed_portrait_title, "1",
        ),
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_CARD_LAYOUT_2,
            R.string.settings_number_of_columns_in_post_feed_landscape_title, "2",
        ),
    ),
    R.string.post_layout_compact to listOf(
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_COMPACT_LAYOUT,
            R.string.settings_number_of_columns_in_post_feed_portrait_title, "1",
        ),
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_COMPACT_LAYOUT,
            R.string.settings_number_of_columns_in_post_feed_landscape_title, "2",
        ),
    ),
    R.string.post_layout_gallery to listOf(
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_GALLERY_LAYOUT,
            R.string.settings_number_of_columns_in_post_feed_portrait_title, "2",
        ),
        ColumnSetting(
            Keys.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_GALLERY_LAYOUT,
            R.string.settings_number_of_columns_in_post_feed_landscape_title, "2",
        ),
    ),
)

class NumberOfColumnsInPostFeedPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.number_of_columns_in_post_feed_preferences, rootKey)
        val foldEnabled = mActivity.defaultSharedPreferences.getBoolean(Keys.ENABLE_FOLD_SUPPORT, false)
        val listener = Preference.OnPreferenceChangeListener { _, _ ->
            // Feeds re-read the column count after AndroidX persists it.
            Handler(Looper.getMainLooper()).post { EventBus.getDefault().post(ChangeNColumnsEvent()) }
            true
        }
        for ((_, columns) in layouts) {
            for (column in columns) {
                findPreference<Preference>(column.key)?.apply {
                    isVisible = !column.unfolded || foldEnabled
                    onPreferenceChangeListener = listener
                }
            }
        }
    }
}

@Composable
fun NumberOfColumnsInPostFeedPreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    val foldEnabled by rememberSharedPreferenceBoolean(preferences, Keys.ENABLE_FOLD_SUPPORT)
    PreferenceScreen(modifier) {
        for ((title, columns) in layouts) {
            settingCategory(title)
            for (column in columns) {
                if (column.unfolded && !foldEnabled) continue
                settingList(
                    preferences, column.key, column.title, column.default,
                    R.array.settings_number_of_columns_in_post_feed, R.array.settings_number_of_columns_in_post_feed,
                ) { EventBus.getDefault().post(ChangeNColumnsEvent()) }
            }
        }
    }
}
