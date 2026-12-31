package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.core.os.BundleCompat
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback

class PostCommentSortTypeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_CURRENT_SORT_TYPE = "ECST"

        @JvmStatic
        fun getNewInstance(currentSortType: SortType.Type?) =
            PostCommentSortTypeBottomSheetFragment().apply {
                arguments = Bundle().apply { putSerializable(EXTRA_CURRENT_SORT_TYPE, currentSortType) }
            }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SortTypeSelectionCallback ?: return invalidSheet()
        val current = arguments?.let {
            BundleCompat.getSerializable(it, EXTRA_CURRENT_SORT_TYPE, SortType.Type::class.java)?.fullName
        }
        return sheetView { PostCommentSortTypeSheetContent(host, current) }
    }

    @Composable
    private fun PostCommentSortTypeSheetContent(host: SortTypeSelectionCallback, current: String?) {
        SheetList {
            sortOption(R.string.sort_best, SortType.Type.CONFIDENCE, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.CONFIDENCE)) }
            }
            sortOption(R.string.sort_top, SortType.Type.TOP, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.TOP)) }
            }
            sortOption(R.string.sort_new, SortType.Type.NEW, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.NEW)) }
            }
            sortOption(R.string.sort_controversial, SortType.Type.CONTROVERSIAL, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.CONTROVERSIAL)) }
            }
            sortOption(R.string.sort_old, SortType.Type.OLD, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.OLD)) }
            }
            sortOption(R.string.sort_random, SortType.Type.RANDOM, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.RANDOM)) }
            }
            sortOption(R.string.sort_qa, SortType.Type.QA, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.QA)) }
            }
            sortOption(R.string.sort_live, SortType.Type.LIVE, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.LIVE)) }
            }
        }
    }
}
