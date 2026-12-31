package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.UploadImageEnabledActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.ui.components.KontinuumSheetActionItem

class UploadedImagesBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_UPLOADED_IMAGES = "EUI"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? UploadImageEnabledActivity ?: return invalidSheet()
        val images = arguments.parcels<UploadedImage>(EXTRA_UPLOADED_IMAGES) ?: return invalidSheet()
        return sheetView { UploadedImagesSheetContent(host, images) }
    }

    @Composable
    private fun UploadedImagesSheetContent(host: UploadImageEnabledActivity, images: List<UploadedImage>) {
        SheetList {
            heading(getString(R.string.uploaded_images))
            item(key = "explanation", contentType = "info") {
                Text(stringResource(R.string.uploaded_images_explanation), Modifier.padding(horizontal = 20.dp))
            }
            action(R.string.capture, R.drawable.ic_add_a_photo_day_night_24dp) { finishAction { host.captureImage() } }
            action(R.string.select_image, R.drawable.ic_select_photo_day_night_24dp) { finishAction { host.uploadImage() } }
            itemsIndexed(images, key = { i, image -> "$i-${image.imageUrlOrKey}" }, contentType = { _, _ -> "image" }) { _, image ->
                KontinuumSheetActionItem(image.imageName, R.drawable.ic_image_day_night_24dp, subtitle = image.imageUrlOrKey) {
                    finishAction { host.insertImageUrl(image) }
                }
            }
        }
    }
}
