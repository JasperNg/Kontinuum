package ml.docilealligator.infinityforreddit.e2e.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.widget.TextView
import androidx.compose.ui.test.*
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.viewpager.widget.ViewPager
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.tabs.TabLayout
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CustomThemeListingActivity
import ml.docilealligator.infinityforreddit.activities.CustomThemePreviewActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeSettingsItem
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.e2e.originalHost
import ml.docilealligator.infinityforreddit.fragments.CustomThemeListingFragment
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.hamcrest.Matchers.allOf
import org.junit.Assert.*
import org.junit.Test

class CustomAndOnlineThemesE2eTest : SettingsE2eTest() {
    private val themes get() = e2e.db.customThemeDao()
    private val clipboard get() = e2e.app.getSystemService(ClipboardManager::class.java)
    private val listingTabs = R.id.tab_layout_customize_theme_listing_activity
    private val previewTabs = R.id.tab_layout_theme_preview_activity

    private fun library(test: () -> Unit) {
        ActivityScenario.launch(CustomThemeListingActivity::class.java).use {
            node(R.string.predefined_themes)
            try {
                test()
            } finally {
                // ActivityScenario owns the listing, but a failed assertion can leave a child above it.
                main { (resumed() as? CustomThemePreviewActivity)?.finish() }
                main { (resumed() as? CustomizeThemeActivity)?.finish() }
            }
        }
    }

    private fun openSaved(name: String) {
        // The new Local page subscribes to Room during composition.
        compose.waitUntil(timeoutMillis = 10_000) {
            main {
                val host = resumed() as? CustomThemeListingActivity ?: return@main false
                val local = host.supportFragmentManager.fragments.filterIsInstance<CustomThemeListingFragment>()
                    .firstOrNull { it.isResumed } ?: return@main false
                local.customThemeViewModel.allCustomThemes?.value?.any { it.name == name } == true
            }
        }
        // ViewPager2 may have composed the Online list off screen as well.
        val lists = compose.onAllNodes(hasScrollToIndexAction())
        val index = lists.fetchSemanticsNodes().indices.first { lists[it].isDisplayed() }
        lists[index].performScrollToNode(hasText(name))
        node(name).performClick()
    }

    private fun editor() {
        e2e.waitUntil { main { resumed() is CustomizeThemeActivity } }
        node(R.string.theme_name_description)
    }

    private fun color(value: String) {
        scrollTo(label(R.string.theme_item_color_primary))
        node(R.string.theme_item_color_primary).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("12")
        node(R.string.ok).assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement(value)
        node(R.string.ok).assertIsEnabled().performClick()
    }

    private fun save(name: String, expected: Int) {
        compose.onNodeWithContentDescription(label(R.string.action_save)).assertIsEnabled().performClick()
        // Room commits first. The editor finishes from LaunchedEffect(Saved), so keep
        // advancing Compose frames while the listing is recreated and returns to the front.
        compose.waitUntil(timeoutMillis = 10_000) {
            main { resumed() is CustomThemeListingActivity }
        }
        val saved = requireNotNull(themes.getCustomTheme(name)) { "Missing saved theme $name" }
        assertEquals("Saved primary color for $name", expected, saved.colorPrimary)
    }

    @Test fun createFromLightPresetChangeSwitchAndColorThenEditSavedTheme() = library {
        onView(withText(R.string.local)).check(matches(isDisplayed()))
        node(R.string.theme_name_indigo)
        node(R.string.theme_name_indigo_dark)
        node(R.string.theme_name_solarized_amoled)
        onView(withId(R.id.fab_custom_theme_listing_activity)).perform(click())
        node(R.string.create_light_theme).performClick()
        editor()
        val name = "Twilight test"
        node(R.string.theme_name_description).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement(name)
        node(R.string.ok).performClick()
        node(R.string.theme_item_is_light_theme).assertIsOn().performClick()
        node(R.string.theme_item_is_light_theme).assertIsOff()
        color("#236594")
        compose.onNodeWithContentDescription(label(R.string.action_preview)).performClick()
        e2e.waitUntil { main { resumed() is CustomThemePreviewActivity } }
        assertEquals(0xff236594.toInt(), main { (resumed() as CustomThemePreviewActivity).customTheme.colorPrimary })
        assertNull(themes.getCustomTheme(name))
        pressBack()
        editor()
        node(name)
        save(name, 0xff236594.toInt())
        assertFalse(themes.getCustomTheme(name)!!.isLightTheme)
        assertEquals(label(R.string.theme_name_indigo), themes.getLightCustomTheme()!!.name)
        openSaved(name)
        node(R.string.edit_theme).performClick()
        editor()
        node(name)
        node(R.string.theme_item_is_light_theme).assertIsOff()
        color("FF176343")
        save(name, 0xff176343.toInt())
        assertEquals(1, themes.getCustomThemesWithName(name).size)
    }

