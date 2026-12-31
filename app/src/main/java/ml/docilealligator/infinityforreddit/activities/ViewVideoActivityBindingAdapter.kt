package ml.docilealligator.infinityforreddit.activities

import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.appcompat.widget.Toolbar
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.ViewCompat
import androidx.media3.common.util.UnstableApi
import app.futured.hauler.HaulerView
import app.futured.hauler.LockableNestedScrollView
import com.google.android.material.bottomappbar.BottomAppBar
import com.google.android.material.button.MaterialButton
import com.google.android.material.loadingindicator.LoadingIndicator
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.databinding.ActivityViewVideoBinding
import ml.docilealligator.infinityforreddit.databinding.ActivityViewVideoZoomableBinding

/** Both video layouts inflate the same playback controls via Media3. */
@OptIn(UnstableApi::class)
class ViewVideoActivityBindingAdapter private constructor(
    val root: CoordinatorLayout,
    val haulerView: HaulerView,
    val toolbar: Toolbar,
    val loadingIndicator: LoadingIndicator,
    val nestedScrollView: LockableNestedScrollView,
) {
    constructor(binding: ActivityViewVideoBinding) : this(
        binding.root, binding.haulerViewViewVideoActivity, binding.toolbarViewVideoActivity,
        binding.progressBarViewVideoActivity, binding.lockableNestedScrollViewViewVideoActivity,
    )

    constructor(binding: ActivityViewVideoZoomableBinding) : this(
        binding.root, binding.haulerViewViewVideoActivity, binding.toolbarViewVideoActivity,
        binding.progressBarViewVideoActivity, binding.lockableNestedScrollViewViewVideoActivity,
    )

    val playPauseButton: MaterialButton = ViewCompat.requireViewById(root, R.id.exo_play_pause_button_exo_playback_control_view)
    val forwardButton: ImageButton = ViewCompat.requireViewById(root, R.id.exo_ffwd)
    val rewindButton: ImageButton = ViewCompat.requireViewById(root, R.id.exo_rew)
    val muteButton: MaterialButton = ViewCompat.requireViewById(root, R.id.mute_exo_playback_control_view)
    val videoQualityButton: MaterialButton = ViewCompat.requireViewById(root, R.id.video_quality_exo_playback_control_view)
    val bottomAppBar: BottomAppBar = ViewCompat.requireViewById(root, R.id.bottom_navigation_exo_playback_control_view)
    val titleTextView: TextView = ViewCompat.requireViewById(root, R.id.title_text_view_exo_playback_control_view)
    val downloadButton: ImageView = ViewCompat.requireViewById(root, R.id.download_image_view_exo_playback_control_view)
    val shareButton: ImageView = ViewCompat.requireViewById(root, R.id.share_image_view_exo_playback_control_view)
    val playbackSpeedButton: ImageView = ViewCompat.requireViewById(root, R.id.playback_speed_image_view_exo_playback_control_view)
    val rotateLeftButton: ImageView = ViewCompat.requireViewById(root, R.id.rotate_left_image_view_exo_playback_control_view)
    val rotateRightButton: ImageView = ViewCompat.requireViewById(root, R.id.rotate_right_image_view_exo_playback_control_view)
}
