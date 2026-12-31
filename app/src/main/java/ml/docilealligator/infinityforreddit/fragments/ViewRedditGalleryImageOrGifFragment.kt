package ml.docilealligator.infinityforreddit.fragments

import android.graphics.Color
import android.os.Bundle
import android.text.util.Linkify
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import me.saket.bettermovementmethod.BetterLinkMovementMethod
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CopyTextBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.databinding.FragmentViewRedditGalleryImageOrGifBinding
import ml.docilealligator.infinityforreddit.post.Post

class ViewRedditGalleryImageOrGifFragment : GalleryImageFragment() {
    companion object {
        const val EXTRA_REDDIT_GALLERY_MEDIA = "ERGM"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_INDEX = "EI"
        const val EXTRA_MEDIA_COUNT = "EMC"
        const val EXTRA_IS_NSFW = "EIN"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val host = activity as? ViewRedditGalleryActivity ?: return null
        val args = arguments ?: return null
        val media = args.getParcelable<Post.Gallery>(EXTRA_REDDIT_GALLERY_MEDIA) ?: return null
        (host.application as Infinity).appComponent.inject(this)
        initializeLoader(host.applicationContext)
        val binding = FragmentViewRedditGalleryImageOrGifBinding.inflate(inflater, container, false)
        val gif = media.mediaType == Post.Gallery.TYPE_GIF
        with(binding) {
            host.typeface?.let {
                titleTextViewViewRedditGalleryImageOrGifFragment.typeface = it
                captionTextViewViewRedditGalleryImageOrGifFragment.typeface = it
                captionUrlTextViewViewRedditGalleryImageOrGifFragment.typeface = it
            }
            titleTextViewViewRedditGalleryImageOrGifFragment.text = getString(
                if (gif) R.string.view_reddit_gallery_activity_gif_label else R.string.view_reddit_gallery_activity_image_label,
                args.getInt(EXTRA_INDEX) + 1, args.getInt(EXTRA_MEDIA_COUNT)
            )
            setupImage(
                imageViewViewRedditGalleryImageOrGifFragment, progressBarViewRedditGalleryImageOrGifFragment,
                loadImageErrorLinearLayoutViewRedditGalleryImageOrGifFragment, bottomAppBarMenuViewRedditGalleryImageOrGifFragment,
                media.url, media.fallbackUrl.takeIf { media.hasFallback() }, gif, setupCaption(binding, media), savedInstanceState
            )
            downloadImageViewViewRedditGalleryImageOrGifFragment.setOnClickListener { download() }
            shareImageViewViewRedditGalleryImageOrGifFragment.setOnClickListener { shareImage() }
            wallpaperImageViewViewRedditGalleryImageOrGifFragment.setOnClickListener { setWallpaper() }
            rotateLeftImageViewViewRedditGalleryImageOrGifFragment.setOnClickListener { rotate(-90) }
            rotateRightImageViewViewRedditGalleryImageOrGifFragment.setOnClickListener { rotate(90) }
            setupDownloadAll(downloadAllImageViewViewRedditGalleryImageOrGifFragment)
            observeInsets(bottomNavigationViewRedditGalleryImageOrGifFragment)
        }
        return binding.root
    }

    private fun setupCaption(binding: FragmentViewRedditGalleryImageOrGifBinding, media: Post.Gallery): View? {
        val layout = binding.captionLayoutViewRedditGalleryImageOrGifFragment
        val caption = media.caption
        val url = media.captionUrl
        if (caption.isEmpty() && url.isEmpty()) {
            layout.visibility = View.GONE
            return null
        }
        fun activeHost() = activity?.takeIf {
            view === binding.root && !it.isDestroyed && !it.isFinishing && !it.supportFragmentManager.isStateSaved
        }
        layout.setOnClickListener { showBars(false) }
        if (caption.isNotEmpty()) {
            binding.captionTextViewViewRedditGalleryImageOrGifFragment.apply {
                visibility = View.VISIBLE
                text = caption
                setOnClickListener { showBars(false) }
                setOnLongClickListener {
                    val host = activeHost()
                    if (host != null && selectionStart == -1 && selectionEnd == -1) {
                        CopyTextBottomSheetFragment.show(host.supportFragmentManager, caption, null)
                    }
                    true
                }
            }
        }
        if (url.isNotEmpty()) {
            binding.captionUrlTextViewViewRedditGalleryImageOrGifFragment.apply {
                text = url.substringAfter("://").ifEmpty { url }
                visibility = View.VISIBLE
                highlightColor = Color.TRANSPARENT
                BetterLinkMovementMethod.linkify(Linkify.WEB_URLS, this).setOnLinkLongClickListener { _, _ ->
                    activeHost()?.let { UrlMenuBottomSheetFragment.newInstance(url).show(it.supportFragmentManager, null) }
                    true
                }
            }
        }
        return layout
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflateMenu(menu, inflater, R.menu.view_reddit_gallery_image_or_gif_fragment)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_download_view_reddit_gallery_image_or_gif_fragment -> download()
            R.id.action_share_view_reddit_gallery_image_or_gif_fragment -> shareImage()
            R.id.action_set_wallpaper_view_reddit_gallery_image_or_gif_fragment -> setWallpaper()
            else -> return false
        }
        return true
    }
}
