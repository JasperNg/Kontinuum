package ml.docilealligator.infinityforreddit.fragments

import android.Manifest
import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.github.piasy.biv.BigImageViewer
import com.github.piasy.biv.loader.ImageLoader
import com.github.piasy.biv.loader.glide.GlideImageLoader
import com.github.piasy.biv.view.BigImageView
import java.io.File
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.SetAsWallpaperCallback
import ml.docilealligator.infinityforreddit.activities.ViewImgurMediaActivity
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity
import ml.docilealligator.infinityforreddit.asynctasks.SaveBitmapImageToFile
import ml.docilealligator.infinityforreddit.asynctasks.SaveGIFToFile
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SetAsWallpaperBottomSheetFragment
import ml.docilealligator.infinityforreddit.customviews.GlideGifImageViewFactory
import ml.docilealligator.infinityforreddit.databinding.FragmentViewImgurImageBinding
import ml.docilealligator.infinityforreddit.network.ImageOkHttpClient
import ml.docilealligator.infinityforreddit.post.ImgurMedia
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.utils.MediaFileNameUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.ViewGalleryViewModel

class ViewImgurImageFragment : GalleryImageFragment() {
    companion object {
        const val EXTRA_IMGUR_IMAGES = "EII"
        const val EXTRA_INDEX = "EI"
        const val EXTRA_MEDIA_COUNT = "EMC"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val host = activity as? ViewImgurMediaActivity ?: return null
        val args = arguments ?: return null
        val media = args.getParcelable<ImgurMedia>(EXTRA_IMGUR_IMAGES) ?: return null
        (host.application as Infinity).appComponent.inject(this)
        initializeLoader(host.applicationContext)
        val binding = FragmentViewImgurImageBinding.inflate(inflater, container, false)
        with(binding) {
            host.typeface?.let { titleTextViewViewImgurImageFragment.typeface = it }
            titleTextViewViewImgurImageFragment.text = getString(
                R.string.view_imgur_media_activity_image_label, args.getInt(EXTRA_INDEX) + 1, args.getInt(EXTRA_MEDIA_COUNT)
            )
            setupImage(
                imageViewViewImgurImageFragment, progressBarViewImgurImageFragment,
                loadImageErrorLinearLayoutViewImgurImageFragment, bottomNavigationViewImgurImageFragment,
                media.link, savedState = savedInstanceState
            )
            downloadImageViewViewImgurImageFragment.setOnClickListener { download() }
            shareImageViewViewImgurImageFragment.setOnClickListener { shareImage() }
            wallpaperImageViewViewImgurImageFragment.setOnClickListener { setWallpaper() }
            rotateLeftImageViewViewImgurImageFragment.setOnClickListener { rotate(-90) }
            rotateRightImageViewViewImgurImageFragment.setOnClickListener { rotate(90) }
            setupDownloadAll(downloadAllImageViewViewImgurImageFragment)
            observeInsets(bottomNavigationViewImgurImageFragment)
        }
        return binding.root
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflateMenu(menu, inflater, R.menu.view_imgur_image_fragment)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_download_view_imgur_image_fragment -> download()
            R.id.action_share_view_imgur_image_fragment -> shareImage()
            R.id.action_set_wallpaper_view_imgur_image_fragment -> setWallpaper()
            else -> return false
        }
        return true
    }
}

