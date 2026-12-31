package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.giphy.sdk.ui.views.GiphyDialogFragment
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class GiphyGifInfoBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View = sheetView {
        GiphyGifInfoSheetContent()
    }

    @OptIn(ExperimentalGlideComposeApi::class)
    @Composable
    private fun GiphyGifInfoSheetContent() {
        SheetList {
            item(key = "giphy", contentType = "info") {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    GlideImage(R.drawable.powered_by_giphy, "Powered by GIPHY", Modifier.fillMaxWidth().height(64.dp))
                    Text(stringResource(R.string.select_giphy_gif_explanation), Modifier.padding(vertical = 16.dp))
                    Button(onClick = {
                        finishAction {
                            GiphyDialogFragment.newInstance().show(requireActivity().supportFragmentManager, "giphy_dialog")
                        }
                    }) { Text(stringResource(R.string.select_giphy_gif)) }
                }
            }
        }
    }
}
