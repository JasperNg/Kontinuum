package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CommentFilterUsageListingActivity
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class NewCommentFilterUsageBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? CommentFilterUsageListingActivity ?: return invalidSheet()
        return sheetView { NewCommentFilterUsageSheetContent(host) }
    }

    @Composable
    private fun NewCommentFilterUsageSheetContent(host: CommentFilterUsageListingActivity) {
        SheetList {
            action(R.string.subreddit, R.drawable.ic_subreddit_day_night_24dp) {
                finishAction { host.newCommentFilterUsage(CommentFilterUsage.SUBREDDIT_TYPE) }
            }
        }
    }
}
