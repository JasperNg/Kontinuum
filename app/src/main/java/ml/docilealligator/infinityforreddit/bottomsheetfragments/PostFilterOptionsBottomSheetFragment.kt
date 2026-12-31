package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.PostFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.postfilter.PostFilter

class PostFilterOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_POST_FILTER = "EPF"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? PostFilterPreferenceActivity ?: return invalidSheet()
        val filter = arguments.parcel<PostFilter>(EXTRA_POST_FILTER) ?: return invalidSheet()
        return sheetView { PostFilterOptionsSheetContent(host, filter) }
    }

    @Composable
    private fun PostFilterOptionsSheetContent(host: PostFilterPreferenceActivity, filter: PostFilter) {
        SheetList {
            action(R.string.edit, R.drawable.ic_edit_day_night_24dp) {
                finishAction { host.editPostFilter(filter) }
            }
            action(R.string.delete, R.drawable.ic_delete_day_night_24dp, destructive = true) {
                finishAction { host.deletePostFilter(filter) }
            }
        }
    }
}
