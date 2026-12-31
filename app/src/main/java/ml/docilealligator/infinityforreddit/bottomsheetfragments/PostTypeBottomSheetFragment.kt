package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class PostTypeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val TYPE_TEXT = 0
        const val TYPE_LINK = 1
        const val TYPE_IMAGE = 2
        const val TYPE_VIDEO = 3
        const val TYPE_GALLERY = 4
        const val TYPE_POLL = 5
    }

    fun interface PostTypeSelectionCallback {
        fun postTypeSelected(postType: Int)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? PostTypeSelectionCallback ?: return invalidSheet()
        return sheetView { PostTypeSheetContent(host) }
    }

    @Composable
    private fun PostTypeSheetContent(host: PostTypeSelectionCallback) {
        SheetList {
            action(R.string.bottom_sheet_post_text, R.drawable.ic_text_day_night_24dp) {
                finishAction { host.postTypeSelected(TYPE_TEXT) }
            }
            action(R.string.bottom_sheet_post_link, R.drawable.ic_link_day_night_24dp) {
                finishAction { host.postTypeSelected(TYPE_LINK) }
            }
            action(R.string.bottom_sheet_post_video, R.drawable.ic_video_day_night_24dp) {
                finishAction { host.postTypeSelected(TYPE_VIDEO) }
            }
            action(R.string.bottom_sheet_post_image, R.drawable.ic_image_day_night_24dp) {
                finishAction { host.postTypeSelected(TYPE_IMAGE) }
            }
            action(R.string.bottom_sheet_post_gallery, R.drawable.ic_gallery_day_night_24dp) {
                finishAction { host.postTypeSelected(TYPE_GALLERY) }
            }
            action(R.string.bottom_sheet_post_poll, R.drawable.ic_poll_day_night_24dp) {
                finishAction { host.postTypeSelected(TYPE_POLL) }
            }
        }
    }
}
