package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback

class SearchPostSortTypeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_CURRENT_SORT_TYPE = "ECST"

        @JvmStatic
        fun getNewInstance(currentSortType: SortType?) =
            SearchPostSortTypeBottomSheetFragment().apply {
                arguments = Bundle().apply { putString(EXTRA_CURRENT_SORT_TYPE, currentSortType?.type?.fullName) }
            }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SortTypeSelectionCallback ?: return invalidSheet()
        val current = arguments?.getString(EXTRA_CURRENT_SORT_TYPE)
        return sheetView { SearchPostSortTypeSheetContent(host, current) }
    }

    @Composable
    private fun SearchPostSortTypeSheetContent(host: SortTypeSelectionCallback, current: String?) {
        SheetList {
            sortOption(R.string.sort_relevance, SortType.Type.RELEVANCE, current) {
                finishAction { host.sortTypeSelected(SortType.Type.RELEVANCE.name) }
            }
            sortOption(R.string.sort_hot, SortType.Type.HOT, current) {
                finishAction { host.sortTypeSelected(SortType.Type.HOT.name) }
            }
            sortOption(R.string.sort_top, SortType.Type.TOP, current) {
                finishAction { host.sortTypeSelected(SortType.Type.TOP.name) }
            }
            sortOption(R.string.sort_new, SortType.Type.NEW, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.NEW)) }
            }
            sortOption(R.string.sort_comments, SortType.Type.COMMENTS, current) {
                finishAction { host.sortTypeSelected(SortType.Type.COMMENTS.name) }
            }
        }
    }
}
