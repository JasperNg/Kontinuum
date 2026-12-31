package ml.docilealligator.infinityforreddit.activities

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.text.HtmlCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.github.piasy.biv.BigImageViewer
import com.github.piasy.biv.loader.ImageLoader
import com.github.piasy.biv.loader.glide.GlideImageLoader
import java.io.File
import java.util.Locale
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
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.SetAsWallpaperCallback
import ml.docilealligator.infinityforreddit.WallpaperSetter
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SetAsWallpaperBottomSheetFragment
import ml.docilealligator.infinityforreddit.customviews.GlideGifImageViewFactory
import ml.docilealligator.infinityforreddit.customviews.slidr.Slidr
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrConfig
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrPosition
import ml.docilealligator.infinityforreddit.databinding.ActivityViewImageOrGifBinding
import ml.docilealligator.infinityforreddit.events.FinishViewMediaActivityEvent
import ml.docilealligator.infinityforreddit.network.ImageOkHttpClient
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.utils.MediaFileNameUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class ViewImageOrGifActivity : AppCompatActivity(), SetAsWallpaperCallback, CustomFontReceiver, Restorable {
    companion object {
        private const val STATE_RESUME_ROTATION = "RRO"
        const val EXTRA_IMAGE_URL_KEY = "EIUK"
        const val EXTRA_GIF_URL_KEY = "EGUK"
        const val EXTRA_FILE_NAME_KEY = "EFNK"
        const val EXTRA_SUBREDDIT_OR_USERNAME_KEY = "ESOUK"
        const val EXTRA_POST_TITLE_KEY = "EPTK"
        const val EXTRA_POST_ID_KEY = "EPIK"
        const val EXTRA_COMMENT_ID_KEY = "ECIK"
        const val EXTRA_IS_NSFW = "EIN"
        private const val STATE_ROTATION = "currentRotation"
    }

    @field:Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @field:Inject lateinit var mExecutor: Executor
    private lateinit var binding: ActivityViewImageOrGifBinding
    private lateinit var glide: RequestManager
    private val image get() = binding.imageViewViewImageOrGifActivity
    private val animatedView get() = binding.apngImageViewViewImageOrGifActivity
    private var imageUrl: String? = null
    private var isGif = false
    private var isApng = false
    private val animated get() = isGif || isApng
    private var typeface: Typeface? = null
    private var currentRotation = 0
    private var sharing: Job? = null
    private var downloading: Job? = null
    private var requestingPermission = false
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        requestingPermission = false
        if (granted) download() else Toast.makeText(this, R.string.no_storage_permission, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as Infinity).appComponent.inject(this)
        applyMediaTheme(mSharedPreferences, edgeToEdge = false)
        val app = applicationContext
        BigImageViewer.initialize(GlideImageLoader.with(app, ImageOkHttpClient.get(app)))
        binding = ActivityViewImageOrGifBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        glide = Glide.with(this)
        supportActionBar?.hide()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (mSharedPreferences.getBoolean(Prefs.SWIPE_VERTICALLY_TO_GO_BACK_FROM_MEDIA, true)) {
            Slidr.attach(this, SlidrConfig.Builder().position(SlidrPosition.VERTICAL).distanceThreshold(0.125f).build())
            // An opaque slidable panel avoids rendering artifacts during a drag.
            findViewById<View>(R.id.slidable_panel)?.setBackgroundColor(Color.BLACK)
        }

        if (savedInstanceState == null) {
            ResumeState.claim(this)?.let(::restoreResumeState)
        } else {
            currentRotation = savedInstanceState.getInt(STATE_ROTATION)
        }
        val gif = intent.getStringExtra(EXTRA_GIF_URL_KEY)?.takeIf { it.isNotBlank() }
        imageUrl = gif ?: intent.getStringExtra(EXTRA_IMAGE_URL_KEY)?.takeIf { it.isNotBlank() }
        isGif = gif != null
        val url = imageUrl.orEmpty().lowercase(Locale.US)
        val name = intent.getStringExtra(EXTRA_FILE_NAME_KEY).orEmpty().lowercase(Locale.US)
        isApng = url.endsWith(".apng") || ".apng?" in url || ".apng&" in url || "-icon." in name || "avatar" in name

        val postTitle = intent.getStringExtra(EXTRA_POST_TITLE_KEY)
        with(binding) {
            if (postTitle.isNullOrEmpty()) {
                titleTextViewViewImageOrGifActivity.visibility = View.GONE
            } else {
                titleTextViewViewImageOrGifActivity.text = HtmlCompat.fromHtml(
                    "<font color=\"#FFFFFF\"><small>$postTitle</small></font>",
                    HtmlCompat.FROM_HTML_MODE_LEGACY,
                )
            }
            bottomNavigationViewImageOrGifActivity.visibility = View.VISIBLE
            downloadImageViewViewImageOrGifActivity.setOnClickListener { requestDownload() }
            shareImageViewViewImageOrGifActivity.setOnClickListener { share() }
            wallpaperImageViewViewImageOrGifActivity.setOnClickListener { chooseWallpaper() }
            rotateLeftImageViewViewImageOrGifActivity.setOnClickListener { rotate(-90) }
            rotateRightImageViewViewImageOrGifActivity.setOnClickListener { rotate(90) }
            loadImageErrorLinearLayoutViewImageOrGifActivity.setOnClickListener { loadImage() }
        }
        image.setOnClickListener { toggleControls() }
        animatedView.setOnClickListener { toggleControls() }
        if (!isApng) setupBigImage()
        loadImage()
    }

    private fun toggleControls() {
        val bar = binding.bottomNavigationViewImageOrGifActivity
        val show = bar.visibility != View.VISIBLE
        bar.visibility = if (show) View.VISIBLE else View.GONE
        showMediaSystemBars(show)
    }

    private fun setupBigImage() {
        val threshold = Prefs.getInt(mSharedPreferences, Prefs.POST_FEED_MAX_RESOLUTION, "5000000")
        image.setImageViewFactory(GlideGifImageViewFactory(SaveMemoryCenterInisdeDownsampleStrategy(threshold)))
        image.setImageLoaderCallback(object : ImageLoader.Callback {
            override fun onCacheHit(imageType: Int, image: File) = Unit
            override fun onCacheMiss(imageType: Int, image: File) = Unit
            override fun onStart() = Unit
            override fun onProgress(progress: Int) = Unit
            override fun onFinish() = Unit
            override fun onFail(error: Exception) = showLoadError()

            override fun onSuccess(file: File) {
                if (isFinishing || isDestroyed) return
                binding.progressBarViewImageOrGifActivity.visibility = View.GONE
                val tiles = image.ssiv ?: return applyRotation()
                tiles.setOnImageEventListener(object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                    override fun onImageLoaded() {
                        if (isDestroyed || image.ssiv !== tiles) return
                        tiles.setMinimumDpi(80)
                        tiles.setDoubleTapZoomDpi(240)
                        tiles.setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_FIXED)
                        tiles.isQuickScaleEnabled = true
                        applyRotation()
                    }

                    override fun onImageLoadError(e: Exception) {
                        if (image.ssiv === tiles) showLoadError()
                    }
                })
            }
        })
    }

    private fun loadImage() {
        val url = imageUrl ?: return showLoadError()
        binding.progressBarViewImageOrGifActivity.visibility = View.VISIBLE
        binding.loadImageErrorLinearLayoutViewImageOrGifActivity.visibility = View.GONE
        if (!isApng) {
            image.showImage(Uri.parse(url))
            return
        }
        image.visibility = View.GONE
        animatedView.visibility = View.VISIBLE
        applyRotation()
        if (mSharedPreferences.getBoolean(Prefs.DISABLE_PROFILE_AVATAR_ANIMATION, false)) {
            glide.asBitmap().load(url).listener(avatarListener()).into(animatedView)
        } else {
            glide.load(url).listener(avatarListener()).into(animatedView)
        }
    }

    private fun <T : Any> avatarListener() = object : RequestListener<T> {
        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<T>, isFirstResource: Boolean): Boolean {
            showLoadError()
            return false
        }

        override fun onResourceReady(
            resource: T, model: Any, target: Target<T>?, dataSource: DataSource, isFirstResource: Boolean,
        ): Boolean {
            binding.progressBarViewImageOrGifActivity.visibility = View.GONE
            return false
        }
    }

    private fun showLoadError() {
        if (isDestroyed || isFinishing) return
        binding.progressBarViewImageOrGifActivity.visibility = View.GONE
        binding.loadImageErrorLinearLayoutViewImageOrGifActivity.visibility = View.VISIBLE
    }

    private fun rotate(delta: Int) {
        currentRotation = (currentRotation + delta + 360) % 360
        applyRotation()
    }

    private fun applyRotation() {
        val tiles = image.ssiv
        when {
            isApng -> animatedView.rotation = currentRotation.toFloat()
            isGif || tiles == null -> image.rotation = currentRotation.toFloat()
            else -> {
                // A tap during decode may already have rotated the outer view.
                image.rotation = 0f
                if (tiles.orientation != currentRotation) tiles.orientation = currentRotation
                tiles.resetScaleAndCenter()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_image_or_gif_activity, menu)
        menu.applyMediaFont(typeface)
        menu.findItem(R.id.action_set_wallpaper_view_image_or_gif_activity)?.isVisible = !animated
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_download_view_image_or_gif_activity -> requestDownload()
            R.id.action_share_view_image_or_gif_activity -> share()
            R.id.action_set_wallpaper_view_image_or_gif_activity -> chooseWallpaper()
            else -> return false
        }
        return true
    }

    private fun requestDownload() {
        if (requestingPermission || downloading?.isActive == true || imageUrl == null) return
        val write = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT in 23..28 && ContextCompat.checkSelfPermission(this, write) != PackageManager.PERMISSION_GRANTED) {
            requestingPermission = true
            permission.launch(write)
        } else {
            download()
        }
    }

    private fun download() {
        val url = imageUrl ?: return
        val nsfw = intent.getBooleanExtra(EXTRA_IS_NSFW, false)
        val subreddit = intent.getStringExtra(EXTRA_SUBREDDIT_OR_USERNAME_KEY)
        downloading = scheduleMediaJob {
            val key = if (animated) Prefs.GIF_DOWNLOAD_LOCATION else Prefs.IMAGE_DOWNLOAD_LOCATION
            if (!mSharedPreferences.hasMediaLocation(nsfw, key)) return@scheduleMediaJob null
            val extras = PersistableBundle().apply {
                putString(DownloadMediaService.EXTRA_URL, url)
                putInt(
                    DownloadMediaService.EXTRA_MEDIA_TYPE,
                    if (animated) DownloadMediaService.EXTRA_MEDIA_TYPE_GIF else DownloadMediaService.EXTRA_MEDIA_TYPE_IMAGE,
                )
                putString(DownloadMediaService.EXTRA_SUBREDDIT_NAME, subreddit)
                putInt(DownloadMediaService.EXTRA_IS_NSFW, if (nsfw) 1 else 0)
                putString(DownloadMediaService.EXTRA_FILE_NAME, buildDownloadFileName())
            }
            DownloadMediaService.constructJobInfo(applicationContext, 5_000_000L, extras)
        }
    }

    private fun buildDownloadFileName() = MediaFileNameUtils.getViewedImageFileName(
        intent.getStringExtra(EXTRA_POST_TITLE_KEY), intent.getStringExtra(EXTRA_POST_ID_KEY),
        intent.getStringExtra(EXTRA_COMMENT_ID_KEY), imageUrl, isGif, isApng,
    )

    private fun share() {
        val url = imageUrl ?: return
        if (sharing?.isActive == true) return
        val app = applicationContext
        Toast.makeText(this, if (animated) R.string.save_gif_first else R.string.save_image_first, Toast.LENGTH_SHORT).show()
        sharing = lifecycleScope.launch {
            var error = if (animated) R.string.cannot_save_gif else R.string.cannot_save_image
            val uri = try {
                withContext(Dispatchers.IO) {
                    val dir = Utils.getCacheDir(app) ?: run {
                        error = R.string.cannot_get_storage
                        return@withContext null
                    }
                    // Copy the encoded file to preserve animation without decoding a full-size bitmap.
                    val manager = Glide.with(app)
                    val target = manager.downloadOnly().load(url).submit()
                    try {
                        val source = runInterruptible { target.get() }
                        val file = File(dir, buildDownloadFileName())
                        if (source.canonicalFile != file.canonicalFile) {
                            runInterruptible { source.copyTo(file, overwrite = true) }
                        }
                        FileProvider.getUriForFile(app, BuildConfig.APPLICATION_ID + ".provider", file)
                    } finally {
                        manager.clear(target)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            lifecycle.withResumed {
                if (isFinishing) return@withResumed
                if (uri == null) {
                    Toast.makeText(this@ViewImageOrGifActivity, error, Toast.LENGTH_SHORT).show()
                } else {
                    shareMediaFile(uri, if (isGif && !isApng) "image/gif" else "image/*")
                }
            }
        }
    }

    private fun chooseWallpaper() {
        if (animated || imageUrl == null || supportFragmentManager.isStateSaved) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            SetAsWallpaperBottomSheetFragment().show(supportFragmentManager, null)
        } else {
            setToBoth(-1)
        }
    }

    private fun setWallpaperTarget(target: Int) {
        imageUrl?.let { setMediaWallpaper(mExecutor, it, target) }
    }

    override fun setToHomeScreen(viewPagerPosition: Int) = setWallpaperTarget(WallpaperSetter.HOME_SCREEN)
    override fun setToLockScreen(viewPagerPosition: Int) = setWallpaperTarget(WallpaperSetter.LOCK_SCREEN)
    override fun setToBoth(viewPagerPosition: Int) = setWallpaperTarget(WallpaperSetter.BOTH_SCREENS)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_ROTATION, currentRotation)
    }

    override fun saveResumeState(out: Bundle) {
        if (currentRotation != 0) out.putInt(STATE_RESUME_ROTATION, currentRotation)
    }

    override fun restoreResumeState(state: Bundle) {
        currentRotation = state.getInt(STATE_RESUME_ROTATION)
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        this.typeface = typeface
    }

    @Subscribe
    fun onFinishViewMediaActivityEvent(e: FinishViewMediaActivityEvent) = finish()

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        image.setImageLoaderCallback(null)
        image.ssiv?.setOnImageEventListener(null)
        image.cancel()
        (image.mainView as? ImageView)?.let { glide.clear(it) }
        image.ssiv?.recycle()
        glide.clear(animatedView)
        super.onDestroy()
    }
}

internal fun AppCompatActivity.showMediaSystemBars(show: Boolean) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    val bars = WindowInsetsCompat.Type.systemBars()
    if (show) controller.show(bars) else controller.hide(bars)
}

internal fun AppCompatActivity.shareMediaFile(uri: Uri, mimeType: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_STREAM, uri)
        type = mimeType
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, getString(R.string.share)))
}
