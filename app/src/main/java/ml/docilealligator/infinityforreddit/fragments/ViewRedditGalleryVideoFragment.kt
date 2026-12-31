package ml.docilealligator.infinityforreddit.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity
import ml.docilealligator.infinityforreddit.databinding.FragmentViewRedditGalleryVideoBinding
import ml.docilealligator.infinityforreddit.post.Post

@OptIn(UnstableApi::class)
class ViewRedditGalleryVideoFragment : GalleryVideoFragment() {
    companion object {
        const val EXTRA_REDDIT_GALLERY_VIDEO = "EIV"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_INDEX = "EI"
        const val EXTRA_MEDIA_COUNT = "EMC"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val host = activity as? ViewRedditGalleryActivity ?: return null
        val args = arguments ?: return null
        val url = args.getParcelable<Post.Gallery>(EXTRA_REDDIT_GALLERY_VIDEO)?.url ?: return null
        (host.application as Infinity).appComponent.inject(this)
        val controls = ViewRedditGalleryVideoFragmentBindingAdapter(
            FragmentViewRedditGalleryVideoBinding.inflate(inflater, container, false)
        )
        controls.titleTextView.text = getString(
            R.string.view_reddit_gallery_activity_video_label, args.getInt(EXTRA_INDEX) + 1, args.getInt(EXTRA_MEDIA_COUNT)
        )
        setupVideo(controls, url, savedInstanceState)
        return controls.root
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflateMenu(menu, inflater, R.menu.view_reddit_gallery_video_fragment)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_download_view_reddit_gallery_video_fragment -> download()
            R.id.action_playback_speed_view_reddit_gallery_video_fragment -> changePlaybackSpeed()
            else -> return false
        }
        return true
    }
}
