package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.moderation.CommentModerationActionHandler

private const val EXTRA_COMMENT = "EP"
private const val EXTRA_POSITION = "EPO"

class CommentModerationActionBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val handler = parentFragment as? CommentModerationActionHandler ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val comment = args.parcel<Comment>(EXTRA_COMMENT) ?: return invalidSheet()
        val position = args.getInt(EXTRA_POSITION, -1)
        return sheetView {
            CommentModerationActionSheetContent(handler, comment, position)
        }
    }

    @Composable
    private fun CommentModerationActionSheetContent(
        handler: CommentModerationActionHandler,
        comment: Comment,
        position: Int,
    ) {
        SheetList {
            if (!comment.isApproved) {
                action(R.string.approve, R.drawable.ic_approve_rounded_24dp) {
                    finishAction { handler.approveComment(comment, position) }
                }
            }
            if (!comment.isRemoved) {
                action(R.string.remove, R.drawable.ic_remove_24dp, destructive = true) {
                    finishAction { handler.removeComment(comment, position, false) }
                }
                action(R.string.mark_as_spam, R.drawable.ic_spam_24dp, destructive = true) {
                    finishAction { handler.removeComment(comment, position, true) }
                }
            }
            action(
                if (comment.isLocked) R.string.unlock else R.string.lock,
                if (comment.isLocked) R.drawable.ic_unlock_24dp else R.drawable.ic_lock_day_night_24dp,
            ) { finishAction { handler.toggleLock(comment, position) } }
            action(
                if (comment.isModerator) R.string.undistinguish_as_mod else R.string.distinguish_as_mod,
                if (comment.isModerator) R.drawable.ic_undistinguish_as_mod_24dp else R.drawable.ic_distinguish_as_mod_24dp,
            ) { finishAction { handler.toggleMod(comment, position) } }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance(comment: Comment, position: Int) =
            CommentModerationActionBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putParcelable(EXTRA_COMMENT, comment)
                    putInt(EXTRA_POSITION, position)
                }
            }
    }
}
