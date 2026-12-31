package ml.docilealligator.infinityforreddit.comment

import android.os.Handler
import android.text.Html
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal const val MAX_REPLY_NESTING = 128

object ParseComment {
    @JvmStatic
    fun parseComment(
        executor: Executor, handler: Handler, response: String?, expandChildren: Boolean,
        commentFilter: CommentFilter, listener: ParseCommentListener,
    ) {
        executor.execute {
            try {
                val listing = JSONArray(requireNotNull(response))
                val parentId = listing.getJSONObject(0).children().getJSONObject(0)
                    .getJSONObject(JSONUtils.DATA_KEY).getString(JSONUtils.NAME_KEY)
                val roots = ArrayList<Comment>()
                val more = ArrayList<String>()
                parseCommentRecursion(listing.getJSONObject(1).children(), roots, more, 0, commentFilter)
                // Populate expansion state and placeholders even for a collapsed tree.
                val visible = ArrayList<Comment>()
                expandChildren(roots, visible, expandChildren)
                handler.post {
                    listener.onParseCommentSuccess(roots, if (expandChildren) visible else roots, parentId, more)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handler.post(listener::onParseCommentFailed)
            }
        }
    }

    @JvmStatic
    fun parseSentComment(
        executor: Executor, handler: Handler, response: String?, depth: Int, listener: ParseSentCommentListener,
    ) {
        executor.execute {
            try {
                val json = JSONObject(requireNotNull(response))
                val data = if (!json.has(JSONUtils.ID_KEY) && json.has(JSONUtils.JSON_KEY)) {
                    json.getJSONObject(JSONUtils.JSON_KEY).getJSONObject(JSONUtils.DATA_KEY)
                        .getJSONArray(JSONUtils.THINGS_KEY).getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY)
                } else json
                val comment = parseSingleComment(data, depth)
                handler.post { listener.onParseSentCommentSuccess(comment) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = response?.let(APIUtils::parseApiErrorMessage)
                handler.post { listener.onParseSentCommentFailed(error) }
            }
        }
    }

    private fun JSONObject.children() = getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY)

    @JvmStatic
    @Throws(JSONException::class)
    fun parseCommentRecursion(
        comments: JSONArray, newCommentData: ArrayList<Comment>, moreChildrenIds: ArrayList<String>,
        depth: Int, commentFilter: CommentFilter,
    ) {
        parseReplies(comments, newCommentData, moreChildrenIds, depth, commentFilter, 0)
    }

    private fun parseReplies(
        comments: JSONArray, newCommentData: ArrayList<Comment>, moreChildrenIds: ArrayList<String>,
        depth: Int, commentFilter: CommentFilter, nesting: Int,
    ) {
        // The depth field is supplied by the server and can stay zero throughout a malformed tree.
        if (nesting > MAX_REPLY_NESTING) throw JSONException("Too many nested replies")
        var length = comments.length()
        if (length == 0) return
        val last = comments.optJSONObject(length - 1)
        val more = last?.optJSONObject(JSONUtils.DATA_KEY)
        if (last != null && more != null && more.has(JSONUtils.COUNT_KEY)) {
            val ids = more.getJSONArray(JSONUtils.CHILDREN_KEY)
            for (i in 0 until ids.length()) moreChildrenIds.add(ids.getString(i))
            length--
            if (moreChildrenIds.isEmpty() && last.getString(JSONUtils.KIND_KEY) == JSONUtils.KIND_VALUE_MORE) {
                newCommentData.add(Comment(
                    more.getString(JSONUtils.PARENT_ID_KEY), more.getInt(JSONUtils.DEPTH_KEY),
                    Comment.PLACEHOLDER_CONTINUE_THREAD,
                ))
                return
            }
        }
        for (i in 0 until length) {
            val data = comments.optJSONObject(i)?.optJSONObject(JSONUtils.DATA_KEY) ?: continue
            val comment = parseSingleComment(data, depth)
            val filtered = !CommentFilter.isCommentAllowed(comment, commentFilter)
            if (filtered && commentFilter.displayMode == CommentFilter.DisplayMode.REMOVE_COMMENT) continue
            val children = data.optJSONObject(JSONUtils.REPLIES_KEY)
                ?.optJSONObject(JSONUtils.DATA_KEY)?.optJSONArray(JSONUtils.CHILDREN_KEY)
            if (children != null) {
                val parsed = ArrayList<Comment>()
                val ids = ArrayList<String>()
                parseReplies(children, parsed, ids, comment.depth, commentFilter, nesting + 1)
                comment.addChildren(parsed)
                comment.moreChildrenIds = ids
                val tail = children.optJSONObject(children.length() - 1)
                if (tail?.optString(JSONUtils.KIND_KEY) == JSONUtils.KIND_VALUE_MORE) {
                    comment.moreChildrenCount = tail.optJSONObject(JSONUtils.DATA_KEY)?.optInt(JSONUtils.COUNT_KEY) ?: 0
                }
                // addChildren already counted the parsed subtrees. Only the unloaded replies remain.
                comment.childCount += comment.pendingReplyCount
            }
            comment.isFilteredOut = filtered
            newCommentData.add(comment)
        }
    }

