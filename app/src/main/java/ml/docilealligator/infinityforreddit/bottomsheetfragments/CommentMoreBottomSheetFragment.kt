package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.moderation.CommentModerationActionHandler
import ml.docilealligator.infinityforreddit.post.FetchRemovedPost
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.shareCommentAsScreenshot

class CommentMoreBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_COMMENT = "ECF"
        const val EXTRA_EDIT_AND_DELETE_AVAILABLE = "EEADA"
        const val EXTRA_POSITION = "EP"
        const val EXTRA_SHOW_REPLY_OPTION = "ESRO"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_POST = "EPO"
        const val EXTRA_THREAD_COMMENTS = "ETC"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? BaseActivity ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val comment = args.parcel<Comment>(EXTRA_COMMENT) ?: return invalidSheet()
        val post = args.parcel<Post>(EXTRA_POST)
        val thread = args.parcels<Comment>(EXTRA_THREAD_COMMENTS)
        return sheetView {
            CommentMoreSheetContent(
                host, comment, args.getInt(EXTRA_POSITION), args.getBoolean(EXTRA_EDIT_AND_DELETE_AVAILABLE),
                args.getBoolean(EXTRA_SHOW_REPLY_OPTION), post, thread,
            )
        }
    }

    @Composable
    private fun CommentMoreSheetContent(
        host: BaseActivity,
        comment: Comment,
        position: Int,
        canEdit: Boolean,
        canReply: Boolean,
        post: Post?,
        thread: List<Comment>?,
    ) {
        val signedIn = host.accountName != Account.ANONYMOUS_ACCOUNT && !host.accessToken.isNullOrEmpty()
        val raw = comment.commentRawText
        val markdown = comment.commentMarkdown
        SheetList {
            when {
                comment.isApproved -> heading(getString(R.string.approved_status, comment.approvedBy.orEmpty()))
                comment.isRemoved -> heading(getString(if (comment.isSpam) R.string.comment_spam_status else R.string.comment_removed_status))
            }
            if (signedIn && canEdit) {
                action(R.string.edit, R.drawable.ic_edit_day_night_24dp) {
                    finishAction { edit(host, comment, position) }
                }
                action(R.string.delete, R.drawable.ic_delete_day_night_24dp, destructive = true) {
                    finishAction {
                        when (host) {
                            is ViewPostDetailActivity -> host.deleteComment(comment.fullName, position)
                            is ViewUserDetailActivity -> host.deleteComment(comment.fullName)
                        }
                    }
                }
            }
            if (canReply && !comment.isLocked) {
                action(R.string.reply, R.drawable.ic_reply_day_night_24dp) {
                    finishAction { reply(host, comment, position) }
                }
            }
            action(
                if (comment.isSaved) R.string.unsave_comment else R.string.save_comment,
                if (comment.isSaved) R.drawable.ic_bookmark_day_night_24dp else R.drawable.ic_bookmark_border_day_night_24dp,
            ) {
                finishAction {
                    when (host) {
                        is ViewPostDetailActivity -> host.toggleSaveComment(comment, position)
                        is ViewUserDetailActivity -> host.toggleSaveComment(comment, position)
                    }
                }
            }
            comment.permalink?.let { url ->
                item(key = "share", contentType = "share") {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.share)) },
                        leadingContent = { Icon(painterResource(R.drawable.ic_share_day_night_24dp), null) },
                        modifier = Modifier.combinedClickable(
                            onClick = { finishAction { host.shareLink(url) } },
                            onLongClickLabel = stringResource(R.string.copy_link),
                            onLongClick = { finishAction { host.copyLink(url) } },
                        ),
                    )
                }
            }
            action(R.string.share_as_image, R.drawable.ic_image_day_night_24dp) {
                finishAction { shareCommentAsScreenshot(host, comment) }
            }
            if (post != null && !thread.isNullOrEmpty()) {
                action(R.string.share_as_image_with_thread, R.drawable.ic_image_day_night_24dp) {
                    finishAction { shareImage(host, post, thread) }
                }
            }
            if (raw != null || markdown != null) {
                action(R.string.copy_text, R.drawable.ic_copy_day_night_24dp) {
                    finishAction { CopyTextBottomSheetFragment.show(host.supportFragmentManager, raw, markdown) }
                }
            }
            if (host is ViewPostDetailActivity) {
                val speech = host.textToSpeechHelper
                action(if (speech.isSpeaking()) R.string.stop_reading else R.string.read_aloud, R.drawable.ic_read_aloud_day_night_24dp) {
                    finishAction {
                        if (speech.isSpeaking()) speech.stop() else if (raw != null) speech.speak(raw)
                    }
                }
            }
            if (raw != null) {
                action(R.string.translate, R.drawable.ic_language_day_night_24dp) {
                    finishAction { Utils.translateText(host, raw) }
                }
            }
            if (host is ViewPostDetailActivity && (comment.isRemoved || comment.isAuthorDeleted ||
                    FetchRemovedPost.isRemovalPlaceholder(raw) || FetchRemovedPost.isRemovalPlaceholder(markdown))
            ) {
                action(R.string.recover_comment, R.drawable.ic_history_day_night_24dp) {
                    finishAction { host.recoverComment(comment, position) }
                }
            }
            action(R.string.report, R.drawable.ic_report_day_night_24dp) {
                finishAction {
                    startActivity(Intent(host, ReportActivity::class.java).apply {
                        putExtra(ReportActivity.EXTRA_SUBREDDIT_NAME, comment.subredditName)
                        putExtra(ReportActivity.EXTRA_THING_FULLNAME, comment.fullName)
                    })
                }
            }
            action(R.string.add_to_comment_filter, R.drawable.ic_filter_day_night_24dp) {
                finishAction {
                    startActivity(Intent(host, CommentFilterPreferenceActivity::class.java)
                        .putExtra(CommentFilterPreferenceActivity.EXTRA_COMMENT, comment))
                }
            }
            if (signedIn && comment.author == host.accountName) {
                action(
                    if (comment.isSendReplies) R.string.disable_reply_notifications else R.string.enable_reply_notifications,
                    R.drawable.ic_notifications_day_night_24dp,
                ) {
                    finishAction {
                        when (host) {
                            is ViewPostDetailActivity -> host.toggleReplyNotifications(comment, position)
                            is ViewUserDetailActivity -> host.toggleReplyNotifications(comment, position)
                        }
                    }
                }
            }
            if (signedIn) {
                comment.linkId?.let { id ->
                    action(R.string.set_reminder, R.drawable.ic_reminder_day_night_24dp) {
                        finishAction { SetReminderActivity.startReminderActivity(host, id, comment) }
                    }
                }
            }
            if (host is ViewPostDetailActivity && comment.depth > 0) {
                action(R.string.jump_to_parent_comment, R.drawable.ic_keyboard_double_arrow_up_day_night_24dp) {
                    finishAction { host.scrollToParentComment(position, comment.depth) }
                }
            }
            if (comment.isCanModComment && parentFragment is CommentModerationActionHandler) {
                action(R.string.moderation, R.drawable.ic_mod_24dp) {
                    finishAction {
                        CommentModerationActionBottomSheetFragment.newInstance(comment, position).show(parentFragmentManager, null)
                    }
                }
            }
        }
    }

    // The activity still owns the legacy result callbacks for both editors.
    @Suppress("DEPRECATION")
    private fun edit(host: BaseActivity, comment: Comment, position: Int) {
        val intent = Intent(host, EditCommentActivity::class.java).apply {
            putExtra(EditCommentActivity.EXTRA_FULLNAME, comment.fullName)
            putExtra(EditCommentActivity.EXTRA_CONTENT, comment.commentMarkdown)
            putExtra(EditCommentActivity.EXTRA_SUBREDDIT_NAME, comment.subredditName)
            putExtra(EditCommentActivity.EXTRA_POSITION, position)
            comment.mediaMetadataMap?.let {
                putParcelableArrayListExtra(EditCommentActivity.EXTRA_MEDIA_METADATA_LIST, ArrayList(it.values))
            }
        }
        val request = if (host is ViewPostDetailActivity) ViewPostDetailActivity.EDIT_COMMENT_REQUEST_CODE
            else ViewUserDetailActivity.EDIT_COMMENT_REQUEST_CODE
        host.startActivityForResult(intent, request)
    }

    @Suppress("DEPRECATION")
    private fun reply(host: BaseActivity, comment: Comment, position: Int) {
        val intent = Intent(host, CommentActivity::class.java).apply {
            putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, comment.depth + 1)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, comment.author)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, comment.commentMarkdown)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, comment.commentRawText)
            putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, comment.fullName)
            putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, true)
            putExtra(CommentActivity.EXTRA_PARENT_POSITION_KEY, position)
        }
        host.startActivityForResult(intent, CommentActivity.WRITE_COMMENT_REQUEST_CODE)
    }
}
