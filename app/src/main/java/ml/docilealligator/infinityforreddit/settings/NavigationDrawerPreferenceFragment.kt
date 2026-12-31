package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.preference.Preference
import androidx.preference.SwitchPreference
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeHideKarmaEvent
import ml.docilealligator.infinityforreddit.events.ChangeNavigationDrawerSectionsEvent
import ml.docilealligator.infinityforreddit.events.ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

@Immutable
private data class DrawerToggle(val key: String, val title: Int, val default: Boolean = false)

private val sections = listOf(
    DrawerToggle(
        Keys.COLLAPSE_ACCOUNT_SECTION,
        R.string.settings_collapse_account_section_title,
    ),
    DrawerToggle(
        Keys.COLLAPSE_REDDIT_SECTION,
        R.string.settings_collapse_reddit_section_title,
    ),
    DrawerToggle(
        Keys.COLLAPSE_POST_SECTION,
        R.string.settings_collapse_post_section_title,
    ),
    DrawerToggle(
        Keys.COLLAPSE_PREFERENCES_SECTION,
        R.string.settings_collapse_preferences_section_title,
    ),
    DrawerToggle(
        Keys.COLLAPSE_FAVORITE_SUBREDDITS_SECTION,
        R.string.settings_collapse_favorite_subreddits_section_title,
    ),
    DrawerToggle(
        Keys.COLLAPSE_SUBSCRIBED_SUBREDDITS_SECTION,
        R.string.settings_collapse_subscribed_subreddits_section_title,
    ),
    DrawerToggle(
        Keys.HIDE_FAVORITE_SUBREDDITS_SECTION,
        R.string.settings_hide_favorite_subreddits_sections_title,
    ),
    DrawerToggle(
        Keys.HIDE_SUBSCRIBED_SUBREDDITS_SECTIONS,
        R.string.settings_hide_subscribed_subreddits_sections_title,
    ),
)

private val quickToggles = listOf(
    DrawerToggle(
        Keys.SHOW_THEME_TOGGLE_IN_NAVIGATION_DRAWER,
        R.string.settings_show_theme_toggle_in_navigation_drawer_title, default = true,
    ),
    DrawerToggle(
        Keys.SHOW_NSFW_TOGGLE_IN_NAVIGATION_DRAWER,
        R.string.settings_show_nsfw_toggle_in_navigation_drawer_title, default = true,
    ),
    DrawerToggle(
        Keys.SHOW_THUMBNAIL_ON_THE_LEFT_TOGGLE_IN_NAVIGATION_DRAWER,
        R.string.settings_show_thumbnail_on_the_left_toggle_in_navigation_drawer_title,
    ),
    DrawerToggle(
        Keys.SHOW_RESUME_TOGGLE_IN_NAVIGATION_DRAWER,
        R.string.settings_show_resume_toggle_in_navigation_drawer_title,
    ),
)

class NavigationDrawerPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.sharedPreferencesName = Keys.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE
        setPreferencesFromResource(R.xml.navigation_drawer_preferences, rootKey)
        bindSwitch(Keys.SHOW_AVATAR_ON_THE_RIGHT, ::ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent)
        bindSwitch(Keys.HIDE_ACCOUNT_KARMA_NAV_BAR, ::ChangeHideKarmaEvent)

        val listener = Preference.OnPreferenceChangeListener { _, _ ->
            // The drawer re-reads preferences, so wait until AndroidX persists this edit.
            Handler(Looper.getMainLooper()).post { notifyDrawer() }
            true
        }
        for (toggle in sections + quickToggles) {
            findPreference<SwitchPreference>(toggle.key)?.onPreferenceChangeListener = listener
        }
    }
}

private fun notifyDrawer() {
    EventBus.getDefault().post(ChangeNavigationDrawerSectionsEvent())
}

/** Pass the account-scoped navigation drawer preferences. */
@Composable
fun NavigationDrawerPreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    PreferenceScreen(modifier) {
        settingSwitch(preferences, Keys.SHOW_AVATAR_ON_THE_RIGHT, R.string.settings_show_avatar_on_the_right) {
            EventBus.getDefault().post(ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent(it))
        }
        for (toggle in sections) {
            settingSwitch(preferences, toggle.key, toggle.title, toggle.default) { notifyDrawer() }
        }
        settingSwitch(preferences, Keys.HIDE_ACCOUNT_KARMA_NAV_BAR, R.string.settings_navigation_drawer_enable_hide_karma_title) {
            EventBus.getDefault().post(ChangeHideKarmaEvent(it))
        }
        settingCategory(R.string.settings_quick_toggles_title)
        for (toggle in quickToggles) {
            settingSwitch(preferences, toggle.key, toggle.title, toggle.default) { notifyDrawer() }
        }
    }
}
