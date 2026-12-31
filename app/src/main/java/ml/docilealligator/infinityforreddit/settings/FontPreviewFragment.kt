package ml.docilealligator.infinityforreddit.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen

class FontPreviewFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return settingsView { FontPreviewScreen() }
    }
}

private val fontSamples = listOf(
    "Balsamiq Sans" to R.font.balsamiq_sans,
    "Balsamiq Sans Bold" to R.font.balsamiq_sans_bold_version,
    "Noto Sans" to R.font.noto_sans,
    "Noto Sans Bold" to R.font.noto_sans_bold_version,
    "Harmonia Sans" to R.font.harmonia_sans,
    "Harmonia Sans Bold" to R.font.harmonia_sans_bold,
    "Roboto Condensed" to R.font.roboto_condensed,
    "Roboto Condensed Bold" to R.font.roboto_condensed_bold_version,
    "Inter" to R.font.inter,
    "Inter Bold" to R.font.inter_bold,
    "Manrope" to R.font.manrope,
    "Manrope Bold" to R.font.manrope_bold,
    "Sriracha" to R.font.sriracha_regular,
    "Atkinson Hyperlegible" to R.font.atkinson_hyperlegible,
    "Atkinson Hyperlegible Bold" to R.font.atkinson_hyperlegible_bold_version,
)

@Composable
fun FontPreviewScreen(modifier: Modifier = Modifier) {
    val padding = Modifier.padding(start = 72.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
    PreferenceScreen(modifier) {
        item(key = "default", contentType = "sample") {
            Text(stringResource(R.string.default_font_font_preview), padding, fontFamily = FontFamily.Default)
        }
        items(fontSamples, key = { it.second }, contentType = { "sample" }) { (label, font) ->
            Text(label, padding, fontFamily = remember(font) { FontFamily(Font(font)) })
        }
    }
}
