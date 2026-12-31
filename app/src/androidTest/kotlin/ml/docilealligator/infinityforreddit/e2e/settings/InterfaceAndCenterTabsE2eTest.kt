package ml.docilealligator.infinityforreddit.e2e.settings

import android.view.ViewGroup
import androidx.compose.ui.test.*
import androidx.preference.ListPreference
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.RootMatchers.isDialog as viewDialog
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.google.android.material.tabs.TabLayout
import kotlin.math.abs
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.CustomizeTabsOrderActivity
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.settings.*
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.junit.Assert.*
import org.junit.Test

class InterfaceAndCenterTabsE2eTest : SettingsE2eTest() {
    private val tabsFile get() = file(Keys.MAIN_PAGE_TABS_SHARED_PREFERENCES_FILE)

    private fun changeCentering(enabled: Boolean) {
        settings {
            open<InterfacePreferenceFragment>()
            toggle(Keys.CENTER_TABS)
            assertEquals(enabled, defaults.all[scoped(Keys.CENTER_TABS)])
            assertFalse(defaults.contains(Keys.CENTER_TABS))
            assertFalse(defaults.contains(AccountScope.key(null, Keys.CENTER_TABS)))
        }
    }

    private fun checkStrip(count: Int, centered: Boolean) {
        ActivityScenario.launch(MainActivity::class.java).use {
            e2e.waitUntil {
                main {
                    val strip = resumed()?.findViewById<TabLayout>(R.id.tab_layout_main_activity)
                    strip != null && strip.isShown && strip.tabCount == count && strip.width > 0 &&
                        !strip.isLayoutRequested && strip.tabMode ==
                        (if (centered) TabLayout.MODE_AUTO else TabLayout.MODE_SCROLLABLE)
                }
            }
            it.onActivity { activity ->
                val strip = activity.findViewById<TabLayout>(R.id.tab_layout_main_activity)
                val group = strip.getChildAt(0) as ViewGroup
                assertEquals("Home", strip.getTabAt(0)?.text.toString())
                if (!centered) {
                    assertEquals(TabLayout.GRAVITY_FILL, strip.tabGravity)
                    // Observe the live binding before Material's next measurement can change
                    // CENTER to FILL on an overflowing strip. apply() notifies on this UI thread.
                    defaults.edit().putBoolean(scoped(Keys.CENTER_TABS), true).apply()
                    assertEquals(TabLayout.MODE_AUTO, strip.tabMode)
                    assertEquals(TabLayout.GRAVITY_CENTER, strip.tabGravity)
                    defaults.edit().putBoolean(scoped(Keys.CENTER_TABS), false).apply()
                    assertEquals(TabLayout.MODE_SCROLLABLE, strip.tabMode)
                    assertEquals(TabLayout.GRAVITY_FILL, strip.tabGravity)
                } else if (count == 2) {
                    assertEquals(TabLayout.GRAVITY_CENTER, strip.tabGravity)
                    val midpoint = (group.getChildAt(0).left + group.getChildAt(1).right) / 2
                    assertTrue(abs(midpoint - strip.width / 2) <= 2)
                } else {
                    // Material may replace CENTER with FILL when AUTO measures overflowing tabs.
                    assertTrue(strip.tabGravity in listOf(TabLayout.GRAVITY_CENTER, TabLayout.GRAVITY_FILL))
                    assertTrue(strip.canScrollHorizontally(1) || strip.canScrollHorizontally(-1))
                }
            }
        }
    }