    private fun clearFixtureClipboard() {
        main { clipboard.setPrimaryClip(ClipData.newPlainText("Kontinuum E2E", "")) }
    }

    private fun copied(name: String): CustomTheme {
        var theme: CustomTheme? = null
        e2e.waitUntil {
            val json = main { clipboard.primaryClip?.getItemAt(0)?.text?.toString() }
            if (!json.isNullOrBlank()) theme = CustomTheme.fromJson(json)
            theme?.name == name
        }
        return requireNotNull(theme)
    }

    @Test fun renameCopyDeleteAndReimportTheExportedJson() {
        val seed = CustomThemeWrapper.getIndigo(e2e.app).apply {
            name = "Cedar"
            isLightTheme = false
            colorPrimary = 0xff246813.toInt()
        }
        themes.insert(seed)
        library {
            clearFixtureClipboard()
            openSaved(seed.name)
            node(R.string.change_theme_name).performClick()
            val renamed = "Cedar forest"
            onView(withId(R.id.name_edit_text_edit_name_dialog)).inRoot(isDialog())
                .perform(replaceText(renamed), closeSoftKeyboard())
            onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click())
            e2e.waitUntil { themes.getCustomTheme(renamed) != null }
            assertNull(themes.getCustomTheme(seed.name))
            node(renamed).performClick()
            node(R.string.share_theme).performClick()
            assertEquals(seed.colorPrimary, copied(renamed).colorPrimary)
            node(renamed).performClick()
            node(R.string.delete_theme).performClick()
            val original = main { resumed() }
            onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click())
            e2e.waitUntil {
                themes.getCustomTheme(renamed) == null &&
                    main { resumed() is CustomThemeListingActivity && resumed() !== original }
            }
            onView(withId(R.id.fab_custom_theme_listing_activity)).perform(click())
            val beforeImport = main { resumed() }
            node(R.string.import_theme).performClick()
            e2e.waitUntil {
                themes.getCustomTheme(renamed)?.colorPrimary == seed.colorPrimary &&
                    main { resumed() is CustomThemeListingActivity && resumed() !== beforeImport }
            }
            assertFalse(themes.getCustomTheme(renamed)!!.isLightTheme)
            clearFixtureClipboard()
        }
    }

    @Test fun onlineOceanDownloadsForShareAndPreviewWithoutSaving() = library {
        clearFixtureClipboard()
        onView(allOf(withText(R.string.online), isDescendantOfA(withId(listingTabs)))).perform(click())
        e2e.waitUntil {
            main {
                val pager = resumed()?.findViewById<ViewPager2>(R.id.view_pager_2_customize_theme_listing_activity)
                pager?.currentItem == 1 && pager.scrollState == ViewPager2.SCROLL_STATE_IDLE
            }
        }
        node("Ocean").performClick()
        node(R.string.share_theme).performClick()
        assertEquals(CustomThemeWrapper.getIndigo(e2e.app).colorPrimary, copied("Ocean").colorPrimary)
        assertTrue(e2e.server.recordedRequests().any {
            it.originalHost == "127.0.0.1" && it.url.encodedPath.trimEnd('/') == "/themes"
        })
        clearFixtureClipboard()
        compose.onNode(hasContentDescription(label(R.string.customize_theme_activity_create_theme_label)) and
            hasAnyAncestor(hasText("Ocean"))).performClick()
        editor()
        node("Ocean")
        assertTrue(e2e.server.recordedRequests().count {
            it.originalHost == "127.0.0.1" && it.url.encodedPath == "/themes/theme" &&
                it.url.queryParameter("name") == "Ocean"
        } >= 2)
        compose.onNodeWithContentDescription(label(R.string.action_preview)).performClick()
        e2e.waitUntil { main { resumed() is CustomThemePreviewActivity } }
        onView(withId(R.id.card_view_theme_preview_posts_fragment)).check(matches(isDisplayed()))
        pressBack()
        editor()
        pressBack()
        node(R.string.discard_dialog_button).performClick()
        e2e.waitUntil { main { resumed() is CustomThemeListingActivity } }
        assertNull(themes.getCustomTheme("Ocean"))
    }

    private fun preview(orientation: Int, centered: Boolean) {
        defaults.edit().putBoolean(scoped(Keys.CENTER_TABS), centered).commit()
        val theme = CustomThemeWrapper.getIndigo(e2e.app).apply { commentColor = 0xff123456.toInt() }
        val rows = CustomThemeSettingsItem.convertCustomThemeToSettingsItem(e2e.app, theme, Build.VERSION.SDK_INT)
        val intent = Intent(e2e.app, CustomThemePreviewActivity::class.java)
            .putParcelableArrayListExtra(CustomThemePreviewActivity.EXTRA_CUSTOM_THEME_SETTINGS_ITEMS, rows)
        ActivityScenario.launch<CustomThemePreviewActivity>(intent).use { scenario ->
            scenario.onActivity {
                it.requestedOrientation = if (orientation == Configuration.ORIENTATION_LANDSCAPE)
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            e2e.waitUntil {
                main {
                    val activity = resumed() as? CustomThemePreviewActivity ?: return@main false
                    val strip = activity.findViewById<TabLayout>(previewTabs)
                    activity.resources.configuration.orientation == orientation &&
                        strip.tabCount == 2 && strip.isLaidOut &&
                        strip.tabMode == (if (centered) TabLayout.MODE_AUTO else TabLayout.MODE_FIXED)
                }
            }
            scenario.onActivity {
                val strip = it.findViewById<TabLayout>(previewTabs)
                if (centered) assertEquals(TabLayout.GRAVITY_CENTER, strip.tabGravity)
                assertEquals(label(R.string.posts), strip.getTabAt(0)?.text.toString())
                assertEquals(label(R.string.comments), strip.getTabAt(1)?.text.toString())
                // Ensure space for content even with the tall header on landscape phones.
                it.findViewById<AppBarLayout>(R.id.appbar_layout_theme_preview_activity).setExpanded(false, false)
            }
            onView(withId(R.id.title_text_view_best_theme_preview_posts_fragment)).check(matches(isDisplayed()))
            onView(withId(R.id.view_pager_theme_preview_activity)).perform(swipeLeft())
            e2e.waitUntil {
                main {
                    val host = resumed() ?: return@main false
                    host.findViewById<ViewPager>(R.id.view_pager_theme_preview_activity).currentItem == 1 &&
                        host.findViewById<TextView>(R.id.author_text_view_theme_preview_comments_fragment)
                            .getGlobalVisibleRect(android.graphics.Rect())
                }
            }
            onView(withId(R.id.author_text_view_theme_preview_comments_fragment)).check(matches(isDisplayed()))
            scenario.onActivity {
                assertEquals(theme.commentColor, it.findViewById<TextView>(
                    R.id.comment_markdown_view_theme_preview_comments_fragment).currentTextColor)
            }
        }
    }

    @Test fun portraitPreviewUsesFixedPostsAndCommentsTabs() =
        preview(Configuration.ORIENTATION_PORTRAIT, centered = false)

    @Test fun landscapePreviewCentersPostsAndCommentsTabs() =
        preview(Configuration.ORIENTATION_LANDSCAPE, centered = true)
}
