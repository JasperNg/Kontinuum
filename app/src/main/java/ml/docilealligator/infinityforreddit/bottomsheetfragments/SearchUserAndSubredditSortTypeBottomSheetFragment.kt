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

class SearchUserAndSubredditSortTypeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_FRAGMENT_POSITION = "EFP"
        const val EXTRA_CURRENT_SORT_TYPE = "ECST"

        @JvmStatic
        fun getNewInstance(fragmentPosition: Int, currentSortType: SortType?) =
            SearchUserAndSubredditSortTypeBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putInt(EXTRA_FRAGMENT_POSITION, fragmentPosition)
                    putString(EXTRA_CURRENT_SORT_TYPE, currentSortType?.type?.fullName)
                }
            }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SortTypeSelectionCallback ?: return invalidSheet()
        val current = arguments?.getString(EXTRA_CURRENT_SORT_TYPE)
        val position = arguments?.getInt(EXTRA_FRAGMENT_POSITION, -1) ?: -1
        if (position < 0) return invalidSheet()
        return sheetView { SearchUserAndSubredditSortTypeSheetContent(host, current, position) }
    }

    @Composable
    private fun SearchUserAndSubredditSortTypeSheetContent(host: SortTypeSelectionCallback, current: String?, position: Int) {
        SheetList {
            sortOption(R.string.sort_relevance, SortType.Type.RELEVANCE, current) {
                finishAction { host.searchUserAndSubredditSortTypeSelected(SortType(SortType.Type.RELEVANCE), position) }
            }
            sortOption(R.string.sort_activity, SortType.Type.ACTIVITY, current) {
                finishAction { host.searchUserAndSubredditSortTypeSelected(SortType(SortType.Type.ACTIVITY), position) }
            }
        }
    }
}