    /** Include replies behind a placeholder without counting the placeholder itself. */
    @JvmStatic
    fun getChildCount(comment: Comment): Int {
        var count = comment.pendingReplyCount
        for (child in comment.children) {
            if (child.placeholderType != Comment.PLACEHOLDER_LOAD_MORE_COMMENTS) count += 1 + getChildCount(child)
        }
        return count
    }

    @JvmStatic
    fun expandChildren(comments: ArrayList<Comment>, visibleComments: ArrayList<Comment>, setExpanded: Boolean) {
        for (comment in comments) {
            visibleComments.add(comment)
            if (!comment.isFilteredOut) {
                if (setExpanded || !comment.hasReply()) comment.isExpanded = true
                if (comment.hasReply()) expandChildren(comment.children, visibleComments, setExpanded)
            }
            if (!comment.moreChildrenIds.isNullOrEmpty()) {
                val placeholder = Comment(comment.fullName, comment.depth + 1, Comment.PLACEHOLDER_LOAD_MORE_COMMENTS)
                if (!comment.isFilteredOut) visibleComments.add(placeholder)
                comment.addChild(placeholder, comment.children.size)
            }
        }
    }

    private fun JSONObject.optionalString(key: String) = if (isNull(key)) null else getString(key)

    @JvmStatic
    @Throws(JSONException::class)
    fun parseSingleComment(data: JSONObject, depth: Int): Comment = with(data) {
        val flairHtml = buildString {
            if (has(JSONUtils.AUTHOR_FLAIR_RICHTEXT_KEY)) {
                val flair = getJSONArray(JSONUtils.AUTHOR_FLAIR_RICHTEXT_KEY)
                for (i in 0 until flair.length()) {
                    val part = flair.getJSONObject(i)
                    when (part.getString(JSONUtils.E_KEY)) {
                        "text" -> append(Html.escapeHtml(part.getString(JSONUtils.T_KEY)))
                        "emoji" -> append("<img src=\"").append(Html.escapeHtml(part.getString(JSONUtils.U_KEY))).append("\">")
                    }
                }
            }
        }
        var media = JSONUtils.parseMediaMetadata(data)
        val markdown = optionalString(JSONUtils.BODY_KEY)?.let { body ->
            val result = Utils.parseRedditImagesBlock(Utils.modifyMarkdown(Utils.trimTrailingWhitespace(body)), media)
            media = result.mediaMetadataMap
            result.parsedMarkdown
        }.orEmpty()
        val vote = when {
            isNull(JSONUtils.LIKES_KEY) -> Comment.VOTE_TYPE_NO_VOTE
            getBoolean(JSONUtils.LIKES_KEY) -> Comment.VOTE_TYPE_UPVOTE
            else -> Comment.VOTE_TYPE_DOWNVOTE
        }
        Comment(
            id = getString(JSONUtils.ID_KEY),
            fullName = getString(JSONUtils.NAME_KEY),
            author = getString(JSONUtils.AUTHOR_KEY),
            authorFullName = if (has(JSONUtils.AUTHOR_FULLNAME_KEY)) getString(JSONUtils.AUTHOR_FULLNAME_KEY) else "",
            authorFlair = optionalString(JSONUtils.AUTHOR_FLAIR_TEXT_KEY).orEmpty(),
            authorFlairHTML = flairHtml,
            linkAuthor = if (has(JSONUtils.LINK_AUTHOR_KEY)) getString(JSONUtils.LINK_AUTHOR_KEY) else null,
            linkTitle = optionalString(JSONUtils.LINK_TITLE_KEY),
            commentTimeMillis = getLong(JSONUtils.CREATED_UTC_KEY) * 1000,
            commentMarkdown = markdown,
            commentRawText = Utils.trimTrailingWhitespace(Html.fromHtml(getString(JSONUtils.BODY_HTML_KEY))).toString(),
            // Freshly sent comments can have an empty link_id.
            linkId = optionalString(JSONUtils.LINK_ID_KEY)?.let(Utils::idFromFullname).orEmpty(),
            subredditName = getString(JSONUtils.SUBREDDIT_KEY),
            parentId = getString(JSONUtils.PARENT_ID_KEY),
            score = getInt(JSONUtils.SCORE_KEY) - vote,
            voteType = vote,
            isSubmitter = getBoolean(JSONUtils.IS_SUBMITTER_KEY),
            distinguished = getString(JSONUtils.DISTINGUISHED_KEY),
            permalink = Html.fromHtml(getString(JSONUtils.PERMALINK_KEY)).toString(),
            depth = if (has(JSONUtils.DEPTH_KEY)) getInt(JSONUtils.DEPTH_KEY) else depth,
            collapsed = getBoolean(JSONUtils.COLLAPSED_KEY),
            hasReply = optJSONObject(JSONUtils.REPLIES_KEY) != null,
            scoreHidden = getBoolean(JSONUtils.SCORE_HIDDEN_KEY),
            saved = getBoolean(JSONUtils.SAVED_KEY),
            sendReplies = getBoolean(JSONUtils.SEND_REPLIES_KEY),
            locked = getBoolean(JSONUtils.LOCKED_KEY),
            canModComment = getBoolean(JSONUtils.CAN_MOD_POST_KEY),
            approved = has(JSONUtils.APPROVED_KEY) && getBoolean(JSONUtils.APPROVED_KEY),
            approvedAtUTC = if (isNull(JSONUtils.APPROVED_AT_UTC_KEY)) 0L else getLong(JSONUtils.APPROVED_AT_UTC_KEY) * 1000,
            approvedBy = if (has(JSONUtils.APPROVED_BY_KEY)) getString(JSONUtils.APPROVED_BY_KEY) else null,
            removed = has(JSONUtils.REMOVED_KEY) && getBoolean(JSONUtils.REMOVED_KEY),
            spam = has(JSONUtils.SPAM_KEY) && getBoolean(JSONUtils.SPAM_KEY),
            edited = optLong(JSONUtils.EDITED_KEY) * 1000,
            mediaMetadataMap = media,
        )
    }

    @JvmStatic
    fun findCommentByFullName(comments: List<Comment>, fullName: String): Comment? {
        for (comment in comments) {
            if (comment.fullName == fullName && comment.placeholderType == Comment.NOT_PLACEHOLDER) return comment
            findCommentByFullName(comment.children, fullName)?.let { return it }
        }
        return null
    }

    @JvmStatic
    fun updateChildrenCount(comments: List<Comment>) {
        for (comment in comments) {
            updateChildrenCount(comment.children)
            var count = comment.pendingReplyCount
            for (child in comment.children) {
                if (child.placeholderType != Comment.PLACEHOLDER_LOAD_MORE_COMMENTS) count += 1 + child.childCount
            }
            comment.childCount = count
        }
    }

    interface ParseCommentListener {
        fun onParseCommentSuccess(
            topLevelComments: ArrayList<Comment>, expandedComments: ArrayList<Comment>,
            parentId: String?, moreChildrenIds: ArrayList<String>,
        )
        fun onParseCommentFailed()
    }

    interface ParseSentCommentListener {
        fun onParseSentCommentSuccess(comment: Comment)
        fun onParseSentCommentFailed(errorMessage: String?)
    }
}
