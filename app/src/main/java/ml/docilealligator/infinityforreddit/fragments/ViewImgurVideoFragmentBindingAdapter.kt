package ml.docilealligator.infinityforreddit.fragments

import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.media3.ui.PlayerView
import com.google.android.material.bottomappbar.BottomAppBar
import com.google.android.material.button.MaterialButton
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.databinding.FragmentViewImgurVideoBinding

/** Both players inflate the same custom Media3 controller layout. */
abstract class GalleryVideoControls(view: View, val playerView: PlayerView) {
    abstract val root: View
    val controller: LinearLayout = view.findViewById(R.id.linear_layout_exo_playback_control_view)
    val muteButton: MaterialButton = view.findViewById(R.id.mute_exo_playback_control_view)
    val bottomAppBar: BottomAppBar = view.findViewById(R.id.bottom_navigation_exo_playback_control_view)
    val titleTextView: TextView = view.findViewById(R.id.title_text_view_exo_playback_control_view)
    val downloadButton: ImageView = view.findViewById(R.id.download_image_view_exo_playback_control_view)
    val shareButton: ImageView = view.findViewById(R.id.share_image_view_exo_playback_control_view)
    val playbackSpeedButton: ImageView = view.findViewById(R.id.playback_speed_image_view_exo_playback_control_view)
    val rotateLeftButton: ImageView = view.findViewById(R.id.rotate_left_image_view_exo_playback_control_view)
    val rotateRightButton: ImageView = view.findViewById(R.id.rotate_right_image_view_exo_playback_control_view)
    val downloadAllButton: ImageView = view.findViewById(R.id.download_all_image_view_exo_playback_control_view)
}

internal class ViewImgurVideoFragmentBindingAdapter(binding: FragmentViewImgurVideoBinding) :
    GalleryVideoControls(binding.root, binding.root) {
    override val root: PlayerView = binding.root
}
