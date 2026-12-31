package ml.docilealligator.infinityforreddit.e2e.social

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.tabs.TabLayout
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.e2e.*
import ml.docilealligator.infinityforreddit.events.SubmitSaveProfileEvent
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.user.FetchUserData
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UserProfileAndAccountContentE2eTest {
    @get:Rule val e2e = socialRule()

    @Test fun ownProfilePortrait() = profile(ACCOUNT, Configuration.ORIENTATION_PORTRAIT)
    @Test fun ownProfileLandscape() = profile(ACCOUNT, Configuration.ORIENTATION_LANDSCAPE)
    @Test fun otherProfilePortrait() = profile("Ada", Configuration.ORIENTATION_PORTRAIT)
    @Test fun otherProfileLandscape() = profile("Ada", Configuration.ORIENTATION_LANDSCAPE)

    private fun profile(name: String, orientation: Int) {
        val landscape = orientation == Configuration.ORIENTATION_LANDSCAPE
        if (landscape) {
            // Keep the tabs pinned and avoid restoring a staggered grid across rotation.
            e2e.app.mSharedPreferences.edit()
                .putBoolean(SharedPreferencesUtils.LOCK_TOOLBAR, true)
                .putString(SharedPreferencesUtils.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE, "1")
                .apply()
            e2e.dispatcher.on("GET", "/user/$name/submitted.json") {
                json(RedditFixtures.listing(RedditFixtures.post()))
            }
        }
        e2e.launch<ViewUserDetailActivity> {
            putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)
        }.use { scenario ->
            scenario.onActivity {
                it.requestedOrientation = if (landscape)
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            // Wait through destruction and recreation without accessing the outgoing activity.
            e2e.waitUntil {
                var ready = false
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    ready = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                        .any { it is ViewUserDetailActivity && it.resources.configuration.orientation == orientation }
                }
                ready
            }
            e2e.awaitRequest("GET", "/user/$name/about")
            e2e.awaitView(allOf(withId(R.id.description_text_view_view_user_detail_activity),
                withText("Discuss u_$name"), isDisplayed()))
            onView(withId(R.id.user_name_text_view_view_user_detail_activity)).check(matches(withText("u/$name")))
            val karma = e2e.app.getString(R.string.karma_info_user_detail, 1234, 617, 617)
            onView(withId(R.id.karma_text_view_view_user_detail_activity)).check(matches(withText(karma)))
            onView(withId(R.id.cakeday_text_view_view_user_detail_activity)).check(matches(not(withText(""))))
            onView(withId(R.id.icon_gif_image_view_view_user_detail_activity)).check(matches(isDisplayed()))
            onView(withId(R.id.banner_image_view_view_user_detail_activity)).check(matches(isDisplayed()))
            val chip = R.id.subscribe_user_chip_view_user_detail_activity
            val ribbon = R.id.save_user_image_view_view_user_detail_activity
            e2e.awaitView(allOf(withId(chip), withText(R.string.follow), isDisplayed()))
            if (name == ACCOUNT) {
                onView(withId(ribbon)).check(matches(withEffectiveVisibility(Visibility.GONE)))
            } else {
                e2e.awaitView(allOf(withId(ribbon), withContentDescription(R.string.save_user), isDisplayed()))
                tap(ribbon)
                e2e.awaitView(allOf(withId(ribbon), withContentDescription(R.string.unsave_user)))
                tap(chip)
                e2e.assertForm("/api/subscribe", "action" to "sub", "sr_name" to "u_$name")
                val dao = e2e.db.subscribedUserDao()
                e2e.waitUntil { dao.getSubscribedUser(name, ACCOUNT)?.isFollowed == true }
                e2e.awaitView(allOf(withId(chip), withText(R.string.unfollow)))
                tap(chip)
                e2e.awaitView(allOf(withId(chip), withText(R.string.follow)))
                val unsubscribe = e2e.awaitRequest("POST", "/api/subscribe") {
                    it.formFields().queryParameter("action") == "unsub"
                }
                assertEquals("u_$name", unsubscribe.formFields().queryParameter("sr_name"))
                e2e.waitUntil { dao.getSubscribedUser(name, ACCOUNT)?.isFollowed == false }
                onView(withId(ribbon)).check(matches(withContentDescription(R.string.unsave_user)))
                tap(ribbon)
                e2e.awaitView(allOf(withId(ribbon), withContentDescription(R.string.save_user)))
            }
            // Leave room for the first feed row even on short landscape displays.
            if (landscape) scenario.onActivity {
                it.findViewById<AppBarLayout>(R.id.appbar_layout_view_user_detail).setExpanded(false, false)
            }
            val tabs = R.id.tab_layout_view_user_detail_activity
            onView(allOf(withText(R.string.posts), isDescendantOfA(withId(tabs)))).check(matches(isDisplayed()))
            e2e.awaitRequest("GET", "/user/$name/submitted")
            fun checkPage(index: Int, list: Int, text: String) {
                // A short landscape viewport can clip the row below the profile header.
                // Require the exact bound text in the active page, never a prefetched sibling.
                e2e.awaitView(allOf(withId(list), withEffectiveVisibility(Visibility.VISIBLE),
                    hasDescendant(withText(text))))
                scenario.onActivity {
                    val pager = it.findViewById<ViewPager2>(R.id.view_pager_view_user_detail_activity)
                    assertEquals(index, pager.currentItem)
                }
                if (!landscape) e2e.assertTextDisplayed(text)
            }
            checkPage(ViewUserDetailActivity.TAB_POSTS, R.id.recycler_view_post_fragment, RedditFixtures.ANONYMOUS_TITLE)
            if (landscape) {
                // On a short screen the tab's touch target can straddle the system inset.
                scenario.onActivity {
                    val comments = requireNotNull(it.findViewById<TabLayout>(tabs)
                        .getTabAt(ViewUserDetailActivity.TAB_COMMENTS))
                    assertEquals(it.getString(R.string.comments), comments.text.toString())
                    comments.select()
                }
            } else {
                openComments(tabs)
            }
            e2e.awaitRequest("GET", "/user/$name/comments")
            checkPage(ViewUserDetailActivity.TAB_COMMENTS, R.id.recycler_view_comments_listing_fragment,
                "Thanks for the example!")
        }
    }

    private fun openComments(tabs: Int) {
        onView(allOf(withText(R.string.comments), isDescendantOfA(withId(tabs)))).perform(click())
    }

    @Test fun upvotedPosts() = listing("upvoted")
    @Test fun downvotedPosts() = listing("downvoted")
    @Test fun hiddenPosts() = listing("hidden")
    @Test fun submittedPosts() = listing("submitted")
    @Test fun gildedPosts() = listing("gilded")
    @Test fun overviewPosts() = listing("overview")

    private fun listing(where: String) {
        val path = "/user/$ACCOUNT/$where"
        val title = "Account listing for $where"
        e2e.dispatcher.on("GET", "$path.json") {
            val post = RedditFixtures.post(title = title)
            if (where == "gilded") post.getJSONObject("data").put("gilded", 1)
            json(RedditFixtures.listing(post))
        }
        // AccountPostsActivity finishes for any other folder. The general user feed
        // accepts arbitrary Reddit listing names, including overview and gilded.
        val scenario = when (where) {
            "upvoted", "downvoted", "hidden" -> e2e.launch<AccountPostsActivity> {
                putExtra(AccountPostsActivity.EXTRA_USER_WHERE, where)
            }
            else -> e2e.launch<FilteredPostsActivity> {
                putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.USER)
                putExtra(FilteredPostsActivity.EXTRA_NAME, ACCOUNT)
                putExtra(FilteredPostsActivity.EXTRA_USER_WHERE, where)
            }
        }
        scenario.use {
            e2e.awaitRequest("GET", path)
            e2e.assertTextDisplayed(title)
        }
    }

    @Test fun savedPostsAndCommentsUseSeparateListings() {
        e2e.launch<AccountSavedThingActivity>().use {
            val path = "/user/$ACCOUNT/saved"
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            e2e.awaitRequest("GET", path) { it.url.queryParameter("sr_detail") == "1" }
            openComments(R.id.account_saved_thing_tab_layout)
            e2e.awaitRequest("GET", path) { it.url.queryParameter("type") == "comments" }
            e2e.assertTextDisplayed("Thanks for the example!")
        }
    }

    @Volatile private var saveResult: SubmitSaveProfileEvent? = null

    @Subscribe fun onProfileSaved(event: SubmitSaveProfileEvent) {
        saveResult = event
    }

    @Test fun editProfileSavesNameAndBioAndPreservesNsfwSetting() {
        val user = RedditFixtures.user(ACCOUNT)
        val settings = user.getJSONObject("subreddit").put("over_18", true).put("subreddit_id", "t5_profile")
        e2e.db.userDao().insert(FetchUserData.parseUserDataBase(RedditFixtures.thing("t2", user), true))
        // There is no NSFW switch in this editor. Save must round-trip the server's setting.
        e2e.dispatcher.on("GET", "/r/u_$ACCOUNT/about/edit") { json(RedditFixtures.thing("t5", settings)) }
        e2e.launch<EditProfileActivity>().use {
            val displayName = R.id.edit_text_display_name_edit_profile_activity
            val bio = R.id.edit_text_about_you_edit_profile_activity
            e2e.awaitView(allOf(withId(displayName), withText("u_$ACCOUNT community")))
            onView(withId(bio)).check(matches(withText("Discuss u_$ACCOUNT")))
            enter(displayName, "Kotlin fan")
            enter(bio, "I write apps & tutorials")
            // The editor stays open on both outcomes. Wait for the service's completion event.
            EventBus.getDefault().register(this)
            try {
                tap(R.id.action_save_edit_profile_activity)
                e2e.assertForm("/api/site_admin", "name" to "u_$ACCOUNT", "sr" to "t5_profile",
                    "title" to "Kotlin fan", "public_description" to "I write apps & tutorials", "over_18" to "true")
                e2e.waitUntil { saveResult != null }
                val result = requireNotNull(saveResult)
                assertTrue(result.errorMessage, result.isSuccess)
            } finally {
                EventBus.getDefault().unregister(this)
            }
        }
    }
}
