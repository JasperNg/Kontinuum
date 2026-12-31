package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import kotlin.math.roundToInt
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.fragments.ViewImgurVideoFragment
import ml.docilealligator.infinityforreddit.fragments.ViewRedditGalleryVideoFragment

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackSpeedBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_PLAYBACK_SPEED = "EPS"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val speed = arguments?.getInt(EXTRA_PLAYBACK_SPEED, 100) ?: 100
        return sheetView { PlaybackSpeedSheetContent(speed) }
    }

    @Composable
    private fun PlaybackSpeedSheetContent(initial: Int) {
        var speed by rememberSaveable { mutableIntStateOf((initial / 25f).roundToInt().coerceIn(1, 8) * 25) }
        val title = stringResource(R.string.action_playback_speed)
        val normal = stringResource(R.string.normal)
        fun label(value: Int) = if (value == 100) normal else "${(value / 100f).toString().removeSuffix(".0")}x"
        SheetList {
            heading(title)
            item(key = "speed", contentType = "slider") {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(label(speed), style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = speed.toFloat(),
                        onValueChange = { speed = (it / 25).roundToInt() * 25 },
                        valueRange = 25f..200f,
                        steps = 6,
                        modifier = Modifier.semantics {
                            contentDescription = title
                            stateDescription = label(speed)
                        },
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (preset in 25..200 step 25) {
                            FilterChip(
                                selected = preset == speed,
                                onClick = { finishAction { setPlaybackSpeed(preset) } },
                                label = { Text(label(preset)) },
                            )
                        }
                    }
                    Button(onClick = { finishAction { setPlaybackSpeed(speed) } }, Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }

    private fun setPlaybackSpeed(speed: Int) {
        when (val host = activity as? ViewVideoActivity ?: parentFragment) {
            is ViewVideoActivity -> host.setPlaybackSpeed(speed)
            is ViewImgurVideoFragment -> host.setPlaybackSpeed(speed)
            is ViewRedditGalleryVideoFragment -> host.setPlaybackSpeed(speed)
        }
    }
}
