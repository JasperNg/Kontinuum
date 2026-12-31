package ml.docilealligator.infinityforreddit.activities

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.IntentCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentStatePagerAdapter
import androidx.fragment.app.FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withStarted
import app.futured.hauler.DragDirection
import app.futured.hauler.HaulerView
import app.futured.hauler.OnDragDismissedListener
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SetAsWallpaperCallback
import ml.docilealligator.infinityforreddit.WallpaperSetter
import ml.docilealligator.infinityforreddit.databinding.ActivityViewRedditGalleryBinding
import ml.docilealligator.infinityforreddit.events.FinishViewMediaActivityEvent
import ml.docilealligator.infinityforreddit.font.ContentFontFamily
import ml.docilealligator.infinityforreddit.font.ContentFontStyle
import ml.docilealligator.infinityforreddit.font.FontFamily
import ml.docilealligator.infinityforreddit.font.FontStyle
import ml.docilealligator.infinityforreddit.font.TitleFontFamily
import ml.docilealligator.infinityforreddit.font.TitleFontStyle
import ml.docilealligator.infinityforreddit.fragments.ViewRedditGalleryImageOrGifFragment
import ml.docilealligator.infinityforreddit.fragments.ViewRedditGalleryVideoFragment
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.ViewGalleryViewModel
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class ViewRedditGalleryActivity : AppCompatActivity(), SetAsWallpaperCallback, CustomFontReceiver,
    Restorable, ResumeLaunchExtras {

    companion object {
        const val EXTRA_POST = "EP"
        const val EXTRA_POST_JSON = "EPJ"
        const val EXTRA_GALLERY_ITEM_INDEX = "EGII"
        private const val STATE_RESUME_PAGE = "RP"
    }

    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @field:Inject lateinit var executor: Executor
    @JvmField var typeface: Typeface? = null
    var isActionBarHidden = false
    var post: Post? = null
        private set
    private lateinit var binding: ActivityViewRedditGalleryBinding
    private var resumePage = -1
    val currentPagePosition: Int get() = binding.viewPagerViewRedditGalleryActivity.currentItem

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as Infinity).appComponent.inject(this)
        applyMediaTheme(sharedPreferences, followTheme = true)
        binding = ActivityViewRedditGalleryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        setupGalleryWindow(
            binding.root, binding.toolbarViewRedditGalleryActivity,
            binding.haulerViewViewRedditGalleryActivity, sharedPreferences,
        )
        if (savedInstanceState == null) ResumeState.claim(this)?.let(::restoreResumeState)
        val launchedPost = launchedPost()
        if (launchedPost != null) {
            showGallery(launchedPost, savedInstanceState == null)
            return
        }

        // Replay stores the entire post so sharing and downloading retain their filenames.
        val json = intent.getStringExtra(EXTRA_POST_JSON) ?: return finish()
        lifecycleScope.launch {
            val restored = withContext(Dispatchers.Default) {
                try {
                    Gson().fromJson(json, Post::class.java)
                } catch (_: JsonSyntaxException) {
                    null
                }
            }
            lifecycle.withStarted {
                if (!isFinishing) showGallery(restored, savedInstanceState == null)
            }
        }
    }

    private fun showGallery(value: Post?, freshLaunch: Boolean) {
        if (value == null || value.gallery.isNullOrEmpty()) return finish()
        post = value
        val gallery = value.gallery
        binding.viewPagerViewRedditGalleryActivity.apply {
            adapter = object : FragmentStatePagerAdapter(
                supportFragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT,
            ) {
                override fun getCount() = gallery.size

                override fun getItem(position: Int): Fragment {
                    val media = gallery[position]
                    return if (media.mediaType == Post.Gallery.TYPE_VIDEO) {
                        ViewRedditGalleryVideoFragment().apply {
                            arguments = bundleOf(
                                ViewRedditGalleryVideoFragment.EXTRA_REDDIT_GALLERY_VIDEO to media,
                                ViewRedditGalleryVideoFragment.EXTRA_SUBREDDIT_NAME to value.subredditName,
                                ViewRedditGalleryVideoFragment.EXTRA_INDEX to position,
                                ViewRedditGalleryVideoFragment.EXTRA_MEDIA_COUNT to gallery.size,
                                ViewRedditGalleryVideoFragment.EXTRA_IS_NSFW to value.isNSFW,
                            )
                        }
                    } else {
                        ViewRedditGalleryImageOrGifFragment().apply {
                            arguments = bundleOf(
                                ViewRedditGalleryImageOrGifFragment.EXTRA_REDDIT_GALLERY_MEDIA to media,
                                ViewRedditGalleryImageOrGifFragment.EXTRA_SUBREDDIT_NAME to value.subredditName,
                                ViewRedditGalleryImageOrGifFragment.EXTRA_INDEX to position,
                                ViewRedditGalleryImageOrGifFragment.EXTRA_MEDIA_COUNT to gallery.size,
                                ViewRedditGalleryImageOrGifFragment.EXTRA_IS_NSFW to value.isNSFW,
                            )
                        }
                    }
                }
            }
            offscreenPageLimit = 3
            if (freshLaunch) {
                val tapped = intent.getIntExtra(EXTRA_GALLERY_ITEM_INDEX, 0)
                val page = if (tapped == 0 && resumePage in gallery.indices) resumePage else tapped
                setCurrentItem(page, false)
            }
        }
    }

    override fun saveResumeState(out: Bundle) {
        if (post != null) out.putInt(STATE_RESUME_PAGE, currentPagePosition)
    }

    override fun restoreResumeState(state: Bundle) {
        resumePage = state.getInt(STATE_RESUME_PAGE, -1)
    }

    // ResumeState can call both methods before onCreate and on its background executor.
    private fun launchedPost() = IntentCompat.getParcelableExtra(intent, EXTRA_POST, Post::class.java)

    override fun resumeIdentity(): String? = launchedPost()?.id

    override fun resumeLaunchExtras(): Bundle? {
        val extras = intent.extras ?: return null
        val launched = launchedPost() ?: return extras
        return Bundle(extras).apply {
            remove(EXTRA_POST)
            putString(EXTRA_POST_JSON, Gson().toJson(launched))
            // The page the user left on supersedes the one they originally tapped.
            remove(EXTRA_GALLERY_ITEM_INDEX)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_reddit_gallery_activity, menu)
        menu.applyMediaFont(typeface)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_download_all_gallery_media_view_reddit_gallery_activity -> downloadAllGalleryMedia()
            else -> return false
        }
        return true
    }

    fun downloadAllGalleryMedia() {
        val current = post ?: return
        scheduleMediaJob {
            val ready = current.gallery.all {
                val key = when (it.mediaType) {
                    Post.Gallery.TYPE_VIDEO -> Prefs.VIDEO_DOWNLOAD_LOCATION
                    Post.Gallery.TYPE_GIF -> Prefs.GIF_DOWNLOAD_LOCATION
                    else -> Prefs.IMAGE_DOWNLOAD_LOCATION
                }
                sharedPreferences.hasMediaLocation(current.isNSFW, key)
            }
            if (!ready) return@scheduleMediaJob null
            DownloadMediaService.constructGalleryDownloadAllMediaJobInfo(
                applicationContext, 5_000_000L * current.gallery.size, current,
            )
        }
    }

    private fun setWallpaper(index: Int, target: Int) {
        val url = post?.gallery?.getOrNull(index)?.url ?: return
        setMediaWallpaper(executor, url, target)
    }

    override fun setToHomeScreen(viewPagerPosition: Int) = setWallpaper(viewPagerPosition, WallpaperSetter.HOME_SCREEN)
    override fun setToLockScreen(viewPagerPosition: Int) = setWallpaper(viewPagerPosition, WallpaperSetter.LOCK_SCREEN)
    override fun setToBoth(viewPagerPosition: Int) = setWallpaper(viewPagerPosition, WallpaperSetter.BOTH_SCREENS)

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        this.typeface = typeface
    }

    @Subscribe
    fun onFinishViewMediaActivityEvent(e: FinishViewMediaActivityEvent) = finish()

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}

