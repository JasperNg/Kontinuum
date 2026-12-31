package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceScreen
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.asynctasks.DeleteAllThemes
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class GlobalSettingsManagementPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @Named("light_theme") lateinit var lightThemeSharedPreferences: SharedPreferences
    @Inject @Named("dark_theme") lateinit var darkThemeSharedPreferences: SharedPreferences
    @Inject @Named("amoled_theme") lateinit var amoledThemeSharedPreferences: SharedPreferences
    @Inject @Named("main_activity_tabs") lateinit var mainActivityTabsSharedPreferences: SharedPreferences
    @Inject @Named("nsfw_and_spoiler") lateinit var nsfwAndBlurringSharedPreferences: SharedPreferences
    @Inject lateinit var executor: Executor

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.global_settings_management_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        confirm(Keys.DELETE_ALL_THEMES_IN_DATABASE) {
            viewLifecycleOwner.lifecycleScope.launch {
                DeleteAllThemes.deleteAllThemes(
                    mRedditDataRoomDatabase, lightThemeSharedPreferences, darkThemeSharedPreferences,
                    amoledThemeSharedPreferences,
                )
                notifyReset(R.string.delete_all_themes_success)
            }
        }
        confirm(Keys.DELETE_ALL_LEGACY_SETTINGS) {
            deleteLegacySettings()
            Toast.makeText(mActivity, R.string.delete_all_legacy_settings_success, Toast.LENGTH_SHORT).show()
        }
        confirm(Keys.RESET_ALL_SETTINGS) {
            mSharedPreferences.edit().clear().apply()
            mainActivityTabsSharedPreferences.edit().clear().apply()
            nsfwAndBlurringSharedPreferences.edit().clear().apply()
            notifyReset(R.string.reset_all_settings_success)
        }
    }

    private fun confirm(key: String, action: () -> Unit) {
        onSettingClick(key) {
            MaterialAlertDialogBuilder(mActivity, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.are_you_sure)
                .setPositiveButton(R.string.yes) { _, _ -> action() }
                .setNegativeButton(R.string.no, null)
                .show()
        }
    }

    private fun notifyReset(message: Int) {
        Toast.makeText(mActivity, message, Toast.LENGTH_SHORT).show()
        EventBus.getDefault().post(RecreateActivityEvent())
    }

    private fun deleteLegacySettings() {
        val sortKeys = listOf(
            Keys.SORT_TYPE_ALL_POST_LEGACY,
            Keys.SORT_TIME_ALL_POST_LEGACY,
            Keys.SORT_TYPE_POPULAR_POST_LEGACY,
            Keys.SORT_TIME_POPULAR_POST_LEGACY,
        )
        val layoutKeys = listOf(Keys.POST_LAYOUT_ALL_POST_LEGACY, Keys.POST_LAYOUT_POPULAR_POST_LEGACY)
        val legacyKeys = listOf(
            Keys.MAIN_PAGE_TAB_1_TITLE_LEGACY,
            Keys.MAIN_PAGE_TAB_2_TITLE_LEGACY,
            Keys.MAIN_PAGE_TAB_3_TITLE_LEGACY,
            Keys.MAIN_PAGE_TAB_1_POST_TYPE_LEGACY,
            Keys.MAIN_PAGE_TAB_2_POST_TYPE_LEGACY,
            Keys.MAIN_PAGE_TAB_3_POST_TYPE_LEGACY,
            Keys.MAIN_PAGE_TAB_1_NAME_LEGACY,
            Keys.MAIN_PAGE_TAB_2_NAME_LEGACY,
            Keys.MAIN_PAGE_TAB_3_NAME_LEGACY,
            Keys.NSFW_KEY_LEGACY,
            Keys.BLUR_NSFW_KEY_LEGACY,
            Keys.BLUR_SPOILER_KEY_LEGACY,
            Keys.CONFIRM_TO_EXIT_LEGACY,
            Keys.OPEN_LINK_IN_APP_LEGACY,
            Keys.AUTOMATICALLY_TRY_REDGIFS_LEGACY,
            Keys.DO_NOT_SHOW_REDDIT_API_INFO_AGAIN_LEGACY,
            Keys.HIDE_THE_NUMBER_OF_AWARDS_LEGACY,
            Keys.HIDE_COMMENT_AWARDS_LEGACY,
            Keys.IMMERSIVE_INTERFACE_IGNORE_NAV_BAR_KEY_LEGACY,
        )
        mSharedPreferences.removeKeys(legacyKeys + sortKeys + layoutKeys)
        // Only raw files can reach the unprefixed keys that predate account scoping.
        mActivity.getSharedPreferences(Keys.SORT_TYPE_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
            .removeKeys(sortKeys)
        mActivity.getSharedPreferences(Keys.POST_LAYOUT_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
            .removeKeys(layoutKeys)
        mCurrentAccountSharedPreferences.edit().remove(Keys.APPLICATION_ONLY_ACCESS_TOKEN_LEGACY).apply()
    }

    private fun SharedPreferences.removeKeys(keys: List<String>) {
        val editor = edit()
        keys.forEach { editor.remove(it) }
        editor.apply()
    }
}

@Composable
fun GlobalSettingsManagementSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
