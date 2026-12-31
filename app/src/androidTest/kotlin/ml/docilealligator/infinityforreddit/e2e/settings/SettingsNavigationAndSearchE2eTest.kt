package ml.docilealligator.infinityforreddit.e2e.settings

import android.os.Build
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.adapters.SettingsSearchAdapter
import ml.docilealligator.infinityforreddit.settings.*
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsNavigationAndSearchE2eTest : SettingsE2eTest() {
    @Test fun categoriesAndAccountDestinations() = settings {
        for (heading in listOf(R.string.settings_group_account, R.string.settings_group_themes,
            R.string.settings_group_global, R.string.settings_group_other)) {
            row { it.title?.toString() == label(heading) }
        }
        open<VideoPreferenceFragment>()
        pref("mute_video")
        back<MainPreferenceFragment>()
        open<SortTypePreferenceFragment>()
        pref("subreddit_default_sort_type")
        back<MainPreferenceFragment>()
        open<MiscellaneousPreferenceFragment>()
        pref("resume_where_i_left_off")
        back<MainPreferenceFragment>()
        open<AccountSettingsManagementPreferenceFragment>()
        pref("reset_account_settings")
        pref("copy_settings_from_account")
    }

    @Test fun historyRecentlyVisitedAndContentWarning() = settings {
        open<PostHistoryFragment>()
        node(R.string.settings_save_read_posts_title)
        node(R.string.settings_limit_history_size_title)
        back<MainPreferenceFragment>()
        open<RecentlyVisitedPreferenceFragment>()
        node(R.string.settings_save_recently_visited_title)
        back<MainPreferenceFragment>()
        open<NsfwAndSpoilerFragment>()
        node(R.string.warning)
        node(R.string.do_not_agree).performClick()
        awaitScreen<MainPreferenceFragment>()
    }

    @Test fun interfaceTabsBarImmersionDrawerAndTime() = settings {
        open<InterfacePreferenceFragment>()
        pref("center_tabs")
        open<CustomizeMainPageTabsFragment>()
        node(R.string.settings_enable_tabs)
        onView(withId(R.id.tabs_title_text_view_customize_main_page_tabs_fragment))
            .check(matches(withText(R.string.settings_edit_tabs_title)))
        back<InterfacePreferenceFragment>()
        open<CustomizeBottomAppBarFragment>()
        node(R.string.settings_main_activity_bottom_app_bar_group_summary)
        scrollTo(label(R.string.settings_other_activities_bottom_app_bar_group_summary))
        back<InterfacePreferenceFragment>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            open<ImmersiveInterfacePreferenceFragment>()
            pref("immersive_interface")
            back<InterfacePreferenceFragment>()
        }
        open<NavigationDrawerPreferenceFragment>()
        pref("collapse_account_section")
        back<InterfacePreferenceFragment>()
        open<TimeFormatPreferenceFragment>()
        pref("show_elapsed_time")
    }

    @Test fun postLayoutsColumnsDetailsAndComments() = settings {
        open<InterfacePreferenceFragment>()
        open<PostPreferenceFragment>()
        pref("default_post_layout")
        open<NumberOfColumnsInPostFeedPreferenceFragment>()
        pref("number_of_columns_in_post_feed_portrait")
        pref("number_of_columns_in_post_feed_landscape")
        back<PostPreferenceFragment>()
        back<InterfacePreferenceFragment>()
        open<PostDetailsPreferenceFragment>()
        pref("comment_thread_continuity_capacity")
        back<InterfacePreferenceFragment>()
        open<CommentPreferenceFragment>()
        pref("show_comment_divider")
    }

    @Test fun gesturesAndBothSwipeActionEditors() = settings {
        open<GesturesAndButtonsPreferenceFragment>()
        pref("pull_to_refresh")
        open<SwipeActionPreferenceFragment>()
        pref("swipe_action_threshold")
        open<PostSwipeActionPreferenceFragment>()
        pref("enable_swipe_action")
        back<SwipeActionPreferenceFragment>()
        open<CommentSwipeActionPreferenceFragment>()
        pref("enable_comment_swipe_action")
    }

    @Test fun fontSamplesAndThemeLibraryEntry() = settings {
        open<InterfacePreferenceFragment>()
        open<FontPreferenceFragment>()
        pref("font_family")
        open<FontPreviewFragment>()
        node(R.string.default_font_font_preview)
        scrollTo("Atkinson Hyperlegible Bold")
        back<FontPreferenceFragment>()
        back<InterfacePreferenceFragment>()
        back<MainPreferenceFragment>()
        open<ThemePreferenceFragment>()
        pref("theme")
        pref("manage_themes")
    }

    @Test fun permissionsStorageConnectivityAndDevice() {
        e2e.grantNotificationPermission()
        settings {
            open<NotificationPreferenceFragment>()
            pref("enable_notification")
            back<MainPreferenceFragment>()
            open<DownloadLocationPreferenceFragment>()
            pref("image_download_location")
            pref("video_download_location")
            back<MainPreferenceFragment>()
            open<DataSavingModePreferenceFragment>()
            pref("data_saving_mode")
            back<MainPreferenceFragment>()
            open<ProxyPreferenceFragment>()
            pref("proxy_enabled")
            back<MainPreferenceFragment>()
            open<DevicePreferenceFragment>()
            pref("enable_fold_support")
            pref("post_feed_max_resolution")
        }
    }

    @Test fun apiOverridesBackupAndGlobalManagement() = settings {
        open<APIKeysPreferenceFragment>()
        pref(label(R.string.enable_api_key_overrides_pref_key))
        back<MainPreferenceFragment>()
        open<BackupAndRestorePreferenceFragment>()
        pref("backup_settings")
        pref("restore_settings")
        back<MainPreferenceFragment>()
        open<GlobalSettingsManagementPreferenceFragment>()
        pref("delete_all_legacy_settings")
        pref("reset_all_settings")
    }

    @Test fun diagnosticsAndCrashLogActionsEvenWithNoLogs() = settings {
        open<DebugPreferenceFragment>()
        pref("screen_width_dp")
        pref("api_statistics")
        back<MainPreferenceFragment>()
        open<CrashReportsFragment>()
        e2e.waitUntil {
            main {
                val menu = resumed()?.findViewById<Toolbar>(R.id.toolbar_settings_activity)?.menu
                menu?.findItem(R.id.action_export_logs_crash_reports_fragment)?.isVisible == true &&
                    menu.findItem(R.id.action_delete_logs_crash_reports_fragment)?.isVisible == true
            }
        }
    }

    @Test fun aboutCreditsLibrariesAndTranslators() = settings {
        open<AboutPreferenceFragment>()
        pref("version")
        pref("check_for_updates")
        open<CreditsPreferenceFragment>()
        pref("crosspost_icon")
        back<AboutPreferenceFragment>()
        open<AcknowledgementFragment>()
        node("ExoPlayer")
        back<AboutPreferenceFragment>()
        open<TranslationFragment>()
        node(Translation.getTranslationContributors().first().language)
    }

    private fun query(value: String) {
        onView(withId(R.id.search_edit_text_settings_search_fragment))
            .perform(replaceText(value), closeSoftKeyboard())
    }

    private fun result(term: String, titleId: Int, vararg path: Int) {
        query(term)
        val title = label(titleId)
        // "Font" is both a navigation result under Interface and a heading under Interface › Font.
        val breadcrumb = path.joinToString(" › ") { label(it) }
        e2e.waitUntil {
            main {
                val list = current()?.view?.findViewById<RecyclerView>(R.id.recycler_view_settings_search_fragment)
                val adapter = list?.adapter as? SettingsSearchAdapter
                val index = adapter?.filteredItems?.indexOfFirst {
                    it.title == title && it.breadcrumb == breadcrumb
                } ?: -1
                if (index < 0) return@main false
                val row = list!!.findViewHolderForAdapterPosition(index)?.itemView
                val resultTitle = row?.findViewById<TextView>(R.id.title_item_settings_search)
                if (resultTitle == null || !isDisplayingAtLeast(90).matches(resultTitle)) {
                    list.scrollToPosition(index)
                    return@main false
                }
                resultTitle.text.toString() == title &&
                    row.findViewById<TextView>(R.id.breadcrumb_item_settings_search).text.toString() == breadcrumb
            }
        }
        onView(allOf(withId(R.id.title_item_settings_search), withText(title),
            hasSibling(allOf(withId(R.id.breadcrumb_item_settings_search), withText(breadcrumb)))))
            .check(matches(isDisplayed())).perform(click())
    }

    @Test fun searchOpensMatchingRowsAndRestoresQueryOnBack() = settings {
        onView(withId(R.id.action_search_settings)).perform(click())
        awaitScreen<SettingsSearchFragment>()
        result("  CeNter Tabs  ", R.string.settings_center_tabs_title, R.string.settings_interface_title)
        awaitScreen<InterfacePreferenceFragment>()
        onView(withText(R.string.settings_center_tabs_title)).check(matches(isDisplayed()))
        back<SettingsSearchFragment>()
        onView(withId(R.id.search_edit_text_settings_search_fragment)).check(matches(withText("  CeNter Tabs  ")))
        result("Check for updates", R.string.settings_check_for_updates, R.string.settings_about_master_title)
        awaitScreen<AboutPreferenceFragment>()
        onView(withText(R.string.settings_check_for_updates)).check(matches(isDisplayed()))
    }

    @Test fun searchClearsEmptyResultsAndOpensNestedDestinations() = settings {
        onView(withId(R.id.action_search_settings)).perform(click())
        awaitScreen<SettingsSearchFragment>()
        query("no-match-kontinuum-437")
        node(R.string.settings_search_no_results)
        compose.onNodeWithContentDescription(label(R.string.post_filter_clear_display_filters)).performClick()
        onView(withId(R.id.search_edit_text_settings_search_fragment)).check(matches(withText("")))
        result("Font", R.string.settings_font_title, R.string.settings_interface_title)
        awaitScreen<FontPreferenceFragment>()
        pref("font_size")
        back<SettingsSearchFragment>()
        result("Swipe", R.string.settings_post_swipe_actions_title,
            R.string.settings_gestures_and_buttons_title, R.string.settings_swipe_actions_title)
        awaitScreen<PostSwipeActionPreferenceFragment>()
        pref("enable_swipe_action")
        back<SettingsSearchFragment>()
        result(label(R.string.settings_post_filter_title), R.string.settings_post_filter_title,
            R.string.settings_activity_label, R.string.settings_group_account)
        awaitScreen<MainPreferenceFragment>()
        assertEquals(0, main { current()!!.parentFragmentManager.backStackEntryCount })
        onView(withText(R.string.settings_post_filter_title)).check(matches(isDisplayed()))
    }
}
