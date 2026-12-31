package ml.docilealligator.infinityforreddit.activities

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Typeface
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentStatePagerAdapter
import androidx.fragment.app.FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withStarted
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SetAsWallpaperCallback
import ml.docilealligator.infinityforreddit.WallpaperSetter
import ml.docilealligator.infinityforreddit.apis.ImgurAPI
import ml.docilealligator.infinityforreddit.databinding.ActivityViewImgurMediaBinding
import ml.docilealligator.infinityforreddit.fragments.ViewImgurImageFragment
import ml.docilealligator.infinityforreddit.fragments.ViewImgurVideoFragment
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia
import ml.docilealligator.infinityforreddit.post.ImgurMedia
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import okhttp3.OkHttpClient
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

class ViewImgurMediaActivity : AppCompatActivity(), SetAsWallpaperCallback, CustomFontReceiver, Restorable {
    companion object {
        private const val STATE_RESUME_PAGE = "RP"
        const val EXTRA_IMGUR_TYPE = "EIT"
        const val EXTRA_IMGUR_ID = "EII"
        const val EXTRA_IMAGE_HOST = "EIH_VIMA"
        const val EXTRA_IMAGE_HOST_PAGE_URL = "EIHPU_VIMA"
        const val EXTRA_SUBREDDIT_NAME = "ESN_VIMA"
        const val EXTRA_POST_TITLE_KEY = "ET_VIMA"
        const val EXTRA_IS_NSFW = "EIN_VIMA"
        const val IMGUR_TYPE_GALLERY = 0
        const val IMGUR_TYPE_ALBUM = 1
        const val IMGUR_TYPE_IMAGE = 2
        private const val IMGUR_IMAGES_STATE = "IIS"

        @JvmStatic
        fun newImageHostAlbumIntent(context: Context, post: Post): Intent? {
            val host = post.imageHost ?: return null
            val url = post.url?.takeIf { it.isNotBlank() } ?: return null
            return Intent(context, ViewImgurMediaActivity::class.java)
                .putExtra(EXTRA_IMAGE_HOST, host.name)
                .putExtra(EXTRA_IMAGE_HOST_PAGE_URL, url)
                .putExtra(EXTRA_SUBREDDIT_NAME, post.subredditName)
                .putExtra(EXTRA_POST_TITLE_KEY, post.title)
                .putExtra(EXTRA_IS_NSFW, post.isNSFW)
        }
    }

    @field:Inject @field:Named("imgur") lateinit var imgurRetrofit: Retrofit
    @field:Inject @field:Named("image_host") lateinit var imageHostOkHttpClient: OkHttpClient
    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @field:Inject lateinit var executor: Executor
    @JvmField var typeface: Typeface? = null
    var isActionBarHidden = false
    var isImageHostAlbum = false
        private set
    val currentPagePosition: Int get() = binding.viewPagerViewImgurMediaActivity.currentItem