    private fun centerRoundTrip(count: Int) {
        val tabs = List(count) { index ->
            if (index < 2) MainPageTabInput(index).apply { customTitle = if (index == 0) "Home" else "Top" }
            else MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, "Community$index")
        }
        MainPageTabsUtils.save(tabsFile, USER, tabs)
        changeCentering(true)
        checkStrip(count, centered = true)
        changeCentering(false)
        checkStrip(count, centered = false)
    }

    @Test fun shortTabGroupCentersAndReturnsToScrollableMode() = centerRoundTrip(2)

    @Test fun overflowingTabsStillScrollWithCenteringEnabledAndDisabled() = centerRoundTrip(10)

    @Test fun centerTabsDoesNotLeakBetweenAccounts() {
        changeCentering(true)
        e2e.seedSignedInAccount("SecondUser")
        settings {
            open<InterfacePreferenceFragment>()
            pref(Keys.CENTER_TABS)
            assertFalse(main {
                (current() as InterfacePreferenceFragment)
                    .findPreference<androidx.preference.TwoStatePreference>(Keys.CENTER_TABS)!!.isChecked
            })
            toggle(Keys.CENTER_TABS, defaults, AccountScope.key("SecondUser", Keys.CENTER_TABS))
            toggle(Keys.CENTER_TABS, defaults, AccountScope.key("SecondUser", Keys.CENTER_TABS))
            assertEquals(true, defaults.all[scoped(Keys.CENTER_TABS)])
        }
    }

    @Test fun mainPageMasterAndGroupSwitchesPersist() = settings {
        open<InterfacePreferenceFragment>()
        open<CustomizeMainPageTabsFragment>()
        val group = R.string.settings_more_tabs_show_favorite_multireddits_title
        node(R.string.settings_enable_tabs).assertIsOn().performClick()
        node(group).assertIsNotEnabled()
        assertEquals(false, tabsFile.all[scoped(Keys.MAIN_PAGE_SHOW_TAB_NAMES)])
        node(R.string.settings_enable_tabs).assertIsOff().performClick()
        node(group).assertIsEnabled().performClick()
        node(group).assertIsOn()
        assertEquals(true, tabsFile.all[scoped(Keys.MAIN_PAGE_SHOW_FAVORITE_MULTIREDDITS)])
        assertEquals(true, tabsFile.all[scoped(Keys.MAIN_PAGE_SHOW_TAB_NAMES)])
        // Closing ActivityScenario avoids the intentional process restart on Back.
    }

    @Test fun editTabsEntryOpensOrderedListAndReturnsToTabSettings() = settings {
        open<InterfacePreferenceFragment>()
        open<CustomizeMainPageTabsFragment>()
        node(R.string.settings_enable_tabs)
        onView(withId(R.id.tabs_title_text_view_customize_main_page_tabs_fragment)).perform(click())
        e2e.waitUntil { main { resumed() is CustomizeTabsOrderActivity } }
        try {
            node(R.string.home)
            node(R.string.popular)
            node(R.string.all)
        } finally {
            pressBack()
        }
        awaitScreen<CustomizeMainPageTabsFragment>()
        node(R.string.settings_enable_tabs).assertIsOn()
    }

    private fun order(vararg expected: Int) {
        e2e.waitUntil {
            tabsFile.contains(scoped(Keys.MAIN_PAGE_TABS_ORDER)) &&
                MainPageTabsUtils.load(tabsFile, USER).map { it.postType } == expected.toList()
        }
    }

    @Test fun tabEditorMovesDeletesAndAddsBackAFeed() {
        ActivityScenario.launch(CustomizeTabsOrderActivity::class.java).use {
            node(R.string.home)
            node(R.string.popular)
            node(R.string.all)
            compose.onNode(hasContentDescription(label(R.string.action_more_options)) and
                hasAnyAncestor(hasText(label(R.string.all)))).performClick()
            node(R.string.move_to_top).performClick()
            order(2, 0, 1)
            compose.onNode(hasContentDescription(label(R.string.delete)) and
                hasAnyAncestor(hasText(label(R.string.popular)))).performClick()
            order(2, 0)
            compose.onNodeWithText(label(R.string.popular)).assertDoesNotExist()
            compose.onNodeWithContentDescription(label(R.string.settings_add_tab)).performClick()
            node(R.string.popular).performClick()
            order(2, 0, 1)
            node(R.string.popular).performClick()
            compose.onNode(hasSetTextAction()).performTextReplacement("Community picks")
            node(R.string.ok).performClick()
            node("Community picks")
            e2e.waitUntil { MainPageTabsUtils.load(tabsFile, USER).last().customTitle == "Community picks" }
        }
        ActivityScenario.launch(CustomizeTabsOrderActivity::class.java).use {
            val first = node(R.string.all).fetchSemanticsNode().boundsInRoot.top
            assertTrue(first < node(R.string.home).fetchSemanticsNode().boundsInRoot.top)
            node("Community picks")
        }
    }

    @Test fun bottomBarCountAndFirstActionAreAccountScoped() = settings {
        open<InterfacePreferenceFragment>()
        open<CustomizeBottomAppBarFragment>()
        val bar = file(Keys.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE)
        val arrays = e2e.app.resources
        compose.onAllNodesWithText(label(R.string.settings_bottom_app_bar_option_count)).onFirst().performClick()
        node(arrays.getStringArray(R.array.settings_bottom_app_bar_option_count_options)[0]).performClick()
        assertEquals(2, bar.all[scoped(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_COUNT)])
        compose.onAllNodesWithText(label(R.string.settings_bottom_app_bar_option_1)).onFirst().performClick()
        val refresh = arrays.getStringArray(R.array.settings_main_activity_bottom_app_bar_options)[5]
        compose.onNode(hasScrollToIndexAction() and hasAnyAncestor(isDialog()))
            .performScrollToNode(hasText(refresh))
        compose.onNode(hasText(refresh) and hasAnyAncestor(isDialog())).performClick()
        assertEquals(5, bar.all[scoped(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_1)])
        assertFalse(bar.contains(scoped(Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_1)))
        back<InterfacePreferenceFragment>()
        open<CustomizeBottomAppBarFragment>()
        compose.onNode(hasText(refresh) and hasText(label(R.string.settings_bottom_app_bar_option_1)))
            .assertIsDisplayed()
        // At the bottom of the list the final FAB row belongs to the other activities.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(13)
        compose.onAllNodesWithText(label(R.string.settings_bottom_app_bar_fab)).onLast().performClick()
        val search = arrays.getStringArray(R.array.settings_bottom_app_bar_fab_options)[4]
        compose.onNode(hasText(search) and hasAnyAncestor(isDialog())).performClick()
        assertEquals(4, bar.all[scoped(Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB)])
        assertFalse(bar.contains(scoped(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB)))
    }

    @Test fun feedDetailsCommentsAndTimeUseTheirOwnKeys() = settings {
        open<InterfacePreferenceFragment>()
        open<PostPreferenceFragment>()
        toggle("hide_post_flair")
        back<InterfacePreferenceFragment>()
        open<PostDetailsPreferenceFragment>()
        toggle("hide_post_flair", file(Keys.POST_DETAILS_SHARED_PREFERENCES_FILE))
        back<InterfacePreferenceFragment>()
        open<CommentPreferenceFragment>()
        toggle("show_comment_divider")
        back<InterfacePreferenceFragment>()
        open<TimeFormatPreferenceFragment>()
        toggle("show_elapsed_time")
    }

    @Test fun videoGesturesAndSortPersistForCurrentAccount() = settings {
        open<VideoPreferenceFragment>()
        toggle("mute_video")
        back<MainPreferenceFragment>()
        open<GesturesAndButtonsPreferenceFragment>()
        toggle("pull_to_refresh")
        back<MainPreferenceFragment>()
        open<SortTypePreferenceFragment>()
        toggle("save_post_sort")
    }

    @Test fun swipeActionsAndSwipingBetweenPostsDisableEachOther() = settings {
        open<GesturesAndButtonsPreferenceFragment>()
        toggle("swipe_between_posts")
        open<SwipeActionPreferenceFragment>()
        open<PostSwipeActionPreferenceFragment>()
        toggle("enable_swipe_action")
        assertEquals(false, defaults.all[scoped("swipe_between_posts")])
        back<SwipeActionPreferenceFragment>()
        open<CommentSwipeActionPreferenceFragment>()
        toggle("enable_comment_swipe_action")
        back<SwipeActionPreferenceFragment>()
        back<GesturesAndButtonsPreferenceFragment>()
        toggle("swipe_between_posts")
        assertEquals(true, defaults.all[scoped("swipe_between_posts")])
        assertEquals(false, defaults.all[scoped("enable_swipe_action")])
        assertEquals(false, defaults.all[scoped("enable_comment_swipe_action")])
    }

    @Test fun readHistoryControlsAndRecentlyVisitedAreStoredSeparately() = settings {
        open<PostHistoryFragment>()
        node(R.string.settings_save_read_posts_title).assertIsOff().performClick()
        val hide = R.string.settings_hide_read_posts_automatically_title
        scrollTo(label(hide))
        node(hide).performClick()
        val search = R.string.settings_hide_read_posts_automatically_in_search_title
        scrollTo(label(search))
        node(search).performClick()
        val history = file(Keys.POST_HISTORY_SHARED_PREFERENCES_FILE)
        assertEquals(true, history.all[scoped(Keys.MARK_POSTS_AS_READ_BASE)])
        assertEquals(true, history.all[scoped(Keys.HIDE_READ_POSTS_AUTOMATICALLY_IN_SEARCH_BASE)])
        back<MainPreferenceFragment>()
        open<RecentlyVisitedPreferenceFragment>()
        node(R.string.settings_save_recently_visited_title).assertIsOff().performClick()
        val recent = file(Keys.RECENTLY_VISITED_SHARED_PREFERENCES_FILE)
        assertEquals(true, recent.all[scoped(Keys.RECENTLY_VISITED_ENABLED_BASE)])
        assertFalse(history.contains(scoped(Keys.RECENTLY_VISITED_ENABLED_BASE)))
    }

    @Test fun contentWarningGatesIndependentNsfwAndSpoilerSwitches() = settings {
        open<NsfwAndSpoilerFragment>()
        node(R.string.agree).performClick()
        node(R.string.settings_over_18_title).assertIsOff().performClick()
        node(R.string.settings_blur_over_18_title).assertIsOn()
        node(R.string.settings_blur_spoiler_title).performClick()
        val nsfw = file(Keys.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE)
        assertEquals(true, nsfw.all[scoped(Keys.NSFW_BASE)])
        assertEquals(true, nsfw.all[scoped(Keys.BLUR_SPOILER_BASE)])
        node(R.string.settings_over_18_title).performClick()
        compose.onNodeWithText(label(R.string.settings_blur_over_18_title)).assertDoesNotExist()
        node(R.string.settings_blur_spoiler_title).assertIsOn()
    }

    private fun select(key: String, entries: Int, index: Int) {
        pref(key).perform(click())
        onView(withText(e2e.app.resources.getStringArray(entries)[index])).inRoot(viewDialog()).perform(click())
    }

    @Test fun alwaysSaveDataMakesPreviewRestrictionsMutuallyExclusive() = settings {
        open<DataSavingModePreferenceFragment>()
        select("data_saving_mode", R.array.settings_data_saving_mode, 2)
        assertEquals("2", defaults.all["data_saving_mode"])
        toggle("disable_image_preview", defaults, "disable_image_preview")
        val videos = "only_disable_preview_in_video_and_gif_posts"
        toggle(videos, defaults, videos)
        assertEquals(false, defaults.all["disable_image_preview"])
        assertEquals(true, defaults.all[videos])
    }

    @Test fun fontSizeSurvivesRecreationAndPreviewStillOpens() = settings {
        open<InterfacePreferenceFragment>()
        open<FontPreferenceFragment>()
        val original = main { resumed() }
        select("title_font_size", R.array.settings_title_font_size, 3)
        e2e.waitUntil { main { resumed() != null && resumed() !== original } }
        awaitScreen<FontPreferenceFragment>()
        assertEquals("Large", defaults.all[scoped("title_font_size")])
        assertEquals("Large", main {
            (current() as FontPreferenceFragment).findPreference<ListPreference>("title_font_size")!!.value
        })
        open<FontPreviewFragment>()
        node("Noto Sans")
    }

    @Test fun notificationIntervalIsAvailableOnlyWhileEnabled() {
        e2e.grantNotificationPermission()
        settings {
            open<NotificationPreferenceFragment>()
            toggle("enable_notification", defaults, "enable_notification")
            try {
                select("notificaiton_interval", R.array.settings_notification_interval, 0)
                assertEquals("15", defaults.all["notificaiton_interval"])
            } finally {
                toggle("enable_notification", defaults, "enable_notification")
            }
            assertFalse(main {
                (current() as NotificationPreferenceFragment)
                    .findPreference<ListPreference>("notificaiton_interval")!!.isVisible
            })
        }
    }

    @Test fun apiOverridesUseLegacyFileAndEnableClientEditor() = settings {
        open<APIKeysPreferenceFragment>()
        val key = label(R.string.enable_api_key_overrides_pref_key)
        toggle(key, file(Keys.DEFAULT_PREFERENCES_FILE), key)
        assertTrue(main {
            (current() as APIKeysPreferenceFragment)
                .findPreference<androidx.preference.Preference>(label(R.string.client_id_pref_key))!!.isEnabled
        })
        compose.onNodeWithText(label(R.string.app_will_restart), substring = true).assertIsDisplayed()
    }

    @Test fun proxyTypeAndMasterSwitchPersistInGlobalProxyFile() = settings {
        open<ProxyPreferenceFragment>()
        val proxy = file(Keys.PROXY_SHARED_PREFERENCES_FILE)
        select("proxy_type", R.array.settings_proxy_type, 1)
        assertEquals("SOCKS", proxy.all["proxy_type"])
        toggle("proxy_enabled", proxy, "proxy_enabled")
        toggle("proxy_enabled", proxy, "proxy_enabled")
        assertEquals(false, proxy.all["proxy_enabled"])
    }

    @Test fun accountCleanupOnlyRemovesOwnSortOverrides() {
        val sorts = file(Keys.SORT_TYPE_SHARED_PREFERENCES_FILE)
        val mine = scoped("sort_type_best_post")
        val other = AccountScope.key("AnotherUser", "sort_type_best_post")
        sorts.edit().putString(mine, "NEW").putString(other, "HOT").commit()
        settings {
            open<AccountSettingsManagementPreferenceFragment>()
            val old = main { resumed() }
            pref("delete_account_sort_types").perform(click())
            onView(withId(android.R.id.button1)).inRoot(viewDialog()).perform(click())
            e2e.waitUntil { !sorts.contains(mine) && main { resumed() != null && resumed() !== old } }
            awaitScreen<AccountSettingsManagementPreferenceFragment>()
            assertEquals("HOT", sorts.getString(other, null))
        }
    }

    @Test fun globalCleanupRemovesOnlyLegacyPreferencesAfterConfirmation() {
        val old = Keys.MAIN_PAGE_TAB_1_TITLE_LEGACY
        defaults.edit().putString(old, "Legacy").putBoolean(scoped(Keys.CENTER_TABS), true).commit()
        settings {
            open<GlobalSettingsManagementPreferenceFragment>()
            pref("delete_all_legacy_settings").perform(click())
            onView(withId(android.R.id.button2)).inRoot(viewDialog()).perform(click())
            assertTrue(defaults.contains(old))
            pref("delete_all_legacy_settings").perform(click())
            onView(withId(android.R.id.button1)).inRoot(viewDialog()).perform(click())
            assertFalse(defaults.contains(old))
            assertTrue(defaults.getBoolean(scoped(Keys.CENTER_TABS), false))
        }
    }
}