internal fun AppCompatActivity.setupGalleryWindow(
    root: View, toolbar: View, hauler: HaulerView, prefs: SharedPreferences,
) {
    toolbar.visibility = View.GONE
    val model = ViewModelProvider(this)[ViewGalleryViewModel::class.java]
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
        val bars = Utils.getInsets(insets, false, false)
        toolbar.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = bars.top }
        model.setInsets(bars)
        WindowInsetsCompat.CONSUMED
    }
    if (prefs.getBoolean(Prefs.SWIPE_VERTICALLY_TO_GO_BACK_FROM_MEDIA, true)) {
        enableMediaDismiss(hauler)
    } else {
        hauler.setDragEnabled(false)
    }
}

internal fun AppCompatActivity.enableMediaDismiss(hauler: HaulerView, onDismiss: () -> Unit = {}) {
    hauler.setOnDragDismissedListener(object : OnDragDismissedListener {
        override fun onDismissed(dragDirection: DragDirection) {
            onDismiss()
            finish()
            overridePendingTransition(0, if (dragDirection == DragDirection.UP) R.anim.slide_out_up else R.anim.slide_out_down)
        }
    })
}

// Media activities are self-themed. All six font overlays must precede view inflation.
internal fun AppCompatActivity.applyMediaTheme(
    prefs: SharedPreferences, followTheme: Boolean = false, edgeToEdge: Boolean = true,
) {
    if (edgeToEdge) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        }
    }
    val mode = if (followTheme) Prefs.getInt(prefs, Prefs.THEME_KEY, Prefs.THEME_FOLLOW_SYSTEM) else 0
    if (followTheme) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                0 -> AppCompatDelegate.MODE_NIGHT_NO
                1 -> AppCompatDelegate.MODE_NIGHT_YES
                else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                } else {
                    AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY
                }
            },
        )
    }
    val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val style = when {
        mode == 0 || (mode != 1 && night == Configuration.UI_MODE_NIGHT_NO) -> R.style.Theme_Normal
        prefs.getBoolean(Prefs.AMOLED_DARK_KEY, false) -> R.style.Theme_Normal_AmoledDark
        else -> R.style.Theme_Normal_NormalDark
    }
    theme.applyStyle(style, true)
    theme.applyStyle(prefs.mediaFont(Prefs.FONT_SIZE_KEY, FontStyle.Normal).resId, true)
    theme.applyStyle(prefs.mediaFont(Prefs.TITLE_FONT_SIZE_KEY, TitleFontStyle.Normal).resId, true)
    theme.applyStyle(prefs.mediaFont(Prefs.CONTENT_FONT_SIZE_KEY, ContentFontStyle.Normal).resId, true)
    theme.applyStyle(prefs.mediaFont(Prefs.FONT_FAMILY_KEY, FontFamily.Default).resId, true)
    theme.applyStyle(prefs.mediaFont(Prefs.TITLE_FONT_FAMILY_KEY, TitleFontFamily.Default).resId, true)
    theme.applyStyle(prefs.mediaFont(Prefs.CONTENT_FONT_FAMILY_KEY, ContentFontFamily.Default).resId, true)
}

