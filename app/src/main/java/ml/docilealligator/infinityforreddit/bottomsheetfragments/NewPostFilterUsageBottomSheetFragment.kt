package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsageGroups

class NewPostFilterUsageBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    fun interface Host {
        fun newPostFilterUsage(type: Int)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? Host ?: return invalidSheet()
        return sheetView { NewPostFilterUsageSheetContent(host) }
    }

    @Composable
    private fun NewPostFilterUsageSheetContent(host: Host) {
        SheetList {
            action(R.string.post_filter_usage_all_feeds, R.drawable.ic_apply_to_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsageGroups.ALL_FEEDS_TYPE) }
            }
            action(R.string.home, R.drawable.ic_home_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.HOME_TYPE) }
            }
            action(R.string.post_filter_usage_subreddits, R.drawable.ic_subreddit_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.SUBREDDIT_TYPE) }
            }
            action(R.string.user, R.drawable.ic_user_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.USER_TYPE) }
            }
            action(R.string.post_filter_usage_multireddits, R.drawable.ic_multi_reddit_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.MULTIREDDIT_TYPE) }
            }
            action(R.string.search, R.drawable.ic_search_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.SEARCH_TYPE) }
            }
            action(R.string.history, R.drawable.ic_history_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.HISTORY_TYPE) }
            }
            action(R.string.upvoted, R.drawable.ic_upvote_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.UPVOTED_TYPE) }
            }
            action(R.string.downvoted, R.drawable.ic_downvote_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.DOWNVOTED_TYPE) }
            }
            action(R.string.hidden, R.drawable.ic_hide_read_posts_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.HIDDEN_TYPE) }
            }
            action(R.string.saved, R.drawable.ic_bookmarks_day_night_24dp) {
                finishAction { host.newPostFilterUsage(PostFilterUsage.SAVED_TYPE) }
            }
        }
    }
}
