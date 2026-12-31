package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.PostGalleryActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class SetRedditGalleryItemCaptionAndUrlBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_POSITION = "EP"
        const val EXTRA_CAPTION = "EC"
        const val EXTRA_URL = "EU"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? PostGalleryActivity ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val position = args.getInt(EXTRA_POSITION, -1)
        if (position < 0) return invalidSheet()
        return sheetView {
            SetRedditGalleryItemCaptionAndUrlSheetContent(
                args.getString(EXTRA_CAPTION).orEmpty(),
                args.getString(EXTRA_URL).orEmpty(),
            ) { caption, url ->
                finishAction { host.setCaptionAndUrl(position, caption, url) }
            }
        }
    }

    @Composable
    private fun SetRedditGalleryItemCaptionAndUrlSheetContent(
        initialCaption: String,
        initialUrl: String,
        onSave: (String, String) -> Unit,
    ) {
        var caption by rememberSaveable { mutableStateOf(initialCaption) }
        var url by rememberSaveable { mutableStateOf(initialUrl) }
        SheetList {
            item(key = "form", contentType = "form") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        caption, { caption = it.take(180) }, Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.reddit_gallery_item_caption_hint)) },
                    )
                    OutlinedTextField(
                        url, { url = it }, Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.reddit_gallery_item_url_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true,
                    )
                    Button({ onSave(caption, url) }, Modifier.align(Alignment.End)) { Text(stringResource(R.string.ok)) }
                }
            }
        }
    }
}