private inline fun <reified T : Enum<T>> SharedPreferences.mediaFont(key: String, fallback: T): T {
    val name = getString(key, null) ?: return fallback
    return enumValues<T>().firstOrNull { it.name == name } ?: fallback
}

internal fun Menu.applyMediaFont(typeface: Typeface?) {
    for (index in 0 until size()) Utils.setTitleWithCustomFontToMenuItem(typeface, getItem(index), null)
}

internal fun SharedPreferences.hasMediaLocation(nsfw: Boolean, key: String): Boolean {
    val separate = nsfw && getBoolean(Prefs.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER, false)
    return !getString(if (separate) Prefs.NSFW_DOWNLOAD_LOCATION else key, null).isNullOrBlank()
}

// Building gallery extras can involve substantial serialization. Keep it off the UI thread
// along with the scheduler call. A null job means a required download location is missing.
internal fun AppCompatActivity.scheduleMediaJob(share: Boolean = false, buildJob: () -> JobInfo?) =
    lifecycleScope.launch {
        val message = try {
            withContext(Dispatchers.IO) {
                val job = buildJob() ?: return@withContext R.string.download_location_not_set
                val scheduler = applicationContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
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
        if (message != null && !isFinishing) Toast.makeText(this@scheduleMediaJob, message, Toast.LENGTH_SHORT).show()
    }

internal fun AppCompatActivity.setMediaWallpaper(executor: Executor, url: String, target: Int) {
    WallpaperSetter.set(executor, Handler(Looper.getMainLooper()), url, target, this, object : WallpaperSetter.SetWallpaperListener {
        override fun success() = showMessage(R.string.wallpaper_set)
        override fun failed() = showMessage(R.string.error_set_wallpaper)

        private fun showMessage(message: Int) {
            if (!isFinishing && !isDestroyed) Toast.makeText(this@setMediaWallpaper, message, Toast.LENGTH_SHORT).show()
        }
    })
}
