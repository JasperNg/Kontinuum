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

class SortTimeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_SORT_TYPE = "EST"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SortTypeSelectionCallback ?: return invalidSheet()
        val name = arguments?.getString(EXTRA_SORT_TYPE) ?: return invalidSheet()
        val type = SortType.Type.entries.firstOrNull { it.name == name } ?: return invalidSheet()
        return sheetView { SortTimeSheetContent(host, type) }
    }

    @Composable
    private fun SortTimeSheetContent(host: SortTypeSelectionCallback, type: SortType.Type) {
        SheetList {
            action(R.string.sort_time_hour, R.drawable.ic_access_time_day_night_24dp) {
                finishAction { host.sortTypeSelected(SortType(type, SortType.Time.HOUR)) }
            }
            action(R.string.sort_time_day, R.drawable.ic_access_time_day_night_24dp) {
                finishAction { host.sortTypeSelected(SortType(type, SortType.Time.DAY)) }
            }
            action(R.string.sort_time_week, R.drawable.ic_access_time_day_night_24dp) {
                finishAction { host.sortTypeSelected(SortType(type, SortType.Time.WEEK)) }
            }
            action(R.string.sort_time_month, R.drawable.ic_access_time_day_night_24dp) {
                finishAction { host.sortTypeSelected(SortType(type, SortType.Time.MONTH)) }
            }
            action(R.string.sort_time_year, R.drawable.ic_access_time_day_night_24dp) {
                finishAction { host.sortTypeSelected(SortType(type, SortType.Time.YEAR)) }
            }
            action(R.string.sort_time_all_time, R.drawable.ic_access_time_day_night_24dp) {
                finishAction { host.sortTypeSelected(SortType(type, SortType.Time.ALL)) }
            }
        }
    }
}
