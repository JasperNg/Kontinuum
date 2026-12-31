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

class SortTypeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_NO_BEST_TYPE = "ENBT"
        const val EXTRA_CURRENT_SORT_TYPE = "ECST"

        @JvmStatic
        fun getNewInstance(isNoBestType: Boolean, currentSortType: SortType?) =
            SortTypeBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putBoolean(EXTRA_NO_BEST_TYPE, isNoBestType)
                    putString(EXTRA_CURRENT_SORT_TYPE, currentSortType?.type?.fullName)
                }
            }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SortTypeSelectionCallback ?: return invalidSheet()
        val current = arguments?.getString(EXTRA_CURRENT_SORT_TYPE)
        val hideBest = arguments?.getBoolean(EXTRA_NO_BEST_TYPE) == true
        return sheetView { SortTypeSheetContent(host, current, hideBest) }
    }

    @Composable
    private fun SortTypeSheetContent(host: SortTypeSelectionCallback, current: String?, hideBest: Boolean) {
        SheetList {
            if (!hideBest) {
                sortOption(R.string.sort_best, SortType.Type.BEST, current) {
                    finishAction { host.sortTypeSelected(SortType(SortType.Type.BEST)) }
                }
            }
            sortOption(R.string.sort_hot, SortType.Type.HOT, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.HOT)) }
            }
            sortOption(R.string.sort_new, SortType.Type.NEW, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.NEW)) }
            }
            sortOption(R.string.sort_rising, SortType.Type.RISING, current) {
                finishAction { host.sortTypeSelected(SortType(SortType.Type.RISING)) }
            }
            sortOption(R.string.sort_top, SortType.Type.TOP, current) {
                finishAction { host.sortTypeSelected(SortType.Type.TOP.name) }
            }
            sortOption(R.string.sort_controversial, SortType.Type.CONTROVERSIAL, current) {
                finishAction { host.sortTypeSelected(SortType.Type.CONTROVERSIAL.name) }
            }
        }
    }
}
