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

class CommentFilterUsageOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_COMMENT_FILTER_USAGE = "ECFU"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? CommentFilterUsageListingActivity ?: return invalidSheet()
        val filter = arguments.parcel<CommentFilterUsage>(EXTRA_COMMENT_FILTER_USAGE) ?: return invalidSheet()
        return sheetView { CommentFilterUsageOptionsSheetContent(host, filter) }
    }

    @Composable
    private fun CommentFilterUsageOptionsSheetContent(host: CommentFilterUsageListingActivity, filter: CommentFilterUsage) {
        SheetList {
            action(R.string.edit, R.drawable.ic_edit_day_night_24dp) {
                finishAction { host.editCommentFilterUsage(filter) }
            }
            action(R.string.delete, R.drawable.ic_delete_day_night_24dp, destructive = true) {
                finishAction { host.deleteCommentFilterUsage(filter) }
            }
        }
    }
}
