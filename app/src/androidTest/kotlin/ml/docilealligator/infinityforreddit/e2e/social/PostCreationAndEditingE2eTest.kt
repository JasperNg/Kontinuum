package ml.docilealligator.infinityforreddit.e2e.social

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.e2e.*
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.SUBREDDIT
import ml.docilealligator.infinityforreddit.post.ParsePost
import org.hamcrest.Matchers.allOf
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class PostCreationAndEditingE2eTest {
    private val e2e = socialRule()
    private val compose = createEmptyComposeRule()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)

    private fun chooseDestination(row: Int, label: Int) {
        e2e.assertTextDisplayed(ACCOUNT)
        tap(row)
        compose.assertTextDisplayed(SUBREDDIT)
        compose.onNodeWithText(SUBREDDIT).performClick()
        e2e.awaitView(allOf(withId(label), withText(SUBREDDIT), isDisplayed()))
    }

    @Test fun textPostRestoresDraftAndSubmitsFlairSpoilerAndNsfw() {
        e2e.launch<PostTextActivity>().use { scenario ->
            val title = "Kotlin + Android"
            val body = "Discuss **collections** & sequences."
            chooseDestination(R.id.subreddit_relative_layout_post_text_activity, R.id.subreddit_name_text_view_post_text_activity)
            tap(R.id.flair_custom_text_view_post_text_activity)
            compose.assertTextDisplayed("Discussion")
            compose.onNodeWithText("Discussion").performClick()
            compose.waitForIdle()
            e2e.awaitView(allOf(withId(R.id.flair_custom_text_view_post_text_activity), withText("Discussion")))
            checkPostFlags(R.id.nsfw_custom_text_view_post_text_activity, R.id.spoiler_custom_text_view_post_text_activity)
            enter(R.id.post_title_edit_text_post_text_activity, title)
            enter(R.id.post_text_content_edit_text_post_text_activity, body)

            // Post drafts live in saved instance state, unlike persisted comment drafts.
            scenario.recreate()
            onView(withId(R.id.post_title_edit_text_post_text_activity)).check(matches(withText(title)))
            onView(withId(R.id.post_text_content_edit_text_post_text_activity)).check(matches(withText(body)))
            onView(withId(R.id.subreddit_name_text_view_post_text_activity)).check(matches(withText(SUBREDDIT)))
            onView(withId(R.id.flair_custom_text_view_post_text_activity)).check(matches(withText("Discussion")))
            tap(R.id.action_send_post_text_activity)
            e2e.assertForm("/api/submit", "kind" to "self", "sr" to SUBREDDIT, "title" to title,
                "text" to body, "nsfw" to "false", "spoiler" to "true", "flair_id" to "flair1",
                "flair_text" to "Discussion")
            e2e.withDestination<ViewPostDetailActivity>()
        }
    }

    @Test fun linkPostEncodesFullUrlAndTitle() {
        e2e.launch<PostLinkActivity>().use {
            chooseDestination(R.id.subreddit_relative_layout_post_link_activity, R.id.subreddit_name_text_view_post_link_activity)
            val url = "https://kotlinlang.org/docs/?topic=flow&lang=en"
            enter(R.id.post_title_edit_text_post_link_activity, "Flow guide")
            enter(R.id.post_link_edit_text_post_link_activity, url)
            tap(R.id.action_send_post_link_activity)
            e2e.assertForm("/api/submit", "kind" to "link", "sr" to SUBREDDIT,
                "title" to "Flow guide", "url" to url)
            e2e.withDestination<ViewPostDetailActivity>()
        }
    }

    @Test fun pollRequiresTwoAnswersAndPreservesOptionOrder() {
        e2e.launch<PostPollActivity>().use {
            chooseDestination(R.id.subreddit_relative_layout_post_poll_activity, R.id.subreddit_name_text_view_post_poll_activity)
            enter(R.id.post_title_edit_text_post_poll_activity, "Next meetup")
            enter(R.id.post_content_edit_text_post_poll_activity, "Pick a day")
            enter(R.id.option_1_text_input_layout_edit_text_post_poll_activity, "Saturday")
            tap(R.id.action_send_post_poll_activity)
            e2e.assertTextDisplayed(e2e.app.getString(R.string.two_options_required))
            enter(R.id.option_2_text_input_layout_edit_text_post_poll_activity, "Sunday")
            tap(R.id.action_send_post_poll_activity)
            val poll = e2e.awaitRequest("POST", "/api/submit_poll_post")
            val payload = JSONObject(requireNotNull(poll.body).utf8())
            assertEquals(SUBREDDIT, payload.getString("sr"))
            assertEquals("Next meetup", payload.getString("title"))
            assertEquals("Pick a day", payload.getString("text"))
            assertEquals(3, payload.getInt("duration"))
            assertEquals(array("Saturday", "Sunday").toString(), payload.getJSONArray("options").toString())
            e2e.withDestination<ViewPostDetailActivity>()
        }
    }

    @Test fun crosspostUsesOriginalFullnameAndEligibleDestination() {
        val source = ParsePost.parseBasicData(RedditFixtures.post(subreddit = "Android").getJSONObject("data"))
        e2e.dispatcher.on("GET", "/api/crosspostable_subreddits") { json(array(SUBREDDIT)) }
        e2e.launch<SubmitCrosspostActivity> {
            putExtra(SubmitCrosspostActivity.EXTRA_POST, source)
        }.use {
            val request = e2e.awaitRequest("GET", "/api/crosspostable_subreddits")
            assertEquals("Android", request.url.queryParameter("sr_name"))
            val title = R.id.post_title_edit_text_submit_crosspost_activity
            onView(withId(title)).check(matches(withText(source.title)))
            val target = R.id.subreddit_name_text_view_submit_crosspost_activity
            chooseDestination(target, target)
            enter(title, "Shared from Android")
            tap(R.id.action_send_submit_crosspost_activity)
            e2e.assertForm("/api/submit", "kind" to "crosspost", "sr" to SUBREDDIT,
                "title" to "Shared from Android", "crosspost_fullname" to "t3_abc101")
            e2e.withDestination<ViewPostDetailActivity>()
        }
    }

    @Test fun imageRequiresMediaAndRetainsTitleOnCancel() {
        e2e.launch<PostImageActivity> { putExtra(PostImageActivity.EXTRA_SUBREDDIT_NAME, SUBREDDIT) }.use {
            verifyEmptyMediaForm(
                R.id.subreddit_name_text_view_post_image_activity, R.id.post_title_edit_text_post_image_activity,
                R.id.flair_custom_text_view_post_image_activity, R.id.nsfw_custom_text_view_post_image_activity,
                R.id.spoiler_custom_text_view_post_image_activity, R.id.action_send_post_image_activity,
                R.id.select_from_library_fab_post_image_activity,
                R.id.capture_fab_post_image_activity,
            )
        }
    }

    @Test fun galleryRequiresAnImageAndRetainsTitleOnCancel() {
        e2e.launch<PostGalleryActivity> { putExtra(PostGalleryActivity.EXTRA_SUBREDDIT_NAME, SUBREDDIT) }.use {
            verifyEmptyMediaForm(
                R.id.subreddit_name_text_view_post_gallery_activity, R.id.post_title_edit_text_post_gallery_activity,
                R.id.flair_custom_text_view_post_gallery_activity, R.id.nsfw_custom_text_view_post_gallery_activity,
                R.id.spoiler_custom_text_view_post_gallery_activity, R.id.action_send_post_gallery_activity,
                R.id.fab_item_gallery_submission_add_image,
            )
        }
    }

    @Test fun videoRequiresMediaAndRetainsTitleOnCancel() {
        e2e.launch<PostVideoActivity> { putExtra(PostVideoActivity.EXTRA_SUBREDDIT_NAME, SUBREDDIT) }.use {
            verifyEmptyMediaForm(
                R.id.subreddit_name_text_view_post_video_activity, R.id.post_title_edit_text_post_video_activity,
                R.id.flair_custom_text_view_post_video_activity, R.id.nsfw_custom_text_view_post_video_activity,
                R.id.spoiler_custom_text_view_post_video_activity, R.id.action_send_post_video_activity,
                R.id.select_from_library_fab_post_video_activity,
                R.id.capture_fab_post_video_activity,
            )
        }
    }

    private fun checkPostFlags(nsfw: Int, spoiler: Int) {
        // These layouts leave the NSFW label gone even after choosing a subreddit.
        onView(withId(nsfw)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        tap(spoiler)
    }

    private fun verifyEmptyMediaForm(
        subreddit: Int, title: Int, flair: Int, nsfw: Int, spoiler: Int, send: Int, vararg pickers: Int,
    ) {
        e2e.assertTextDisplayed(ACCOUNT)
        onView(withId(subreddit)).check(matches(allOf(isDisplayed(), withText(SUBREDDIT),
            withParent(isClickable()))))
        onView(withId(flair)).check(matches(allOf(isDisplayed(), isClickable())))
        checkPostFlags(nsfw, spoiler)
        for (id in pickers) e2e.awaitView(allOf(withId(id), isDisplayed(), isClickable()))
        enter(title, "Pending attachment")
        tap(send)
        e2e.assertTextDisplayed(e2e.app.getString(R.string.select_an_image))
        pressBack()
        onView(withText(R.string.discard_detail)).inRoot(isDialog()).check(matches(isDisplayed()))
        onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click())
        onView(withId(title)).check(matches(withText("Pending attachment")))
        assertFalse(e2e.server.recordedRequests().any {
            it.method == "POST" && (it.target.startsWith("/api/submit") || it.target.startsWith("/api/media"))
        })
    }

    private fun editSelfPost() = e2e.launch<EditPostActivity> {
        putExtra(EditPostActivity.EXTRA_FULLNAME, "t3_abc101")
        putExtra(EditPostActivity.EXTRA_TITLE, RedditFixtures.ANONYMOUS_TITLE)
        putExtra(EditPostActivity.EXTRA_CONTENT, "Original post")
        putExtra(EditPostActivity.EXTRA_SUBREDDIT_NAME, SUBREDDIT)
    }

    @Test fun editSelfPostSubmitsNewBodyForOriginalPost() {
        editSelfPost().use { scenario ->
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            val editor = R.id.post_content_edit_text_edit_post_activity
            onView(withId(editor)).check(matches(withText("Original post")))
            enter(editor, "Revised **post**")
            tap(R.id.action_send_edit_post_activity)
            e2e.assertForm("/api/editusertext", "thing_id" to "t3_abc101", "text" to "Revised **post**")
            e2e.awaitFinished(scenario)
        }
    }

    @Test fun rejectedPostEditKeepsTheUnsavedText() {
        val reason = "Please shorten your post"
        e2e.dispatcher.on("POST", "/api/editusertext") {
            json(obj("json" to obj("errors" to array(array("TOO_LONG", reason, "text")))))
        }
        editSelfPost().use {
            val field = R.id.post_content_edit_text_edit_post_activity
            enter(field, "Revision to shorten")
            tap(R.id.action_send_edit_post_activity)
            e2e.assertTextDisplayed(reason)
            onView(withId(field)).check(matches(withText("Revision to shorten")))
            e2e.assertForm("/api/editusertext", "thing_id" to "t3_abc101", "text" to "Revision to shorten")
        }
    }
}
