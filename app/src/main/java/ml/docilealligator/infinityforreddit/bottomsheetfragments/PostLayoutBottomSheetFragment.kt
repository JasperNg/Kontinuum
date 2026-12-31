package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class PostLayoutBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    fun interface PostLayoutSelectionCallback {
        fun postLayoutSelected(postLayout: Int)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? PostLayoutSelectionCallback ?: return invalidSheet()
        return sheetView { PostLayoutSheetContent(host) }
    }

    @Composable
    private fun PostLayoutSheetContent(host: PostLayoutSelectionCallback) {
        SheetList {
            action(R.string.post_layout_card, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_CARD) }
            }
            action(R.string.post_layout_card_2, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_CARD_2) }
            }
            action(R.string.post_layout_card_3, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_CARD_3) }
            }
            action(R.string.post_layout_compact, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_COMPACT) }
            }
            action(R.string.post_layout_compact_2, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_COMPACT_2) }
            }
            action(R.string.post_layout_gallery, R.drawable.ic_post_layout_day_night_24dp) {
                finishAction { host.postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_GALLERY) }
            }
        }
    }
}
