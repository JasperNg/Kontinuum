package ml.docilealligator.infinityforreddit.e2e.social

import android.os.Bundle
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.fragment.app.Fragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import java.util.concurrent.atomic.AtomicBoolean
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.e2e.*
import ml.docilealligator.infinityforreddit.fragments.InboxFragment
import ml.docilealligator.infinityforreddit.message.FetchMessage
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class InboxMessagesAndModMailE2eTest {
    private val e2e = socialRule()
    private val compose = createEmptyComposeRule()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)

    private val conversations = "/api/mod/conversations"
    private val subject = "Question about the rules"

    private fun label(id: Int) = e2e.app.getString(id)

    private fun clickText(text: String) {
        compose.assertTextDisplayed(text)
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun clickIcon(description: Int) {
        compose.onNodeWithContentDescription(label(description)).performClick()
        compose.waitForIdle()
    }

    @Test fun notificationOpensTheRepliedToCommentAndMarksItRead() {
        e2e.launch<InboxActivity>().use {
            e2e.awaitRequest("GET", "/message/inbox")
            compose.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            clickText("Post reply")
            e2e.withDestination<ViewPostDetailActivity> {
                e2e.assertForm("/api/read_message", "id" to "t1_def101")
                e2e.awaitRequest("GET", "/comments/abc101/placeholder/def101")
            }
        }
    }

    @Test fun markAllNotificationsReadFromOverflow() {
        val prefs = e2e.app.mCurrentAccountSharedPreferences
        InboxCount.set(prefs, 1)
        e2e.launch<InboxActivity>().use {
            compose.assertTextDisplayed("Post reply")
            openActionBarOverflowOrOptionsMenu(e2e.app)
            onView(withText(R.string.action_read_all_messages)).perform(click())
            e2e.awaitRequest("POST", "/api/read_all_messages")
            e2e.waitUntil { InboxCount.get(prefs) == 0 }
        }
    }

    @Test fun openMessagesTabReadPrivateThreadAndSendReply() {
        val replyText = "The project is going well!"
        // A PM reply returns a t4, whereas the shared comment endpoint returns a t1.
        e2e.dispatcher.on("POST", "/api/comment") {
            val reply = messages(ACCOUNT, "sent").getJSONObject("data").getJSONArray("children").getJSONObject(0)
            reply.getJSONObject("data").put("id", "msg102").put("name", "t4_msg102")
                .put("parent_id", "t4_msg101").put("body", replyText)
            json(obj("json" to obj("errors" to array(), "data" to obj("things" to array(reply)))))
        }
        e2e.launch<InboxActivity>().use {
            compose.assertTextDisplayed("Post reply")
            onView(allOf(withText(R.string.messages), isDescendantOfA(withId(R.id.tab_layout_inbox_activity))))
                .perform(click())
            e2e.awaitRequest("GET", "/message/messages")
            clickText("Hello from Ada")
            e2e.withDestination<ViewPrivateMessagesActivity> {
                e2e.assertForm("/api/read_message", "id" to "t4_msg101")
                e2e.assertTextDisplayed("How is your project going?")
                enter(R.id.edit_text_view_private_messages_activity, replyText)
                tap(R.id.send_image_view_view_private_messages_activity)
                e2e.assertForm("/api/comment", "thing_id" to "t4_msg101", "text" to replyText)
                e2e.awaitView(allOf(withId(R.id.message_text_view_item_private_message_sent),
                    withText(replyText), isDisplayed()))
            }
        }
    }

    // Inbox exposes only Notifications and Messages. Exercise the remaining where values
    // through the same fragment, using a distinct item ID so ViewPager cannot reuse page 0.
    private fun folder(where: String, expected: String) {
        e2e.launch<InboxActivity>().use { scenario ->
            scenario.onActivity { host ->
                host.findViewById<ViewPager2>(R.id.view_pager_inbox_activity).adapter =
                    object : FragmentStateAdapter(host) {
                        override fun getItemCount() = 1
                        override fun getItemId(position: Int) = 100L
                        override fun containsItem(itemId: Long) = itemId == 100L
                        override fun createFragment(position: Int): Fragment = InboxFragment().apply {
                            arguments = Bundle().apply { putString(InboxFragment.EXTRA_MESSAGE_WHERE, where) }
                        }
                    }
            }
            e2e.awaitRequest("GET", "/message/$where")
            compose.assertTextDisplayed(expected)
        }
    }

    @Test fun unreadFolderShowsPostReply() = folder(FetchMessage.WHERE_UNREAD, "Post reply")

    @Test fun commentRepliesFolderShowsPostReply() = folder(FetchMessage.WHERE_COMMENTS, "Post reply")

    @Test fun sentFolderFiltersOutPrivateMessagesInNotificationMode() {
        // MessageDataSource selects the private-message parser only for WHERE_MESSAGES.
        folder(FetchMessage.WHERE_SENT, label(R.string.no_messages))
    }

    @Test fun sentPrivateMessageOpensInOutgoingThread() {
        e2e.dispatcher.on("GET", "/message/messages.json") { json(messages(ACCOUNT, "sent")) }
        e2e.launch<InboxActivity> { putExtra(InboxActivity.EXTRA_VIEW_MESSAGE, true) }.use {
            clickText("Hello from Ada")
            e2e.withDestination<ViewPrivateMessagesActivity> {
                e2e.awaitView(allOf(withId(R.id.message_text_view_item_private_message_sent),
                    withText("How is your project going?"), isDisplayed()))
            }
        }
    }

    @Test fun composePrivateMessageRequiresRecipientThenSends() {
        e2e.launch<SendPrivateMessageActivity>().use { scenario ->
            clickIcon(R.string.action_send)
            compose.assertTextDisplayed(label(R.string.message_username_required))
            val fields = compose.onAllNodes(hasSetTextAction()).assertCountEquals(3)
            fields[0].performTextReplacement("Ada")
            fields[1].performTextReplacement("Project update")
            fields[2].performTextReplacement("Documentation & tests are ready.")
            clickIcon(R.string.action_send)
            e2e.assertForm("/api/compose", "to" to "Ada", "subject" to "Project update",
                "text" to "Documentation & tests are ready.")
            e2e.awaitFinished(scenario)
        }
    }

    @Test fun modMailFiltersAndConversationDetail() = modMailTabs(centered = false)

    @Test fun centeredModMailTabsStillSwitchFilters() = modMailTabs(centered = true)

    private fun modMailTabs(centered: Boolean) {
        e2e.app.mSharedPreferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, centered).apply()
        e2e.launch<ModMailActivity>().use {
            val tabs = listOf(R.string.mod_mail_unread to "unread", R.string.mod_mail_recent to "recent",
                R.string.mod_mail_mod to "mod", R.string.mod_mail_user to "user")
            for ((title, sort) in tabs) {
                val tab = compose.onNode(hasText(label(title)) and hasClickAction())
                if (sort != "unread") {
                    tab.performClick()
                    compose.waitForIdle()
                }
                e2e.awaitRequest("GET", conversations) { request ->
                    request.url.queryParameter("sort") == sort && request.url.queryParameter("state") == "all"
                }
                tab.assertIsSelected()
                compose.assertTextDisplayed(subject)
            }
            clickText(subject)
            e2e.awaitRequest("GET", "$conversations/mail1")
            e2e.assertForm("$conversations/read", "conversationIds" to "mail1")
            e2e.assertTextDisplayed("Can I post a tutorial?")
        }
    }

    @Test fun replyInSingleConversationRefreshesTheThread() {
        val path = "$conversations/mail1"
        val sent = AtomicBoolean()
        val reply = "Yes, tutorials are welcome."
        e2e.dispatcher.on("POST", path) {
            sent.set(true)
            json(modMail("mail1"))
        }
        e2e.dispatcher.on("GET", path) {
            val response = modMail("mail1")
            if (sent.get()) {
                response.getJSONObject("conversation").put("numMessages", 2).getJSONArray("objIds")
                    .put(obj("key" to "messages", "id" to "msg2"))
                response.getJSONObject("messages").put("msg2", obj("id" to "msg2",
                    "author" to obj("name" to ACCOUNT, "isMod" to true), "isInternal" to false,
                    "date" to "2026-01-01T00:10:00.000000+00:00", "body" to reply, "bodyMarkdown" to reply))
            }
            json(response)
        }
        val intent = ModMailSingleConversationActivity.getModMailSingleConversationActivityIntent(e2e.app, "mail1", null)
        ActivityScenario.launch<ModMailSingleConversationActivity>(intent).use {
            e2e.assertTextDisplayed("Can I post a tutorial?")
            compose.onNode(hasSetTextAction()).performTextReplacement(reply)
            clickIcon(R.string.content_description_send_message)
            e2e.assertForm(path, "body" to reply, "isAuthorHidden" to "true", "isInternal" to "false")
            e2e.waitUntil { e2e.server.recordedRequests().count { it.method == "GET" && it.url.encodedPath == path } >= 2 }
            e2e.assertTextDisplayed(reply)
        }
    }

    @Test fun createConversationFromModMailMenuOpensSubmittedThread() {
        val body = "Please review the posting guidelines."
        fun createdThread() = modMail("mail2").apply {
            getJSONObject("conversation").put("subject", "Posting guidelines")
            getJSONObject("messages").getJSONObject("msg1").put("bodyMarkdown", body).put("body", body)
        }
        e2e.dispatcher.on("POST", conversations) { json(createdThread()) }
        e2e.dispatcher.on("GET", "$conversations/mail2") { json(createdThread()) }
        e2e.launch<ModMailActivity>().use {
            compose.assertTextDisplayed(subject)
            clickIcon(R.string.content_description_toolbar_menu_icon)
            clickText(label(R.string.action_create_conversation))
            e2e.withDestination<CreateModMailConversationActivity> {
                clickText(label(R.string.choose_a_subreddit))
                e2e.awaitRequest("GET", "$conversations/subreddits")
                clickText(RedditFixtures.SUBREDDIT)
                val fields = compose.onAllNodes(hasSetTextAction()).assertCountEquals(3)
                fields[0].performTextReplacement("Ada")
                fields[1].performTextReplacement("Posting guidelines")
                fields[2].performTextReplacement(body)
                clickIcon(R.string.content_description_send_button)
                e2e.assertForm(conversations, "srName" to RedditFixtures.SUBREDDIT, "to" to "Ada",
                    "subject" to "Posting guidelines", "body" to body, "isAuthorHidden" to "false")
                e2e.withDestination<ModMailSingleConversationActivity> {
                    e2e.awaitRequest("GET", "$conversations/mail2")
                    e2e.assertTextDisplayed(body)
                }
            }
        }
    }
}
