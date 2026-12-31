package ml.docilealligator.infinityforreddit.fragments

import android.widget.RelativeLayout
import ml.docilealligator.infinityforreddit.databinding.FragmentViewRedditGalleryVideoBinding

internal class ViewRedditGalleryVideoFragmentBindingAdapter(binding: FragmentViewRedditGalleryVideoBinding) :
    GalleryVideoControls(binding.root, binding.playerViewViewRedditGalleryVideoFragment) {
    override val root: RelativeLayout = binding.root
}