/** Common album actions. Keep activity and view references local to the active page. */
abstract class GalleryMediaFragment : Fragment() {
    @field:Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    lateinit var viewGalleryViewModel: ViewGalleryViewModel
    private var requestingPermission = false
    private var scheduling: Job? = null
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        requestingPermission = false
        if (isAdded && view != null) {
            if (granted) scheduleMedia(false) else toast(R.string.no_storage_permission)
        }
    }

    protected val pageTypeface
        get() = when (val host = activity) {
            is ViewImgurMediaActivity -> host.typeface
            is ViewRedditGalleryActivity -> host.typeface
            else -> null
        }

    protected fun inflateMenu(menu: Menu, inflater: MenuInflater, resource: Int) {
        inflater.inflate(resource, menu)
        val font = pageTypeface
        for (index in 0 until menu.size()) Utils.setTitleWithCustomFontToMenuItem(font, menu.getItem(index), null)
    }

    protected fun observeInsets(target: View) {
        val host = activity ?: return
        viewGalleryViewModel = ViewModelProvider(host)[ViewGalleryViewModel::class.java]
        viewGalleryViewModel.insets.observe(viewLifecycleOwner) { insets ->
            val params = target.layoutParams as? ViewGroup.MarginLayoutParams ?: return@observe
            params.bottomMargin = insets.bottom
            params.marginStart = insets.left
            params.marginEnd = insets.right
            target.layoutParams = params
        }
    }

    protected fun setupDownloadAll(button: View) {
        button.visibility = View.VISIBLE
        val host = activity as? ViewImgurMediaActivity
        if (host != null) {
            button.contentDescription = getString(
                if (host.isImageHostAlbum) R.string.action_download_all_album_media
                else R.string.action_download_all_imgur_album_media
            )
        }
        button.setOnClickListener {
            when (val current = activity) {
                is ViewImgurMediaActivity -> current.downloadAllImgurAlbumMedia()
                is ViewRedditGalleryActivity -> current.downloadAllGalleryMedia()
            }
        }
    }

    protected fun setChromeHidden(hidden: Boolean, layoutBehindBars: Boolean = true) {
        val host = activity ?: return
        val layout = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        host.window.decorView.systemUiVisibility = when {
            hidden -> layout or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_IMMERSIVE
            layoutBehindBars -> layout
            else -> 0
        }
        when (host) {
            is ViewImgurMediaActivity -> host.isActionBarHidden = hidden
            is ViewRedditGalleryActivity -> host.isActionBarHidden = hidden
        }
    }

    protected fun toast(message: Int) {
        if (isAdded && view != null) context?.let { Toast.makeText(it, message, Toast.LENGTH_SHORT).show() }
    }

    protected fun download() {
        val host = activity ?: return
        if (requestingPermission || view == null) return
        val write = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT in 23..28 && ContextCompat.checkSelfPermission(host, write) != PackageManager.PERMISSION_GRANTED) {
            requestingPermission = true
            permission.launch(write)
        } else {
            scheduleMedia(false)
        }
    }

    protected fun imgurItem(args: Bundle): ImgurMedia? = args.getParcelable(
        if (this is ViewImgurVideoFragment) ViewImgurVideoFragment.EXTRA_IMGUR_VIDEO else ViewImgurImageFragment.EXTRA_IMGUR_IMAGES
    )

    // Sharing a video uses the service's cache path and needs no storage permission or folder.
    protected fun scheduleMedia(share: Boolean) {
        val host = activity ?: return
        val args = arguments ?: return
        if (view == null || scheduling?.isActive == true) return
        val app = host.applicationContext
        val post = (host as? ViewRedditGalleryActivity)?.post
        val imgur = if (host is ViewImgurMediaActivity) imgurItem(args) else null
        val index = args.getInt(ViewRedditGalleryImageOrGifFragment.EXTRA_INDEX)
        if (imgur == null && post?.gallery?.getOrNull(index) == null) {
            toast(R.string.downloading_media_failed_cannot_download_media)
            return
        }
        val nsfw = args.getBoolean(
            if (imgur != null) ViewImgurMediaActivity.EXTRA_IS_NSFW else ViewRedditGalleryImageOrGifFragment.EXTRA_IS_NSFW
        )
        val subreddit = args.getString(ViewImgurMediaActivity.EXTRA_SUBREDDIT_NAME)
        val title = args.getString(ViewImgurMediaActivity.EXTRA_POST_TITLE_KEY)
        val video = this is GalleryVideoFragment
        if (share) toast(R.string.preparing_video_for_sharing)
        scheduling = viewLifecycleOwner.lifecycleScope.launch {
            val message = try {
                withContext(Dispatchers.IO) {
                    if (!share && !hasLocation(app, nsfw, video)) return@withContext R.string.download_location_not_set
                    val job = when {
                        imgur != null -> DownloadMediaService.constructJobInfo(app, 5_000_000L, imgur, subreddit, nsfw, title, share)
                        post != null -> DownloadMediaService.constructJobInfo(app, 5_000_000L, post, index, share)
                        else -> return@withContext R.string.downloading_media_failed_cannot_download_media
                    }
                    val scheduler = app.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                    when {
                        scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS -> R.string.downloading_media_failed_cannot_download_media
                        share -> null
                        else -> R.string.download_started
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                R.string.downloading_media_failed_cannot_download_media
            }
            message?.let(::toast)
        }
    }

    private fun hasLocation(app: Context, nsfw: Boolean, video: Boolean): Boolean {
        val key = when {
            nsfw && mSharedPreferences.getBoolean(Prefs.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER, false) -> Prefs.NSFW_DOWNLOAD_LOCATION
            video -> Prefs.VIDEO_DOWNLOAD_LOCATION
            else -> Prefs.IMAGE_DOWNLOAD_LOCATION
        }
        if (!mSharedPreferences.getString(key, null).isNullOrEmpty()) return true
        // Older installs may have saved the image location in a different preference file.
        return key == Prefs.IMAGE_DOWNLOAD_LOCATION &&
            listOf(Prefs.SHARED_PREFERENCES_FILE, "ml.docilealligator.infinityforreddit_preferences").any {
                !app.getSharedPreferences(it, Context.MODE_PRIVATE).getString(key, null).isNullOrEmpty()
            }
    }
}

abstract class GalleryImageFragment : GalleryMediaFragment() {
    @field:Inject lateinit var mExecutor: Executor
    private var imageView: BigImageView? = null
    private var bar: View? = null
    private var caption: View? = null
    private var imageUrl = ""
    private var fallback: String? = null
    private var gif = false
    private var rotation = 0
    private var sharing: Job? = null

    protected fun initializeLoader(app: Context) {
        // Install the shared HTTP client before inflation so Glide keeps the app's proxy settings.
        BigImageViewer.initialize(GlideImageLoader.with(app, ImageOkHttpClient.get(app)))
        setHasOptionsMenu(true)
    }

    protected fun setupImage(
        image: BigImageView, progress: View, error: View, bottomBar: View, url: String,
        fallbackUrl: String? = null, isGif: Boolean = false, captionLayout: View? = null, savedState: Bundle?
    ) {
        imageView = image
        bar = bottomBar
        caption = captionLayout
        imageUrl = url
        fallback = fallbackUrl?.takeIf { it.isNotEmpty() && it != url }
        gif = isGif
        rotation = savedState?.getInt(ROTATION_STATE) ?: rotation
        val threshold = Prefs.getInt(mSharedPreferences, Prefs.POST_FEED_MAX_RESOLUTION, "5000000")
        image.setImageViewFactory(GlideGifImageViewFactory(SaveMemoryCenterInisdeDownsampleStrategy(threshold)))

        fun active() = isAdded && imageView === image
        fun load(useFallback: Boolean) {
            if (!active()) return
            progress.visibility = View.VISIBLE
            error.visibility = View.GONE
            image.showImage(Uri.parse(if (useFallback) fallback ?: url else url))
        }
        fun failed() {
            if (!active()) return
            progress.visibility = View.GONE
            error.visibility = View.VISIBLE
        }

        var retried = false
        // BigImageView cancels unfinished loads on detach, even if the pager retains this view.
        image.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            private var interrupted = false

            override fun onViewDetachedFromWindow(v: View) {
                interrupted = progress.visibility == View.VISIBLE
            }

            override fun onViewAttachedToWindow(v: View) {
                if (interrupted && active()) load(retried)
                interrupted = false
            }
        })
        image.setImageLoaderCallback(object : ImageLoader.Callback {
            override fun onCacheHit(imageType: Int, image: File) = Unit
            override fun onCacheMiss(imageType: Int, image: File) = Unit
            override fun onStart() = Unit
            override fun onProgress(progress: Int) = Unit
            override fun onFinish() = Unit
            override fun onFail(error: Exception) = failed()

            override fun onSuccess(file: File) {
                if (!active()) return
                progress.visibility = View.GONE
                val tiles = image.ssiv
                if (tiles == null) {
                    applyRotation()
                    return
                }
                tiles.setOnImageEventListener(object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                    override fun onImageLoaded() {
                        if (!active() || image.ssiv !== tiles) return
                        tiles.setMinimumDpi(80)
                        tiles.setDoubleTapZoomDpi(240)
                        tiles.setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_FIXED)
                        tiles.isQuickScaleEnabled = true
                        applyRotation()
                    }

                    override fun onImageLoadError(e: Exception) {
                        if (!active() || image.ssiv !== tiles) return
                        if (!retried && fallback != null) {
                            retried = true
                            image.cancel()
                            load(true)
                        } else failed()
                    }
                })
            }
        })
        image.setOnClickListener { if (active()) showBars(barsHidden()) }
        error.setOnClickListener {
            retried = false
            load(false)
        }
        load(false)
        if (isGif) applyRotation()
    }

    private fun barsHidden() = when (val host = activity) {
        is ViewImgurMediaActivity -> host.isActionBarHidden
        is ViewRedditGalleryActivity -> host.isActionBarHidden
        else -> false
    }

    protected fun showBars(visible: Boolean) {
        if (!isAdded || imageView == null) return
        setChromeHidden(!visible, activity is ViewImgurMediaActivity)
        val visibility = if (visible) View.VISIBLE else View.GONE
        bar?.visibility = visibility
        caption?.visibility = visibility
    }

    override fun onResume() {
        super.onResume()
        showBars(!barsHidden())
    }

    protected fun rotate(delta: Int) {
        rotation = (rotation + delta + 360) % 360
        applyRotation()
    }

    private fun applyRotation() {
        val image = imageView ?: return
        val tiles = image.ssiv
        if (gif || tiles == null) {
            image.rotation = rotation.toFloat()
        } else {
            // A rotation before decode lands on the widget. Move it to the tiles exactly once.
            image.rotation = 0f
            if (tiles.orientation != rotation) tiles.orientation = rotation
            tiles.resetScaleAndCenter()
        }
    }

    protected fun shareImage() {
        val host = activity ?: return
        val args = arguments ?: return
        if (view == null || sharing?.isActive == true) return
        val app = host.applicationContext
        val animated = gif
        val url = if (animated) imageUrl else fallback ?: imageUrl
        val post = (host as? ViewRedditGalleryActivity)?.post
        val index = args.getInt(ViewRedditGalleryImageOrGifFragment.EXTRA_INDEX)
        val imgur = if (host is ViewImgurMediaActivity) imgurItem(args) else null
        val title = args.getString(ViewImgurMediaActivity.EXTRA_POST_TITLE_KEY)
        val gallery = args.getParcelable<Post.Gallery>(ViewRedditGalleryImageOrGifFragment.EXTRA_REDDIT_GALLERY_MEDIA)
        toast(if (animated) R.string.save_gif_first else R.string.save_image_first)
        sharing = viewLifecycleOwner.lifecycleScope.launch {
            val uri = try {
                withContext(Dispatchers.IO) {
                    val dir = Utils.getCacheDir(app) ?: return@withContext null
                    val name = when {
                        imgur != null -> MediaFileNameUtils.getDownloadFileName(imgur, title)
                        post != null -> MediaFileNameUtils.getDownloadFileName(post, index)
                        gallery != null -> gallery.fileName
                        else -> return@withContext null
                    }
                    val glide = Glide.with(app)
                    // Hold the Glide resource until compression finishes, even during cancellation.
                    val file = if (animated) {
                        val target = glide.asGif().load(url).submit()
                        try {
                            SaveGIFToFile.saveGifToFile(runInterruptible { target.get() }, dir.path, name)
                        } finally {
                            glide.clear(target)
                        }
                    } else {
                        val target = glide.asBitmap().load(url).submit()
                        try {
                            SaveBitmapImageToFile.saveBitmapImageToFile(runInterruptible { target.get() }, dir.path, name)
                        } finally {
                            glide.clear(target)
                        }
                    }
                    file?.let { FileProvider.getUriForFile(app, BuildConfig.APPLICATION_ID + ".provider", it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (!isAdded || view == null || host.isFinishing || host.isDestroyed) return@launch
            if (uri == null) {
                toast(if (animated) R.string.cannot_save_gif else R.string.cannot_save_image)
                return@launch
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_STREAM, uri)
                type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, getString(R.string.share)))
        }
    }

    protected fun setWallpaper() {
        val host = activity ?: return
        if (gif || view == null || host.supportFragmentManager.isStateSaved) return
        val position = when (host) {
            is ViewImgurMediaActivity -> host.currentPagePosition
            is ViewRedditGalleryActivity -> host.currentPagePosition
            else -> return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            SetAsWallpaperBottomSheetFragment().apply {
                arguments = bundleOf(SetAsWallpaperBottomSheetFragment.EXTRA_VIEW_PAGER_POSITION to position)
                show(host.supportFragmentManager, null)
            }
        } else {
            (host as? SetAsWallpaperCallback)?.setToBoth(position)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(ROTATION_STATE, rotation)
    }

    override fun onDestroyView() {
        val image = imageView
        imageView = null
        bar = null
        caption = null
        sharing?.cancel()
        sharing = null
        image?.setImageLoaderCallback(null)
        image?.ssiv?.setOnImageEventListener(null)
        image?.cancel()
        (image?.mainView as? ImageView)?.let { Glide.with(it.context.applicationContext).clear(it) }
        image?.ssiv?.recycle()
        super.onDestroyView()
    }

    private companion object {
        const val ROTATION_STATE = "RS"
    }
}
