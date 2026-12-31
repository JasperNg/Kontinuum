package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.moderation.PostModerationActionHandler
import ml.docilealligator.infinityforreddit.post.Post

private const val EXTRA_POST = "EP"
private const val EXTRA_POSITION = "EPO"
private const val EXTRA_HIDE_CHANGE_FLAIR_OPTION = "EHCFO"

class PostModerationActionBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val handler = parentFragment as? PostModerationActionHandler ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val post = args.parcel<Post>(EXTRA_POST) ?: return invalidSheet()
        val position = args.getInt(EXTRA_POSITION, -1)
        return sheetView {
            PostModerationActionSheetContent(handler, post, position, args.getBoolean(EXTRA_HIDE_CHANGE_FLAIR_OPTION))
        }
    }

    @Composable
    private fun PostModerationActionSheetContent(
        handler: PostModerationActionHandler,
        post: Post,
        position: Int,
        hideChangeFlairOption: Boolean,
    ) {
        SheetList {
            if (!post.isApproved) {
                action(R.string.approve, R.drawable.ic_approve_rounded_24dp) {
                    finishAction { handler.approvePost(post, position) }
                }
            }
            if (!post.isRemoved) {
                action(R.string.remove, R.drawable.ic_remove_24dp, destructive = true) {
                    finishAction { handler.removePost(post, position, false) }
                }
                action(R.string.mark_as_spam, R.drawable.ic_spam_24dp, destructive = true) {
                    finishAction { handler.removePost(post, position, true) }
                }
            }
            action(
                if (post.isLocked) R.string.unlock else R.string.lock,
                if (post.isLocked) R.drawable.ic_unlock_24dp else R.drawable.ic_lock_day_night_24dp,
            ) { finishAction { handler.toggleLock(post, position) } }
            action(
                if (post.isStickied) R.string.unset_sticky_post else R.string.set_sticky_post,
                if (post.isStickied) R.drawable.ic_unstick_post_24dp else R.drawable.ic_stick_post_24dp,
            ) { finishAction { handler.toggleSticky(post, position) } }
            action(
                if (post.isNSFW) R.string.action_unmark_nsfw else R.string.action_mark_nsfw,
                if (post.isNSFW) R.drawable.ic_unmark_nsfw_24dp else R.drawable.ic_mark_nsfw_24dp,
            ) { finishAction { handler.toggleNSFW(post, position) } }
            action(
                if (post.isSpoiler) R.string.action_unmark_spoiler else R.string.action_mark_spoiler,
                if (post.isSpoiler) R.drawable.ic_unmark_spoiler_24dp else R.drawable.ic_spoiler_24dp,
            ) { finishAction { handler.toggleSpoiler(post, position) } }
            action(
                if (post.isModerator) R.string.undistinguish_as_mod else R.string.distinguish_as_mod,
                if (post.isModerator) R.drawable.ic_undistinguish_as_mod_24dp else R.drawable.ic_distinguish_as_mod_24dp,
            ) { finishAction { handler.toggleMod(post, position) } }
            if (!hideChangeFlairOption) {
                action(R.string.edit_flair, R.drawable.ic_edit_day_night_24dp) {
                    finishAction { handler.changeFlair(post, position) }
                }
            }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance(post: Post, hideChangeFlairOption: Boolean = false, position: Int) =
            PostModerationActionBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putParcelable(EXTRA_POST, post)
                    putBoolean(EXTRA_HIDE_CHANGE_FLAIR_OPTION, hideChangeFlairOption)
                    putInt(EXTRA_POSITION, position)
                }
            }
    }
}
