package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class FABMoreOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_ANONYMOUS_MODE = "EAM"
        const val FAB_OPTION_SUBMIT_POST = 0
        const val FAB_OPTION_REFRESH = 1
        const val FAB_OPTION_CHANGE_SORT_TYPE = 2
        const val FAB_OPTION_CHANGE_POST_LAYOUT = 3
        const val FAB_OPTION_SEARCH = 4
        const val FAB_OPTION_GO_TO_SUBREDDIT = 5
        const val FAB_OPTION_GO_TO_USER = 6
        const val FAB_HIDE_READ_POSTS = 7
        const val FAB_FILTER_POSTS = 8
        const val FAB_GO_TO_TOP = 9
    }

    fun interface FABOptionSelectionCallback {
        fun fabOptionSelected(option: Int)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? FABOptionSelectionCallback ?: return invalidSheet()
        val anonymous = arguments?.getBoolean(EXTRA_ANONYMOUS_MODE) == true
        return sheetView { FABMoreOptionsSheetContent(host, anonymous) }
    }

    @Composable
    private fun FABMoreOptionsSheetContent(host: FABOptionSelectionCallback, anonymous: Boolean) {
        SheetList {
            if (!anonymous) {
                action(R.string.submit_post, R.drawable.ic_submit_post_day_night_24dp) {
                    finishAction { host.fabOptionSelected(FAB_OPTION_SUBMIT_POST) }
                }
            }
            action(R.string.refresh, R.drawable.ic_refresh_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_REFRESH) }
            }
            action(R.string.change_sort_type, R.drawable.ic_sort_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_CHANGE_SORT_TYPE) }
            }
            action(R.string.change_post_layout, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_CHANGE_POST_LAYOUT) }
            }
            action(R.string.search, R.drawable.ic_search_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_SEARCH) }
            }
            action(R.string.go_to_subreddit, R.drawable.ic_subreddit_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_GO_TO_SUBREDDIT) }
            }
            action(R.string.go_to_user, R.drawable.ic_user_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_OPTION_GO_TO_USER) }
            }
            if (!anonymous) {
                action(R.string.hide_read_posts, R.drawable.ic_hide_read_posts_day_night_24dp) {
                    finishAction { host.fabOptionSelected(FAB_HIDE_READ_POSTS) }
                }
            }
            action(R.string.filter_posts, R.drawable.ic_filter_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_FILTER_POSTS) }
            }
            action(R.string.go_to_top, R.drawable.ic_keyboard_double_arrow_up_day_night_24dp) {
                finishAction { host.fabOptionSelected(FAB_GO_TO_TOP) }
            }
        }
    }
}
