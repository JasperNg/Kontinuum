package ml.docilealligator.infinityforreddit.e2e.feeds

import androidx.compose.ui.test.performClick
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.FullMarkdownActivity
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.activities.ReportActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures
import ml.docilealligator.infinityforreddit.e2e.assertTextDisplayed
import ml.docilealligator.infinityforreddit.e2e.json
import org.hamcrest.Matchers.containsString
import org.json.JSONArray
import org.junit.Test

class PostDetailAndCommentsE2eTest : BrowseTest() {
    private val list = R.id.post_detail_recycler_view_view_post_detail_fragment

    @Test fun tappingFeedTitleOpensTheMatchingDiscussionAndBackReturnsToHome() {
        e2e.dispatcher.on("GET", "/best") {
            json(RedditFixtures.listing(RedditFixtures.post("aca101", "A local discussion")))
        }
        launch<MainActivity>().use {
            view(withText("A local discussion")).perform(click())
            view(withId(R.id.toolbar_view_post_detail_activity))
            get("/comments/aca101")
            scrollList(list, 1)
            e2e.assertTextDisplayed("Thanks for the example!")
            pressBack()
            e2e.assertTextDisplayed("A local discussion")
        }
    }

    @Test fun directLinkRendersBodyAndTogglesNestedReplyWithoutRemovingParent() {
        discussion("aca102", nested = true)
        detail("aca102").use {
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            view(withText(containsString("Welcome to r/Kotlin")))
            scrollList(list, 2)
            e2e.assertTextDisplayed("A nested answer")
            view(withText("Thanks for the example!")).perform(click())
            awaitRowCount(2)
            e2e.waitUntil { !visible(withText("A nested answer")) }
            view(withText("Thanks for the example!")).perform(click())
            awaitRowCount(3)
            scrollList(list, 2)
            e2e.assertTextDisplayed("A nested answer")
        }
    }

    @Test fun postAndCommentActionsUseDifferentFullnames() {
        discussion("aca103")
        detail("aca103").use {
            tap(R.id.upvote_button_item_post_detail_text)
            form("/api/vote", "dir" to "1", "id" to "t3_aca103")
            tap(R.id.save_button_item_post_detail_text)
            form("/api/save", "id" to "t3_aca103")
            scrollList(list, 1)
            e2e.assertTextDisplayed("Thanks for the example!")
            tap(R.id.upvote_button_item_post_comment)
            form("/api/vote", "dir" to "1", "id" to "t1_def101")
            if (visible(withId(R.id.save_button_item_post_comment))) {
                tap(R.id.save_button_item_post_comment)
            } else {
                tap(R.id.more_button_item_post_comment)
                choose(R.string.save_comment)
            }
            form("/api/save", "id" to "t1_def101")
        }
    }

    @Test fun newCommentSortReplacesTheOriginalTree() {
        e2e.dispatcher.on("GET", "/comments/aca104.json") { request ->
            val newest = request.url.queryParameter("sort") == "new"
            val body = if (newest) "Latest response" else "Original response"
            json(JSONArray().put(RedditFixtures.listing(RedditFixtures.post("aca104")))
                .put(RedditFixtures.listing(RedditFixtures.comment("aca104", if (newest) "def102" else "def101", body))))
        }
        detail("aca104").use {
            e2e.assertTextDisplayed("Original response")
            menu(R.id.action_sort_view_post_detail_fragment, R.string.action_sort)
            choose(R.string.sort_new)
            get("/comments/aca104", "sort" to "new")
            e2e.assertTextDisplayed("Latest response")
        }
    }

    @Test fun markdownPreviewRendersEmphasisWithoutDelimiterCharacters() {
        launch<FullMarkdownActivity> {
            putExtra(FullMarkdownActivity.EXTRA_MARKDOWN, "Read **Kotlin** today")
            putExtra(FullMarkdownActivity.EXTRA_IS_POST, true)
        }.use {
            e2e.assertTextDisplayed("Read Kotlin today")
        }
    }

    @Test fun reportSubmitsTheSelectedSubredditRuleForTheComment() {
        launch<ReportActivity> {
            putExtra(ReportActivity.EXTRA_SUBREDDIT_NAME, "Kotlin")
            putExtra(ReportActivity.EXTRA_THING_FULLNAME, "t1_def101")
        }.use {
            text("Be kind").performClick()
            get("/r/Kotlin/about/rules")
            icon(R.string.action_send)
            form("/api/report", "thing_id" to "t1_def101", "sr_name" to "Kotlin",
                "reason" to "rule_reason_selected", "rule_reason" to "Be kind")
            it.awaitFinish()
        }
    }

    // Different IDs isolate the app's process-local discussion cache across scenarios.
    private fun detail(id: String) = launch<ViewPostDetailActivity> {
        putExtra(ViewPostDetailActivity.EXTRA_POST_ID, id)
    }

    private fun discussion(id: String, nested: Boolean = false) {
        e2e.dispatcher.on("GET", "/comments/$id.json") {
            val parent = RedditFixtures.comment(id)
            if (nested) {
                val reply = RedditFixtures.comment(id, "def102", "A nested answer")
                reply.getJSONObject("data").put("depth", 1).put("parent_id", "t1_def101")
                parent.getJSONObject("data").put("replies", RedditFixtures.listing(reply))
            }
            json(JSONArray().put(RedditFixtures.listing(RedditFixtures.post(id)))
                .put(RedditFixtures.listing(parent)))
        }
    }

    private fun awaitRowCount(expected: Int) {
        val rows = view(withId(list))
        e2e.waitUntil {
            var count: Int? = null
            rows.check { v, error ->
                if (error != null) throw error
                count = (v as RecyclerView).adapter?.itemCount
            }
            count == expected
        }
    }
}
