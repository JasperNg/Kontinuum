package ml.docilealligator.infinityforreddit.e2e.feeds

import android.widget.ImageView
import androidx.compose.ui.test.*
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures
import ml.docilealligator.infinityforreddit.e2e.assertTextDisplayed
import ml.docilealligator.infinityforreddit.e2e.json
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubredditAndMultiRedditE2eTest : BrowseTest() {
    private val ownPath = "/user/TestUser/m/tech"
    private val publicPath = "/user/Ada/m/tech"

    private fun subreddit() = launch<ViewSubredditDetailActivity> {
        putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, "Kotlin")
    }

    @Test fun communityHeaderBannerListingAndAboutTabUseTheSameSubreddit() {
        subreddit().use {
            view(allOf(withId(R.id.subreddit_name_text_view_view_subreddit_detail_activity), withText("r/Kotlin")))
            e2e.assertTextDisplayed(e2e.app.getString(R.string.subscribers_number_detail, 4200))
            view(withText(containsString("Discuss Kotlin")))
            val banner = view(withId(R.id.banner_image_view_view_subreddit_detail_activity))
            e2e.waitUntil {
                var loaded = false
                banner.check { image, error ->
                    if (error != null) throw error
                    loaded = (image as ImageView).drawable != null && image.hasOnClickListeners()
                }
                loaded
            }
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            get("/r/Kotlin/hot")
            tab(R.id.tab_layout_view_subreddit_detail_activity, R.id.view_pager_view_subreddit_detail_activity,
                label(R.string.about), 1)
            view(withText(containsString("Welcome to r/Kotlin")))
        }
    }

    @Test fun unsubscribeAndResubscribeUpdateTheChipAfterEachRequest() {
        val chip = withId(R.id.subscribe_subreddit_chip_view_subreddit_detail_activity)
        subreddit().use {
            view(allOf(chip, withText(R.string.unsubscribe))).perform(click())
            form("/api/subscribe", "action" to "unsub", "sr_name" to "Kotlin")
            view(allOf(chip, withText(R.string.subscribe))).perform(click())
            form("/api/subscribe", "action" to "sub", "sr_name" to "Kotlin")
            view(allOf(chip, withText(R.string.unsubscribe)))
        }
    }

    @Test fun expandingRuleRevealsItsMarkdownDescription() {
        launch<RulesActivity> { putExtra(RulesActivity.EXTRA_SUBREDDIT_NAME, "Kotlin") }.use {
            text("1. Be kind").performClick()
            e2e.assertTextDisplayed("Respect other readers.")
            get("/r/Kotlin/about/rules")
        }
    }

    @Test fun wikiRendersRequestedPageHeadingAndBody() {
        launch<WikiActivity> {
            putExtra(WikiActivity.EXTRA_SUBREDDIT_NAME, "Kotlin")
            putExtra(WikiActivity.EXTRA_WIKI_PATH, "index")
        }.use {
            view(withText(containsString("Kotlin wiki")))
            view(withText(containsString("Welcome to the community.")))
            get("/r/Kotlin/wiki/index")
        }
    }

    @Test fun pickingFlairConfirmsAndSendsTheSelectedTemplate() {
        launch<SelectUserFlairActivity> { putExtra(SelectUserFlairActivity.EXTRA_SUBREDDIT_NAME, "Kotlin") }.use {
            text("Discussion").performClick()
            get("/r/Kotlin/api/user_flair_v2")
            choose(R.string.yes)
            form("/r/Kotlin/api/selectflair", "name" to "TestUser",
                "flair_template_id" to "flair1", "text" to "Discussion")
            it.awaitFinish()
        }
    }

    @Test fun followingAnotherUsersPublicMultiPersistsItForCurrentAccount() {
        launch<UserMultiRedditsActivity> { putExtra(UserMultiRedditsActivity.EXTRA_USERNAME, "Ada") }.use {
            text("tech").performClick()
            get("/api/multi/user/Ada")
            icon(R.string.action_save)
            it.awaitFinish()
            assertTrue(publicPath in e2e.db.multiRedditDao().getFollowedMultiRedditPaths("TestUser"))
        }
    }

    @Test fun multiDetailLoadsPostsAndListsMemberCommunities() {
        launch<ViewMultiRedditDetailActivity> {
            putExtra(ViewMultiRedditDetailActivity.EXTRA_MULTIREDDIT_PATH, ownPath)
        }.use {
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            e2e.server.assertRequestMade("GET", "$ownPath/hot")
            menu(R.id.action_list_subreddits_view_multi_reddit_detail_activity, R.string.action_list_subreddits)
            e2e.assertTextDisplayed("tech's subreddits")
            e2e.assertTextDisplayed("Kotlin")
            get("/api/multi/multipath", "multipath" to ownPath)
            pressBack()
        }
    }

    @Test fun createPrivateMultiSendsNameAndDescriptionAndStoresResponse() {
        launch<CreateMultiRedditActivity>().use {
            node(hasSetTextAction() and hasText(label(R.string.multi_reddit_name_hint)))
                .performTextInput("reading")
            node(hasSetTextAction() and hasText(label(R.string.multi_reddit_description_hint)))
                .performTextInput("Weekend posts")
            icon(R.string.action_save)
            val path = "/user/TestUser/m/reading"
            val request = form("/api/multi/multipath", "multipath" to path)
            val model = JSONObject(request.queryParameter("model")!!)
            assertEquals("reading", model.getString("display_name"))
            assertEquals("Weekend posts", model.getString("description_md"))
            assertEquals("private", model.getString("visibility"))
            it.awaitFinish()
            assertEquals("reading", e2e.db.multiRedditDao().getMultiReddit(path, "TestUser")?.displayName)
        }
    }

    @Test fun editingMultiRetainsTheExistingMemberAndVisibility() {
        launch<EditMultiRedditActivity> { putExtra(EditMultiRedditActivity.EXTRA_MULTI_PATH, ownPath) }.use {
            text("Technology news").performTextReplacement("Kotlin community")
            get("/api/multi/multipath", "multipath" to ownPath)
            icon(R.string.action_save)
            val request = form("/api/multi/multipath", "multipath" to ownPath, method = "PUT")
            val model = JSONObject(request.queryParameter("model")!!)
            assertEquals("Kotlin community", model.getString("description_md"))
            assertEquals("public", model.getString("visibility"))
            assertEquals("Kotlin", model.getJSONArray("subreddits").getJSONObject(0).getString("name"))
            it.awaitFinish()
        }
    }

    @Test fun copyPublicMultiOpensTheCopiedListing() {
        e2e.dispatcher.on("POST", "/api/multi/copy") { json(RedditFixtures.multi("TestUser", "cloned")) }
        launch<ViewMultiRedditDetailActivity> {
            putExtra(ViewMultiRedditDetailActivity.EXTRA_MULTIREDDIT_PATH, publicPath)
        }.use {
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            menu(R.id.action_copy_view_multi_reddit_detail_activity, R.string.action_copy_multi_reddit)
            text("tech").performTextReplacement("cloned")
            icon(R.string.action_copy_multi_reddit)
            form("/api/multi/copy", "from" to publicPath, "display_name" to "cloned",
                "description_md" to "Technology news")
            e2e.assertTextDisplayed("cloned")
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            e2e.server.assertRequestMade("GET", "/user/TestUser/m/cloned/hot")
            pressBack()
        }
    }
}
