package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class FilteredThingFABMoreOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val FAB_OPTION_FILTER = 0
        const val FAB_OPTION_HIDE_READ_POSTS = 1
    }

    fun interface FABOptionSelectionCallback {
        fun fabOptionSelected(option: Int)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? FABOptionSelectionCallback ?: return invalidSheet()
        return sheetView { FilteredThingFABMoreOptionsSheetContent(host) }
    }

    @Composable
    private fun FilteredThingFABMoreOptionsSheetContent(host: FABOptionSelectionCallback) {
        SheetList {
            action(R.string.filter_posts, R.drawable.ic_filter_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_FILTER) }
            }
            action(R.string.hide_read_posts, R.drawable.ic_hide_read_posts_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_HIDE_READ_POSTS) }
            }
        }
    }
}
