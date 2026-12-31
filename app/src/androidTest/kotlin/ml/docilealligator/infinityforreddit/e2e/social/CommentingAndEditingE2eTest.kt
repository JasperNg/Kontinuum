package ml.docilealligator.infinityforreddit.e2e.social

import android.widget.EditText
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import com.kaspersky.kaspresso.testcases.api.testcase.TestCase
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CommentActivity
import ml.docilealligator.infinityforreddit.activities.EditCommentActivity
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter.Companion.BOLD
import ml.docilealligator.infinityforreddit.comment.DraftType
import ml.docilealligator.infinityforreddit.e2e.*
import org.hamcrest.Matchers.allOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CommentingAndEditingE2eTest : TestCase() {
    @get:Rule val e2e = socialRule()

    private val editor = R.id.comment_comment_edit_text

    private fun reply(parent: String) = e2e.launch<CommentActivity> {
        val nested = parent.startsWith("t1_")
        putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, parent)
        putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, RedditFixtures.SUBREDDIT)
        putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, if (nested) "Grace" else "Ada")
        putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, nested)
        putExtra(CommentActivity.EXTRA_PARENT_POSITION_KEY, 3)
        putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, if (nested) 1 else 0)
        if (nested) {
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, "Thanks for the example!")
        } else {
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, RedditFixtures.ANONYMOUS_TITLE)
        }
    }

    private fun draft(parent: String) = e2e.db.commentDraftDao().getCommentDraftsForBackup()
        .singleOrNull { it.parentFullName == parent && it.draftType == DraftType.REPLY }

    @Test fun boldPostReplyUsesPostFullnameAndClearsSeededDraft() = run {
        val parent = "t3_abc101"
        reply(parent).use { scenario ->
            step("Restore the seeded post reply and apply bold from the Markdown toolbar") {
                e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
                e2e.assertTextDisplayed(ACCOUNT)
                e2e.awaitView(allOf(withId(editor), withText("My draft reply")))
                val toolbar = R.id.comment_markdown_bottom_bar_recycler_view
                onView(withId(toolbar)).check(matches(isDisplayed()))
                scenario.onActivity {
                    it.findViewById<EditText>(editor).selectAll()
                    it.findViewById<RecyclerView>(toolbar).scrollToPosition(BOLD)
                }
                e2e.waitUntil {
                    var clicked = false
                    scenario.onActivity {
                        val bar = it.findViewById<RecyclerView>(toolbar)
                        clicked = bar.findViewHolderForAdapterPosition(BOLD)?.itemView?.performClick() == true
                    }
                    clicked
                }
                onView(withId(editor)).check(matches(withText("**My draft reply**")))
            }
            step("Send the formatted text and wait for successful draft deletion") {
                tap(R.id.action_send_comment_activity)
                e2e.assertForm("/api/comment", "thing_id" to parent, "text" to "**My draft reply**")
                e2e.awaitFinished(scenario)
                assertNull(draft(parent))
            }
        }
    }

    @Test fun saveReopenAndSendNestedCommentDraft() = run {
        val parent = "t1_def101"
        val text = "A **nested** answer & a link"
        step("Save a reply against the comment without replacing the post draft") {
            reply(parent).use { scenario ->
                e2e.assertTextDisplayed("Grace")
                enter(editor, text)
                // Navigate up independently of the delayed keyboard, then wait for the dialog window.
                onView(allOf(withParent(withId(R.id.comment_toolbar)),
                    withContentDescription(androidx.appcompat.R.string.abc_action_bar_up_description)))
                    .perform(click())
                onView(withText(R.string.save_comment_draft)).inRoot(isDialog()).check(matches(isDisplayed()))
                onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click())
                e2e.awaitFinished(scenario)
            }
            assertEquals(text, draft(parent)?.content)
            assertEquals("My draft reply", draft("t3_abc101")?.content)
        }
        step("Reopen the saved comment and submit it to its own parent") {
            e2e.dispatcher.on("POST", "/api/comment") {
                val child = RedditFixtures.comment(body = text, id = "def103")
                child.getJSONObject("data").put("author", ACCOUNT).put("parent_id", parent).put("depth", 1)
                json(obj("json" to obj("errors" to array(), "data" to obj("things" to array(child)))))
            }
            reply(parent).use { scenario ->
                e2e.assertTextDisplayed(ACCOUNT)
                e2e.awaitView(allOf(withId(editor), withText(text)))
                tap(R.id.action_send_comment_activity)
                e2e.assertForm("/api/comment", "thing_id" to parent, "text" to text)
                e2e.awaitFinished(scenario)
                assertNull(draft(parent))
                assertNotNull(draft("t3_abc101"))
            }
        }
    }

    @Test fun editExistingCommentSendsRevisedMarkdown() = run {
        step("Edit an existing comment and submit the original fullname") {
            e2e.launch<EditCommentActivity> {
                putExtra(EditCommentActivity.EXTRA_FULLNAME, "t1_def103")
                putExtra(EditCommentActivity.EXTRA_CONTENT, "First version")
                putExtra(EditCommentActivity.EXTRA_POSITION, 2)
                putExtra(EditCommentActivity.EXTRA_SUBREDDIT_NAME, RedditFixtures.SUBREDDIT)
            }.use { scenario ->
                val field = R.id.comment_edit_text_edit_comment_activity
                onView(withId(field)).check(matches(withText("First version")))
                onView(withId(R.id.markdown_bottom_bar_recycler_view_edit_comment_activity)).check(matches(isDisplayed()))
                val revision = "Updated *explanation* + example"
                enter(field, revision)
                tap(R.id.action_send_edit_comment_activity)
                e2e.assertForm("/api/editusertext", "thing_id" to "t1_def103", "text" to revision)
                e2e.awaitFinished(scenario)
            }
        }
    }
}
