package ml.docilealligator.infinityforreddit.comment

import android.app.Application
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pins [ParseComment.parseSingleComment]'s handling of `link_title`, the post title
 * that names a download of media embedded in a comment (issue #389).
 *
 * Reddit sends it on comment listings — a user's comments, a subreddit's comments — but
 * omits it inside a thread, where the caller already holds the post. Both shapes have to parse:
 * the listing screens have no `Post` to fall back on, and the thread screens do.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class ParseSingleCommentLinkTitleTest {

    @Test
    fun listingCommentKeepsItsLinkTitle() {
        assertEquals("Look at this",
            ParseComment.parseSingleComment(comment("\"Look at this\""), 0).linkTitle)
    }

    @Test
    fun threadCommentHasNoLinkTitle() {
        // A thread response omits the key entirely.
        assertNull(ParseComment.parseSingleComment(comment(null), 0).linkTitle)
    }

    @Test
    fun explicitNullLinkTitleParsesInsteadOfThrowing() {
        assertNull(ParseComment.parseSingleComment(comment("null"), 0).linkTitle)
    }

    @Test
    fun linkTitleSurvivesParcelling() {
        val original = ParseComment.parseSingleComment(comment("\"Look at this\""), 0)

        val parcel = android.os.Parcel.obtain()
        try {
            original.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            val restored = Comment.CREATOR.createFromParcel(parcel)
            // Guards the read/write ordering: a field appended to one half only would shift every
            // field after it rather than fail outright.
            assertEquals("Look at this", restored.linkTitle)
            assertEquals(original.linkId, restored.linkId)
            assertEquals(original.commentRawText, restored.commentRawText)
        } finally {
            parcel.recycle()
        }
    }

    private fun comment(rawLinkTitleValue: String?): JSONObject {
        val field = rawLinkTitleValue?.let { """"link_title":$it,""" }.orEmpty()
        return JSONObject(
            """
            {
                "id":"def456",
                "name":"t1_def456",
                "author":"someone",
                "author_flair_text":null,
                $field
                "link_id":"t3_abc123",
                "subreddit":"test",
                "parent_id":"t3_abc123",
                "is_submitter":false,
                "distinguished":null,
                "body":"a comment",
                "body_html":"&lt;p&gt;a comment&lt;/p&gt;",
                "permalink":"/r/test/comments/abc123/_/def456/",
                "score":1,
                "likes":true,
                "created_utc":1754236800,
                "score_hidden":false,
                "saved":false,
                "send_replies":true,
                "locked":false,
                "can_mod_post":false,
                "collapsed":false,
                "replies":"",
                "edited":false
            }
            """.trimIndent()
        )
    }
}
