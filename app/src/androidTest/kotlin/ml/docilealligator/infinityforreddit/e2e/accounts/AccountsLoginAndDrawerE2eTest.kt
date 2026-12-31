package ml.docilealligator.infinityforreddit.e2e.accounts

import android.content.Intent
import android.view.View
import android.webkit.WebView
import android.widget.TextView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed as isComposeDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.RootMatchers.withDecorView
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.viewpager.widget.ViewPager
import io.github.kakaocup.kakao.intent.KIntent
import io.github.kakaocup.kakao.recycler.KRecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.e2e.*
import ml.docilealligator.infinityforreddit.network.WebViewRedditWebTokenSource
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.hamcrest.Matchers.allOf
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class AccountsLoginAndDrawerE2eTest {
    private val e2e = E2eTestRule()
    private val compose = createEmptyComposeRule()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)
    private val current get() = e2e.app.mCurrentAccountSharedPreferences
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val header = R.id.name_text_view_nav_header_main
    private val menu = R.id.text_view_item_nav_drawer_menu_item

    private fun openDrawer(name: String) {
        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        e2e.waitUntil {
            var opened = false
            onView(withId(R.id.drawer_layout)).check { view, error ->
                if (error != null) throw error
                opened = (view as DrawerLayout).isOpen
            }
            opened
        }
        onView(withId(header)).check(matches(allOf(isDisplayed(), withText(name))))
    }

    // Collect actual bound rows, including the ones normally recycled offscreen.
    // This makes negative checks meaningful even on a small phone.
    private fun drawerItems(): Set<String> {
        val labels = mutableSetOf<String>()
        onView(withId(R.id.nav_drawer_recycler_view_main_activity)).perform(object : ViewAction {
            override fun getDescription() = "Read the entire drawer menu"
            override fun getConstraints() = isAssignableFrom(RecyclerView::class.java)
            override fun perform(ui: UiController, view: View) {
                val list = view as RecyclerView
                for (index in 0 until requireNotNull(list.adapter).itemCount) {
                    list.scrollToPosition(index)
                    ui.loopMainThreadUntilIdle()
                    val row = requireNotNull(list.findViewHolderForAdapterPosition(index)).itemView
                    row.findViewById<TextView>(menu)?.let { labels.add(it.text.toString()) }
                }
            }
        })
        return labels
    }

    private fun verifyDrawer(signedIn: Boolean) {
        val labels = drawerItems()
        val app = e2e.app
        for (id in listOf(R.string.subscriptions, R.string.multi_reddits, R.string.history,
            R.string.upvoted, R.string.downvoted, R.string.hidden, R.string.account_saved_thing_activity_label,
            R.string.reminders, R.string.settings)) {
            assertTrue("Missing ${app.getString(id)} in $labels", app.getString(id) in labels)
        }
        assertEquals(signedIn, app.getString(R.string.profile) in labels)
        assertEquals(signedIn, labels.any { it.startsWith(app.getString(R.string.inbox)) })
        // Current drawer omits the moderation section even for moderators.
        assertFalse(app.getString(R.string.mod_mail) in labels)
        assertFalse(app.getString(R.string.settings_post_filter_title) in labels)
        assertFalse("Drafts" in labels)
        onView(allOf(withId(R.id.thing_name_text_view_item_nav_drawer_subscribed_thing),
            withText(RedditFixtures.SUBREDDIT))).check(matches(isDisplayed()))
    }

    @Test fun anonymousDrawerShowsLocalListsAndLoginPrompt() {
        ActivityScenario.launch(MainActivity::class.java).use {
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            openDrawer(e2e.app.getString(R.string.anonymous_account))
            onView(withId(R.id.karma_text_view_nav_header_main)).check(matches(withText(R.string.press_here_to_login)))
            verifyDrawer(signedIn = false)
        }
    }

    @Test fun signedInModeratorDrawerShowsProfileInboxAndSyncedCommunity() {
        e2e.seedSignedInAccount(withSampleData = true)
        ActivityScenario.launch(MainActivity::class.java).use {
            e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
            e2e.waitUntil { current.contains(Keys.SUBSCRIBED_THINGS_SYNC_TIME) }
            openDrawer(FIRST)
            verifyDrawer(signedIn = true)
        }
    }

    private fun openSaved(signedIn: Boolean): Intent {
        if (signedIn) e2e.seedSignedInAccount()
        val history = KIntent { hasComponent(HistoryActivity::class.java.name) }
        val saved = KIntent { hasComponent(AccountSavedThingActivity::class.java.name) }
        lateinit var destination: Intent
        withStubbedIntents(history, saved) { recorded ->
            ActivityScenario.launch(MainActivity::class.java).use {
                e2e.assertTextDisplayed(if (signedIn) RedditFixtures.HOME_TITLE else RedditFixtures.ANONYMOUS_TITLE)
                openDrawer(if (signedIn) FIRST else e2e.app.getString(R.string.anonymous_account))
                val item = allOf(withId(menu), withText(R.string.account_saved_thing_activity_label))
                KRecyclerView({ withId(R.id.nav_drawer_recycler_view_main_activity) }, {}).scrollTo(hasDescendant(item))
                onView(item).perform(click())
                destination = recorded.single {
                    it.component?.className == HistoryActivity::class.java.name ||
                        it.component?.className == AccountSavedThingActivity::class.java.name
                }
            }
        }
        return destination
    }

    @Test fun anonymousSavedOpensLocalHistory() {
        val destination = openSaved(signedIn = false)
        assertEquals(HistoryActivity::class.java.name, destination.component?.className)
        assertEquals(ReadPostType.ANONYMOUS_SAVED_POSTS, destination.getIntExtra(HistoryActivity.EXTRA_READ_POST_TYPE, -1))
    }

    @Test fun signedInSavedOpensAccountContent() {
        val destination = openSaved(signedIn = true)
        assertEquals(AccountSavedThingActivity::class.java.name, destination.component?.className)
    }

    @Test fun settingsPostFilterRowRoutesToFilterManagement() {
        e2e.seedSignedInAccount(withSampleData = true)
        val target = PostFilterPreferenceActivity::class.java.name
        withStubbedIntents(KIntent { hasComponent(target) }) { recorded ->
            ActivityScenario.launch(SettingsActivity::class.java).use {
                clickPreference(R.string.settings_post_filter_title)
                assertEquals(1, recorded.count { it.component?.className == target })
            }
        }
    }

    private fun seedAccounts() {
        e2e.seedSignedInAccount(SECOND, accessToken = "second_token")
        e2e.seedSignedInAccount(FIRST)
        assertNotNull(e2e.db.accountDao().getAccountData(Account.ANONYMOUS_ACCOUNT))
    }

    private fun assertCurrent(name: String?) {
        assertEquals(name, current.getString(Keys.ACCOUNT_NAME, null))
        val accounts = e2e.db.accountDao().allAccounts
        assertEquals(setOf(FIRST, SECOND), accounts.map { it.accountName }.toSet())
        assertEquals(listOfNotNull(name), accounts.filter { it.isCurrentUser }.map { it.accountName })
        assertEquals(name != null, current.contains(Keys.ACCESS_TOKEN))
    }

    @Test fun drawerSwitchesToSecondAccountThenAnonymousWithoutLoggingOut() {
        seedAccounts()
        val monitor = ActivityLifecycleMonitorRegistry.getInstance()
        // Switching starts a new MainActivity and finishes the scenario's original instance.
        fun awaitMain(name: String?) {
            e2e.waitUntil {
                var ready = false
                instrumentation.runOnMainSync {
                    ready = monitor.getActivitiesInStage(Stage.RESUMED).filterIsInstance<MainActivity>()
                        .any { !it.isFinishing && it.accountName == (name ?: Account.ANONYMOUS_ACCOUNT) }
                }
                ready
            }
            assertCurrent(name)
            openDrawer(name ?: e2e.app.getString(R.string.anonymous_account))
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            try {
                e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
                openDrawer(FIRST)
                onView(withId(header)).perform(click())
                e2e.assertTextDisplayed(SECOND)
                e2e.dispatcher.profile = RedditFixtures.user(SECOND)
                onView(allOf(withId(R.id.username_text_view_item_account), withText(SECOND))).perform(click())
                awaitMain(SECOND)
                assertEquals("second_token", current.getString(Keys.ACCESS_TOKEN, null))
                onView(withId(header)).perform(click())
                e2e.assertTextDisplayed(FIRST)
                onView(allOf(withId(menu), withText(R.string.anonymous_account))).perform(click())
                awaitMain(null)
                onView(withId(R.id.karma_text_view_nav_header_main)).check(matches(withText(R.string.press_here_to_login)))
            } finally {
                instrumentation.runOnMainSync {
                    monitor.getActivitiesInStage(Stage.RESUMED).filterIsInstance<MainActivity>().forEach { it.finish() }
                }
                instrumentation.waitForIdleSync()
            }
        }
    }

    @Test fun accountChooserOffersOnlyOtherAccountsAndKeepsActiveIdentity() {
        seedAccounts()
        ActivityScenario.launch(SettingsActivity::class.java).use {
            clickPreference(R.string.settings_account_settings_management_title)
            e2e.assertTextDisplayed(e2e.app.getString(R.string.settings_copy_settings_from_account_summary))
            clickPreference(R.string.settings_copy_settings_from_account_title)
            compose.assertTextDisplayed(SECOND)
            compose.onNodeWithText(FIRST).assertDoesNotExist()
            compose.onNodeWithText(Account.ANONYMOUS_ACCOUNT).assertDoesNotExist()
            compose.onNodeWithText(SECOND).performClick()
            // The confirmation opens before the chooser finishes dismissing. Only the
            // confirmation has a message panel. The activity underneath won't regain focus yet.
            val confirmation = allOf(isDialog(), withDecorView(hasDescendant(withId(android.R.id.message))))
            val message = e2e.app.getString(R.string.copy_account_settings_confirmation, SECOND, FIRST)
            onView(withId(android.R.id.message)).inRoot(confirmation)
                .check(matches(allOf(withText(message), isDisplayed())))
            onView(withText(R.string.no)).inRoot(confirmation).perform(click())
            assertCurrent(FIRST)
        }
    }

    @Test fun syncedSubscriptionsUsersAndMultiredditsAppearOnTheirTabs() {
        e2e.seedSignedInAccount(withSampleData = true)
        val followed = RedditFixtures.thing("t5", RedditFixtures.user("Ada").getJSONObject("subreddit"))
        e2e.dispatcher.on("GET", "/subreddits/mine/subscriber", "oauth.reddit.com") {
            json(RedditFixtures.listing(RedditFixtures.subreddit(), RedditFixtures.subreddit("Android"), followed))
        }
        e2e.dispatcher.on("GET", "/api/multi/mine", "oauth.reddit.com") {
            json(JSONArray().put(RedditFixtures.multi(FIRST)).put(RedditFixtures.multi(FIRST, "science")))
        }
        ActivityScenario.launch(SubscribedThingListingActivity::class.java).use { scenario ->
            fun tab(title: Int, position: Int, item: String) {
                onView(allOf(withText(title), isDescendantOfA(withId(R.id.tab_layout_subscribed_thing_listing_activity))))
                    .perform(click())
                compose.waitUntil(10_000) { compose.onNodeWithText(item).isComposeDisplayed() }
                scenario.onActivity {
                    val pager = it.findViewById<ViewPager>(R.id.view_pager_subscribed_thing_listing_activity)
                    assertEquals(position, pager.currentItem)
                }
            }
            e2e.waitUntil { current.contains(Keys.SUBSCRIBED_THINGS_SYNC_TIME) }
            tab(R.string.subreddits, 0, "Android")
            compose.assertTextDisplayed("Kotlin")
            tab(R.string.users, 1, "Ada")
            tab(R.string.multi_reddits, 2, "science")
            compose.assertTextDisplayed("tech")
            e2e.server.assertRequestMade("GET", "/subreddits/mine/subscriber")
            e2e.server.assertRequestMade("GET", "/api/multi/mine")
        }
    }

    private fun offlineLoginPage(path: String) {
        e2e.waitUntil {
            e2e.server.recordedRequests().any {
                it.headers["X-E2E-WebView"] == "true" && it.originalHost == "www.reddit.com" &&
                    it.url.encodedPath.trimEnd('/') == path
            }
        }
        e2e.waitUntil {
            var loaded = false
            onView(isAssignableFrom(WebView::class.java)).check { view, error ->
                if (error != null) throw error
                loaded = (view as WebView).title == "Kontinuum" && view.progress == 100
            }
            loaded
        }
    }

    @Test fun loginLoadsLocalOAuthAuthorizationPage() {
        withStubbedIntents(browserIntent) {
            ActivityScenario.launch(LoginActivity::class.java).use {
                offlineLoginPage("/api/v1/authorize.compact")
                onView(withId(R.id.toolbar_login_activity)).check(matches(isDisplayed()))
                onView(withId(R.id.webview_login_activity)).check(matches(isDisplayed()))
                onView(withId(R.id.fab_login_activity)).check(matches(isDisplayed()))
            }
        }
    }

    @Test fun redditWebSignInUsesAnIsolatedProfileWhenSupported() {
        e2e.seedSignedInAccount()
        var supported = false
        instrumentation.runOnMainSync { supported = WebViewRedditWebTokenSource.isSupported() }
        withStubbedIntents(browserIntent) {
            val intent = RedditWebSignInActivity.intent(e2e.app, FIRST)
            ActivityScenario.launch<RedditWebSignInActivity>(intent).use { scenario ->
                if (supported) {
                    offlineLoginPage("/login")
                    e2e.assertTextDisplayed(e2e.app.getString(R.string.reddit_web_sign_in_explanation, FIRST))
                    onView(withId(R.id.toolbar_reddit_web_sign_in_activity)).check(matches(isDisplayed()))
                } else {
                    e2e.waitUntil { scenario.state == Lifecycle.State.DESTROYED }
                }
                assertEquals(FIRST, current.getString(Keys.ACCOUNT_NAME, null))
            }
        }
    }

    @Test fun appAuthShowsAgreementBeforeLaunchingABrowser() {
        withStubbedIntents(browserIntent) { recorded ->
            ActivityScenario.launch(AppAuthLoginActivity::class.java).use { scenario ->
                compose.assertTextDisplayed(e2e.app.getString(R.string.user_agreement_dialog_title))
                compose.onNodeWithText(e2e.app.getString(R.string.agree)).assertIsDisplayed()
                compose.onNodeWithText(e2e.app.getString(R.string.do_not_agree)).performClick()
                e2e.waitUntil { scenario.state == Lifecycle.State.DESTROYED }
                assertFalse(recorded.any { it.action == Intent.ACTION_VIEW })
            }
        }
    }

    @Test fun customTabLoginHandsAuthorizationToBrowserAndSupportsRetry() {
        withStubbedIntents(browserIntent) { recorded ->
            ActivityScenario.launch(LoginChromeCustomTabActivity::class.java).use {
                onView(withId(R.id.toolbar_login_chrome_custom_tab_activity)).check(matches(isDisplayed()))
                val retry = onView(withId(R.id.open_webpage_button_login_chrome_custom_tab_activity))
                retry.check(matches(isDisplayed())).perform(click())
                val attempts = recorded.filter { it.action == Intent.ACTION_VIEW }
                assertEquals(2, attempts.size)
                attempts.forEach { launch ->
                    val url = requireNotNull(launch.data)
                    assertEquals(APIUtils.OAUTH_URL, url.buildUpon().clearQuery().build().toString())
                    assertEquals(e2e.app.getString(R.string.default_redirect_uri), url.getQueryParameter("redirect_uri"))
                    assertFalse(url.getQueryParameter("state").isNullOrEmpty())
                }
            }
        }
    }

    private companion object {
        const val FIRST = "TestUser"
        const val SECOND = "SecondUser"
    }
}