    private lateinit var binding: ActivityViewImgurMediaBinding
    private var images: ArrayList<ImgurMedia>? = null
    private var subredditName: String? = null
    private var postTitle: String? = null
    private var isNsfw = false
    private var resumePage = -1
    private var loading: Job? = null
    private val scrape = FetchImageHostMedia.Cancellable()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as Infinity).appComponent.inject(this)
        applyMediaTheme(sharedPreferences)
        binding = ActivityViewImgurMediaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGalleryWindow(
            binding.root, binding.toolbarViewImgurMediaActivity,
            binding.haulerViewViewImgurMediaActivity, sharedPreferences,
        )

        val hostName = intent.getStringExtra(EXTRA_IMAGE_HOST)
        val host = ImageHostUtils.Host.entries.firstOrNull { it.name == hostName }
        val page = intent.getStringExtra(EXTRA_IMAGE_HOST_PAGE_URL)?.takeIf { it.isNotBlank() }
        val id = intent.getStringExtra(EXTRA_IMGUR_ID)?.takeIf { it.isNotBlank() }
        val type = intent.getIntExtra(EXTRA_IMGUR_TYPE, IMGUR_TYPE_IMAGE)
        isImageHostAlbum = host != null && page != null
        if (!isImageHostAlbum && id == null) return finish()
        subredditName = intent.getStringExtra(EXTRA_SUBREDDIT_NAME)
        isNsfw = intent.getBooleanExtra(EXTRA_IS_NSFW, false)
        postTitle = intent.getStringExtra(EXTRA_POST_TITLE_KEY)

        if (savedInstanceState == null) {
            ResumeState.claim(this)?.let(::restoreResumeState)
        } else {
            restoreResumeState(savedInstanceState)
        }
        fun fetch() = fetchMedia {
            when {
                host != null && page != null -> FetchImageHostMedia.fetchSync(imageHostOkHttpClient, host, page, scrape)
                id != null -> fetchImgurMedia(id, type)
                else -> null
            }
        }

        binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setOnClickListener { fetch() }
        val saved = savedInstanceState?.let {
            BundleCompat.getParcelableArrayList(it, IMGUR_IMAGES_STATE, ImgurMedia::class.java)
        }
        if (saved.isNullOrEmpty()) fetch() else showAlbum(saved)
    }

    private fun fetchMedia(load: suspend () -> ArrayList<ImgurMedia>?) {
        if (loading?.isActive == true) return
        binding.loadImageErrorLinearLayoutViewImgurMediaActivity.visibility = View.GONE
        binding.progressBarViewImgurMediaActivity.visibility = View.VISIBLE
        loading = lifecycleScope.launch {
            val result = try {
                withContext(Dispatchers.IO) { load() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            // The pager installs fragments. Defer results received after state was saved.
            lifecycle.withStarted {
                if (isFinishing) return@withStarted
                if (result.isNullOrEmpty()) {
                    binding.progressBarViewImgurMediaActivity.visibility = View.GONE
                    binding.loadImageErrorLinearLayoutViewImgurMediaActivity.visibility = View.VISIBLE
                } else {
                    showAlbum(result)
                }
            }
        }
    }

    private suspend fun fetchImgurMedia(id: String, type: Int): ArrayList<ImgurMedia>? {
        val api = imgurRetrofit.create(ImgurAPI::class.java)
        val request = when (type) {
            IMGUR_TYPE_GALLERY -> api.getGalleryImages(APIUtils.IMGUR_CLIENT_ID, id)
            IMGUR_TYPE_ALBUM -> api.getAlbumImages(APIUtils.IMGUR_CLIENT_ID, id)
            IMGUR_TYPE_IMAGE -> api.getImage(APIUtils.IMGUR_CLIENT_ID, id)
            else -> return null
        }
        val response = request.awaitResponse().body() ?: return null
        val data = JSONObject(response).getJSONObject(JSONUtils.DATA_KEY)
        if (type == IMGUR_TYPE_IMAGE) return arrayListOf(parseImgurMediaItem(data))
        val items = data.getJSONArray(JSONUtils.IMAGES_KEY)
        return ArrayList<ImgurMedia>(items.length()).apply {
            for (index in 0 until items.length()) {
                try {
                    add(parseImgurMediaItem(items.getJSONObject(index)))
                } catch (_: JSONException) {
                    // One malformed entry should not prevent viewing the rest of the album.
                }
            }
        }
    }

    private fun parseImgurMediaItem(image: JSONObject): ImgurMedia {
        val type = image.getString(JSONUtils.TYPE_KEY)
        // A GIF may have an absent, empty or JSON-null MP4. Its original link still works.
        val mp4 = if ("gif" in type && !image.isNull(JSONUtils.MP4_KEY)) {
            image.optString(JSONUtils.MP4_KEY).takeIf { it.isNotBlank() }
        } else null
        val link = mp4 ?: image.getString(JSONUtils.LINK_KEY)
        if (link.isBlank() || link == "null") throw JSONException("Missing Imgur link")
        return ImgurMedia(
            image.getString(JSONUtils.ID_KEY), image.optString(JSONUtils.TITLE_KEY),
            image.optString(JSONUtils.DESCRIPTION_KEY), if (mp4 == null) type else "video/mp4", link,
        )
    }

    private fun showAlbum(album: ArrayList<ImgurMedia>) {
        images = album
        binding.progressBarViewImgurMediaActivity.visibility = View.GONE
        binding.viewPagerViewImgurMediaActivity.apply {
            adapter = object : FragmentStatePagerAdapter(supportFragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
                override fun getCount() = album.size

                override fun getItem(position: Int): Fragment {
                    val media = album[position]
                    val args = bundleOf(
                        EXTRA_SUBREDDIT_NAME to subredditName,
                        EXTRA_IS_NSFW to isNsfw,
                        EXTRA_POST_TITLE_KEY to postTitle,
                    )
                    return if (media.type == ImgurMedia.TYPE_VIDEO) {
                        args.putParcelable(ViewImgurVideoFragment.EXTRA_IMGUR_VIDEO, media)
                        args.putInt(ViewImgurVideoFragment.EXTRA_INDEX, position)
                        args.putInt(ViewImgurVideoFragment.EXTRA_MEDIA_COUNT, count)
                        ViewImgurVideoFragment().apply { arguments = args }
                    } else {
                        args.putParcelable(ViewImgurImageFragment.EXTRA_IMGUR_IMAGES, media)
                        args.putInt(ViewImgurImageFragment.EXTRA_INDEX, position)
                        args.putInt(ViewImgurImageFragment.EXTRA_MEDIA_COUNT, count)
                        ViewImgurImageFragment().apply { arguments = args }
                    }
                }
            }
            offscreenPageLimit = 3
            if (resumePage in album.indices) setCurrentItem(resumePage, false)
            resumePage = -1
        }
    }

    override fun saveResumeState(out: Bundle) {
        if (images != null) out.putInt(STATE_RESUME_PAGE, currentPagePosition)
    }

    override fun restoreResumeState(state: Bundle) {
        resumePage = state.getInt(STATE_RESUME_PAGE, -1)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(IMGUR_IMAGES_STATE, images)
        outState.putInt(STATE_RESUME_PAGE, if (images == null) resumePage else currentPagePosition)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_imgur_media_activity, menu)
        menu.applyMediaFont(typeface)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_download_all_imgur_album_media_view_imgur_media_activity -> downloadAllImgurAlbumMedia()
            else -> return false
        }
        return true
    }

    fun downloadAllImgurAlbumMedia() {
        val album = images ?: return
        scheduleMediaJob {
            val ready = album.all {
                val key = if (it.type == ImgurMedia.TYPE_VIDEO) Prefs.VIDEO_DOWNLOAD_LOCATION else Prefs.IMAGE_DOWNLOAD_LOCATION
                sharedPreferences.hasMediaLocation(isNsfw, key)
            }
            if (!ready) return@scheduleMediaJob null
            DownloadMediaService.constructImgurAlbumDownloadAllMediaJobInfo(
                applicationContext, 5_000_000L * album.size, album, subredditName, isNsfw, postTitle,
            )
        }
    }

    private fun setWallpaper(index: Int, target: Int) {
        val url = images?.getOrNull(index)?.link ?: return
        setMediaWallpaper(executor, url, target)
    }

    override fun setToHomeScreen(viewPagerPosition: Int) = setWallpaper(viewPagerPosition, WallpaperSetter.HOME_SCREEN)
    override fun setToLockScreen(viewPagerPosition: Int) = setWallpaper(viewPagerPosition, WallpaperSetter.LOCK_SCREEN)
    override fun setToBoth(viewPagerPosition: Int) = setWallpaper(viewPagerPosition, WallpaperSetter.BOTH_SCREENS)

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        this.typeface = typeface
    }

    override fun onDestroy() {
        scrape.cancel()
        super.onDestroy()
    }
}
