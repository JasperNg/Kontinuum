package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.PostGalleryActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class SelectOrCaptureImageBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? PostGalleryActivity ?: return invalidSheet()
        return sheetView { SelectOrCaptureImageSheetContent(host) }
    }

    @Composable
    private fun SelectOrCaptureImageSheetContent(host: PostGalleryActivity) {
        SheetList {
            action(R.string.select_image, R.drawable.ic_select_photo_day_night_24dp) {
                finishAction { host.selectImage() }
            }
            action(R.string.capture, R.drawable.ic_add_a_photo_day_night_24dp) {
                finishAction { host.captureImage() }
            }
        }
    }
}
