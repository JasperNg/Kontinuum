package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CommentFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class CommentFilterOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_COMMENT_FILTER = "ECF"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? CommentFilterPreferenceActivity ?: return invalidSheet()
        val filter = arguments.parcel<CommentFilter>(EXTRA_COMMENT_FILTER) ?: return invalidSheet()
        return sheetView { CommentFilterOptionsSheetContent(host, filter) }
    }

    @Composable
    private fun CommentFilterOptionsSheetContent(host: CommentFilterPreferenceActivity, filter: CommentFilter) {
        SheetList {
            action(R.string.edit, R.drawable.ic_edit_day_night_24dp) {
                finishAction { host.editCommentFilter(filter) }
            }
            action(R.string.apply_to, R.drawable.ic_apply_to_day_night_24dp) {
                finishAction { host.applyCommentFilterTo(filter) }
            }
            action(R.string.delete, R.drawable.ic_delete_day_night_24dp, destructive = true) {
                finishAction { host.deleteCommentFilter(filter) }
            }
        }
    }
}
