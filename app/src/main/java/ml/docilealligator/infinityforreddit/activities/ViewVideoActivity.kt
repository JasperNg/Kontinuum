package ml.docilealligator.infinityforreddit.activities

import android.Manifest
import android.app.Dialog
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.ScaleGestureDetector
import android.view.TextureView
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerControlView
import androidx.media3.ui.TrackSelectionDialogBuilder
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Provider
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.Constants.VIDEO_CONTROLS_SHOW_TIMEOUT_MS
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_BACK_INCREMENT_MS
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_FORWARD_INCREMENT_MS
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.apis.StreamableAPIKt
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PlaybackSpeedBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ActivityViewVideoZoomableBinding
import ml.docilealligator.infinityforreddit.events.FinishViewMediaActivityEvent
import ml.docilealligator.infinityforreddit.events.ShareMediaEvent
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.services.DownloadRedditVideoService
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.MediaFileNameUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.VideoHttpErrorLog
import ml.docilealligator.infinityforreddit.video.RefusedPlaylistLoadErrorPolicy
import ml.docilealligator.infinityforreddit.video.videoautoplay.DurationAwareSeekPlayer
import ml.docilealligator.infinityforreddit.viewmodels.ViewVideoViewModel
import okhttp3.OkHttpClient
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

@OptIn(UnstableApi::class)
class ViewVideoActivity : AppCompatActivity(), CustomFontReceiver, Restorable, ResumeLaunchExtras {
    companion object {
        private const val STATE_RESUME_POSITION = "RVP"
        const val PLAYBACK_SPEED_25 = 25
        const val PLAYBACK_SPEED_50 = 50
        const val PLAYBACK_SPEED_75 = 75
        const val PLAYBACK_SPEED_NORMAL = 100
        const val PLAYBACK_SPEED_125 = 125
        const val PLAYBACK_SPEED_150 = 150
        const val PLAYBACK_SPEED_175 = 175
        const val PLAYBACK_SPEED_200 = 200
        const val EXTRA_VIDEO_DOWNLOAD_URL = "EVDU"
        const val EXTRA_SUBREDDIT = "ES"
        const val EXTRA_ID = "EI"
        const val EXTRA_POST = "EP"
        const val EXTRA_POST_TITLE = "EPT"
        const val EXTRA_POST_ID = "EPI"
        const val EXTRA_COMMENT_ID = "ECI"
        const val EXTRA_PROGRESS_SECONDS = "EPS"
        const val EXTRA_REDGIFS_ID = "EGI"
        const val EXTRA_V_REDD_IT_URL = "EVRIU"
        const val EXTRA_STREAMABLE_SHORT_CODE = "ESSC"
        const val EXTRA_SHORT_CLIP_HOST = "ESCH"
        const val EXTRA_SHORT_CLIP_ID = "ESCI"
        const val EXTRA_SHORT_CLIP_PAGE_URL = "ESCPU"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_VIDEO_TYPE = "EVT"
        const val VIDEO_TYPE_SHORT_CLIP = 9
        const val VIDEO_TYPE_MARKDOWN_PARSED = 8
        const val VIDEO_TYPE_IMGUR = 7
        const val VIDEO_TYPE_STREAMABLE = 5
        const val VIDEO_TYPE_V_REDD_IT = 4
        const val VIDEO_TYPE_DIRECT = 3
        const val VIDEO_TYPE_REDGIFS = 2
        const val VIDEO_TYPE_NORMAL = 0
        private const val STATE_ROTATION = "currentRotation"
        private const val STATE_PLAYING = "playing"
        private const val STATE_MUTE = "mute"
        private const val STATE_SPEED = "speed"
    }

    @field:Inject @field:Named("media3") lateinit var mOkHttpClient: OkHttpClient
    @field:Inject @field:Named("short_clip") lateinit var mShortClipOkHttpClient: OkHttpClient
    @field:Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @field:Inject @field:Named("redgifs") lateinit var mRedgifsRetrofit: Retrofit
    @field:Inject @field:Named("vReddIt") lateinit var mVReddItRetrofit: Retrofit
    @field:Inject lateinit var mStreamableApiProvider: Provider<StreamableAPIKt>
    @field:Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @field:Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @field:Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var mExecutor: Executor
    @field:Inject lateinit var mSimpleCache: SimpleCache
    @JvmField var typeface: Typeface? = null
    lateinit var viewVideoViewModel: ViewVideoViewModel

    private lateinit var binding: ViewVideoActivityBindingAdapter
    private lateinit var videoFrame: AspectRatioFrameLayout
    private lateinit var texture: TextureView
    private lateinit var controls: PlayerControlView
    private lateinit var dataSources: CacheDataSource.Factory
    private var player: ExoPlayer? = null
    private var playerListener: Player.Listener? = null
    private var selection: TrackSelectionParameters? = null
    private var qualityDialog: Dialog? = null
    private var formatDialog: AlertDialog? = null
    private var scheduling: Job? = null
    private var started = false
    private var resumePositionFromSnapshot = -1L
    private var originalOrientation: Int? = null
    private var orientationListener: OrientationEventListener? = null
    private var rotationCheck: Job? = null
    private var currentRotation = 0
    private var videoWidth = 0
    private var videoHeight = 0
    private val redditStream: Boolean
        get() = viewVideoViewModel.videoType == VIDEO_TYPE_NORMAL ||
            viewVideoViewModel.videoType == VIDEO_TYPE_MARKDOWN_PARSED

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewVideoViewModel.isDownloading = false
        if (granted) prepareDownload() else toast(R.string.no_storage_permission)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as Infinity).appComponent.inject(this)
        applyMediaTheme(mSharedPreferences, followTheme = true)
        val layout = ActivityViewVideoZoomableBinding.inflate(layoutInflater)
        binding = ViewVideoActivityBindingAdapter(layout)
        videoFrame = layout.videoFrameViewVideoActivity
        texture = layout.textureViewViewVideoActivity
        controls = layout.playerControlViewViewVideoActivity
        setContentView(binding.root)
        volumeControlStream = AudioManager.STREAM_MUSIC
        title = " "
        currentRotation = savedInstanceState?.getInt(STATE_ROTATION) ?: 0
        if (savedInstanceState == null) ResumeState.claim(this)?.let(::restoreResumeState)
        viewVideoViewModel = createViewModel(savedInstanceState)
        dataSources = CacheDataSource.Factory().setCache(mSimpleCache)
            .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(mOkHttpClient).setUserAgent(APIUtils.USER_AGENT))
        setupControls()
        setupInsets()
        EventBus.getDefault().register(this)
        onBackPressedDispatcher.addCallback(this) {
            player?.pause()
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
        }

        viewVideoViewModel.videoUriLiveData.observe(this) { uri ->
            if (uri == null) {
                binding.loadingIndicator.visibility = View.VISIBLE
                viewVideoViewModel.loadVideoLink(
                    mRetrofit, mVReddItRetrofit, mRedgifsRetrofit, mStreamableApiProvider,
                    mShortClipOkHttpClient, mCurrentAccountSharedPreferences,
                )
            } else {
                binding.loadingIndicator.visibility = View.GONE
                play(uri)
            }
        }
        viewVideoViewModel.errorResId.observe(this) { error ->
            if (error != null) {
                binding.loadingIndicator.visibility = View.GONE
                releasePlayer()
                Toast.makeText(this, error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun createViewModel(saved: Bundle?): ViewVideoViewModel {
        val post = IntentCompat.getParcelableExtra(intent, EXTRA_POST, Post::class.java)
        binding.titleTextView.text = post?.title ?: intent.getStringExtra(EXTRA_POST_TITLE)
        val dataSaving = when (mSharedPreferences.getString(Prefs.DATA_SAVING_MODE, Prefs.DATA_SAVING_MODE_OFF)) {
            Prefs.DATA_SAVING_MODE_ALWAYS -> true
            Prefs.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA -> Utils.getConnectedNetwork(this) == Utils.NETWORK_TYPE_CELLULAR
            else -> false
        }
        val requested = intent.getIntExtra(EXTRA_VIDEO_TYPE, VIDEO_TYPE_NORMAL)
        // An embed belongs to the comment or body. Its host's direct URL may be a different video.
        val embedded = requested == VIDEO_TYPE_MARKDOWN_PARSED
        val type = if (!embedded && post?.isTumblr == true) VIDEO_TYPE_DIRECT else requested
        val position = resumePositionFromSnapshot.takeIf { it >= 0 } ?: intent.getLongExtra(EXTRA_PROGRESS_SECONDS, -1)
        fun preference(key: String, default: String) = Prefs.getInt(mSharedPreferences, key, default)
        val factory = ViewVideoViewModel.provideFactory(
            post = post,
            videoUri = intent.data,
            videoDownloadUrl = intent.getStringExtra(EXTRA_VIDEO_DOWNLOAD_URL),
            videoFallbackDirectUrl = if (embedded) null else post?.videoFallBackDirectUrl,
            subredditName = intent.getStringExtra(EXTRA_SUBREDDIT) ?: post?.subredditName,
            id = intent.getStringExtra(EXTRA_ID) ?: post?.id,
            isNSFW = intent.getBooleanExtra(EXTRA_IS_NSFW, false),
            resumePosition = saved?.getLong(STATE_RESUME_POSITION, position) ?: position,
            videoType = type,
            redgifsId = intent.getStringExtra(EXTRA_REDGIFS_ID),
            vReddItUrl = intent.getStringExtra(EXTRA_V_REDD_IT_URL),
            streamableShortCode = intent.getStringExtra(EXTRA_STREAMABLE_SHORT_CODE),
            shortClipHost = intent.getStringExtra(EXTRA_SHORT_CLIP_HOST),
            shortClipId = intent.getStringExtra(EXTRA_SHORT_CLIP_ID),
            shortClipPageUrl = post?.url ?: intent.getStringExtra(EXTRA_SHORT_CLIP_PAGE_URL),
            isDataSavingMode = dataSaving,
            dataSavingModeDefaultResolution = preference(Prefs.REDDIT_VIDEO_DEFAULT_RESOLUTION, "360"),
            nonDataSavingModeDefaultResolution = preference(Prefs.REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING, "0"),
            redgifsDefaultResolution = preference(Prefs.REDGIFS_VIDEO_DEFAULT_RESOLUTION, "480"),
            mlbDefaultBitrate = preference(Prefs.MLB_VIDEO_DEFAULT_BITRATE, "4000"),
            playbackSpeed = preference(Prefs.DEFAULT_PLAYBACK_SPEED, "100"),
        )
        return ViewModelProvider(this, factory)[ViewVideoViewModel::class.java].apply {
            wasPlaying = saved?.getBoolean(STATE_PLAYING, true) ?: true
            val defaultMute = mSharedPreferences.getBoolean(Prefs.MUTE_VIDEO, false) ||
                (isNSFW && mSharedPreferences.getBoolean(Prefs.MUTE_NSFW_VIDEO, false))
            isMute = saved?.getBoolean(STATE_MUTE, defaultMute) ?: defaultMute
            playbackSpeed = saved?.getInt(STATE_SPEED, playbackSpeed) ?: playbackSpeed
        }
    }

    private fun setupControls() {
        with(binding) {
            toolbar.visibility = View.GONE
            bottomAppBar.visibility = View.VISIBLE
            typeface?.let { titleTextView.typeface = it }
            playPauseButton.setBackgroundColor(mCustomThemeWrapper.colorAccent)
            playPauseButton.iconTint = ColorStateList.valueOf(mCustomThemeWrapper.fabIconColor)
            playPauseButton.setOnClickListener { player?.let { Util.handlePlayPauseButtonAction(it) } }
            muteButton.setOnClickListener {
                viewVideoViewModel.isMute = !viewVideoViewModel.isMute
                updateMute()
            }
            videoQualityButton.setOnClickListener { showQualityPicker() }
            downloadButton.setOnClickListener { requestDownload() }
            shareButton.setOnClickListener { scheduleVideo(share = true) }
            playbackSpeedButton.setOnClickListener { changePlaybackSpeed() }
            rotateLeftButton.setOnClickListener { rotate(-90) }
            rotateRightButton.setOnClickListener { rotate(90) }
            enableMediaDismiss(haulerView) { player?.pause() }
            root.addOnLayoutChangeListener { _, l, t, r, b, oldL, oldT, oldR, oldB ->
                if (r - l != oldR - oldL || b - t != oldB - oldT) applyRotation()
            }
        }
        videoFrame.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
        texture.alpha = 0f
        controls.addVisibilityListener { visibility ->
            if (!inPip()) showMediaSystemBars(visibility == View.VISIBLE)
        }
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        scaleDetector = ScaleGestureDetector(this, VideoScaleListener())
    }

    private fun setupInsets() {
        val controller = binding.root.findViewById<View>(R.id.linear_layout_exo_playback_control_view)
        val edge = (32 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = Utils.getInsets(insets, false, false)
            binding.toolbar.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = bars.top }
            controller?.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = bars.bottom
                marginStart = bars.left
                marginEnd = bars.right
            }
            val gestures = insets.getInsets(WindowInsetsCompat.Type.systemGestures())
            leftGestureInset = maxOf(edge, gestures.left)
            rightGestureInset = maxOf(edge, gestures.right)
            WindowInsetsCompat.CONSUMED
        }
    }

    override fun onStart() {
        super.onStart()
        started = true
        startOrientationTracking()
        // A LiveData observer does not redeliver an unchanged URI after a stop/start.
        viewVideoViewModel.videoUriLiveData.value?.let(::play)
    }

    private fun play(uri: Uri) {
        if (!started || isFinishing || isDestroyed) return
        if (uri.toString().isBlank()) {
            toast(R.string.error_fetching_video)
            return
        }
        val current = player ?: createPlayer()
        if (current.currentMediaItem?.localConfiguration?.uri == uri) return
        val item = MediaItem.fromUri(uri)
        val source = when {
            !redditStream -> ProgressiveMediaSource.Factory(dataSources).createMediaSource(item)
            Util.inferContentType(uri) == C.CONTENT_TYPE_DASH -> DashMediaSource.Factory(dataSources)
                .setLoadErrorHandlingPolicy(RefusedPlaylistLoadErrorPolicy()).createMediaSource(item)
            else -> HlsMediaSource.Factory(dataSources)
                .setLoadErrorHandlingPolicy(RefusedPlaylistLoadErrorPolicy()).createMediaSource(item)
        }
        val model = viewVideoViewModel
        val position = model.resumePosition.coerceAtLeast(0L)
        current.setMediaSource(source, position)
        model.resumePosition = -1L
        current.playWhenReady = model.wasPlaying
        current.prepare()
    }

    private fun createPlayer(): ExoPlayer {
        val current = ExoPlayer.Builder(this)
            .setTrackSelector(DefaultTrackSelector(this))
            .setRenderersFactory(DefaultRenderersFactory(this).setEnableDecoderFallback(true))
            .setSeekBackIncrementMs(VIDEO_SEEK_BACK_INCREMENT_MS)
            .setSeekForwardIncrementMs(VIDEO_SEEK_FORWARD_INCREMENT_MS)
            .build()
        player = current
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (this@ViewVideoActivity.player !== current) return
                if (events.containsAny(
                        Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
                    )
                ) {
                    binding.playPauseButton.setIconResource(
                        if (Util.shouldShowPlayButton(player)) R.drawable.ic_play_arrow_24dp else R.drawable.ic_pause_24dp,
                    )
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (player !== current || videoSize.width <= 0 || videoSize.height <= 0) return
                val sideways = videoSize.unappliedRotationDegrees == 90 || videoSize.unappliedRotationDegrees == 270
                videoWidth = if (sideways) videoSize.height else videoSize.width
                videoHeight = if (sideways) videoSize.width else videoSize.height
                videoFrame.setAspectRatio(videoWidth.toFloat() / videoHeight)
                applyRotation()
            }

            override fun onRenderedFirstFrame() {
                if (player === current) texture.animate().alpha(1f).setDuration(150).start()
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (player === current) updateTracks(current, tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (player !== current) return
                VideoHttpErrorLog.log("fullscreen", error)
                rememberPlayback(current)
                viewVideoViewModel.setDefaultResolutionAlready = false
                viewVideoViewModel.loadFallbackVideo(current.currentMediaItem, null)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (player === current) texture.keepScreenOn = isPlaying
            }
        }
        playerListener = listener
        current.addListener(listener)
        current.repeatMode = if (mSharedPreferences.getBoolean(Prefs.LOOP_VIDEO, true)) {
            Player.REPEAT_MODE_ALL
        } else Player.REPEAT_MODE_OFF
        if (selection == null) viewVideoViewModel.setDefaultResolutionAlready = false
        selection?.let { current.trackSelectionParameters = it }
        setPlaybackSpeed(viewVideoViewModel.playbackSpeed)
        updateMute()
        controls.player = DurationAwareSeekPlayer(current)
        current.setVideoTextureView(texture)
        return current
    }

    private fun updateMute() {
        val muted = viewVideoViewModel.isMute
        player?.volume = if (muted) 0f else 1f
        binding.muteButton.setIconResource(if (muted) R.drawable.ic_mute_24dp else R.drawable.ic_unmute_24dp)
    }

    private fun updateTracks(current: ExoPlayer, tracks: Tracks) {
        val audio = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO }
        binding.muteButton.visibility = if (audio == null) View.GONE else View.VISIBLE
        val showQuality = redditStream && tracks.groups.isNotEmpty()
        binding.videoQualityButton.visibility = if (showQuality) View.VISIBLE else View.GONE
        if (!showQuality) return

        val params = current.trackSelectionParameters.buildUpon()
        val model = viewVideoViewModel
        if (!model.setDefaultResolutionAlready && tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }) {
            val desired = if (model.isDataSavingMode) {
                model.dataSavingModeDefaultResolution
            } else {
                model.nonDataSavingModeDefaultResolution
            }
            if (desired > 0) {
                val override = preferredVideoTrack(tracks, desired)
                if (override != null) params.setOverrideForType(override)
            }
            model.setDefaultResolutionAlready = true
        }
        // Reddit's first audio rendition is mono and the second is stereo.
        if (audio != null && audio.length > 1) {
            params.setOverrideForType(TrackSelectionOverride(audio.mediaTrackGroup, 1))
        }
        val updated = params.build()
        if (current.trackSelectionParameters != updated) current.trackSelectionParameters = updated
    }

    private fun preferredVideoTrack(tracks: Tracks, desired: Int): TrackSelectionOverride? {
        var selected: Tracks.Group? = null
        var selectedIndex = 0
        var resolution = Int.MAX_VALUE
        for (group in tracks.groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            for (index in 0 until group.length) {
                val format = group.getTrackFormat(index)
                val size = minOf(format.width, format.height)
                if (size <= 0) continue
                // Highest rendition under the limit, or the lowest if all exceed it.
                if ((resolution > desired && size < resolution) || (size <= desired && size > resolution)) {
                    selected = group
                    selectedIndex = index
                    resolution = size
                }
            }
        }
        return selected?.let { TrackSelectionOverride(it.mediaTrackGroup, selectedIndex) }
    }

    private fun showQualityPicker() {
        val current = player ?: return
        if (qualityDialog?.isShowing == true || isFinishing) return
        val dialog = TrackSelectionDialogBuilder(this, getString(R.string.select_video_quality), current, C.TRACK_TYPE_VIDEO)
            .setShowDisableOption(true)
            .setAllowAdaptiveSelections(false)
            .setTheme(R.style.MaterialAlertDialogTheme)
            .build()
        qualityDialog = dialog
        dialog.setOnDismissListener { if (qualityDialog === dialog) qualityDialog = null }
        dialog.show()
        if (dialog is AlertDialog) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(mCustomThemeWrapper.primaryTextColor)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(mCustomThemeWrapper.primaryTextColor)
        }
    }

    fun setPlaybackSpeed(speed100X: Int) {
        val speed = speed100X.takeIf { it > 0 } ?: PLAYBACK_SPEED_NORMAL
        viewVideoViewModel.playbackSpeed = speed
        player?.setPlaybackSpeed(speed / 100f)
    }

    private fun changePlaybackSpeed() {
        if (supportFragmentManager.isStateSaved) return
        PlaybackSpeedBottomSheetFragment().apply {
            arguments = bundleOf(PlaybackSpeedBottomSheetFragment.EXTRA_PLAYBACK_SPEED to viewVideoViewModel.playbackSpeed)
        }.show(supportFragmentManager, null)
    }

    private fun rememberPlayback(current: ExoPlayer) {
        viewVideoViewModel.resumePosition = current.currentPosition.coerceAtLeast(0L)
        viewVideoViewModel.wasPlaying = current.playWhenReady
    }

    private fun releasePlayer() {
        val current = player ?: return
        player = null
        try {
            rememberPlayback(current)
            selection = current.trackSelectionParameters
            playerListener?.let(current::removeListener)
            qualityDialog?.dismiss()
            qualityDialog = null
            controls.player = null
            current.clearVideoTextureView(texture)
            texture.animate().cancel()
            texture.alpha = 0f
            texture.keepScreenOn = false
        } finally {
            playerListener = null
            current.release()
        }
    }

    override fun onStop() {
        started = false
        if (scrubbing) endScrub()
        releasePlayer()
        stopOrientationTracking()
        super.onStop()
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        releasePlayer()
        stopOrientationTracking()
        formatDialog?.dismiss()
        super.onDestroy()
    }

    private fun inPip() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (!::controls.isInitialized) return
        if (isInPictureInPictureMode) {
            stopOrientationTracking()
            qualityDialog?.dismiss()
            controls.hide()
        } else if (started) {
            startOrientationTracking()
            controls.show()
        }
    }

    private fun startOrientationTracking() {
        if (inPip() || resources.getBoolean(R.bool.isTablet) || rotationCheck != null ||
            !mSharedPreferences.getBoolean(Prefs.VIDEO_PLAYER_AUTOMATIC_LANDSCAPE_ORIENTATION, false)
        ) return

        // Configuration.orientation and requestedOrientation use different sets of constants.
        if (originalOrientation == null) originalOrientation = requestedOrientation
        if (!requestOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)) return
        rotationCheck = lifecycleScope.launch {
            val autoRotate = withContext(Dispatchers.IO) {
                try {
                    Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
                } catch (_: SecurityException) {
                    false
                }
            }
            if (!autoRotate || !started || inPip()) return@launch
            orientationListener = object : OrientationEventListener(this@ViewVideoActivity) {
                override fun onOrientationChanged(orientation: Int) {
                    if (started && !inPip() && (abs(orientation - 90) < 10 || abs(orientation - 270) < 10)) {
                        disable()
                        requestOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR)
                    }
                }
            }.also { if (it.canDetectOrientation()) it.enable() }
        }
    }

    private fun requestOrientation(orientation: Int): Boolean = try {
        requestedOrientation = orientation
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: IllegalStateException) {
        // Some platform versions reject orientation locks on translucent windows.
        false
    }

    private fun stopOrientationTracking() {
        rotationCheck?.cancel()
        rotationCheck = null
        orientationListener?.disable()
        orientationListener = null
        if (!inPip()) {
            originalOrientation?.let { if (!isChangingConfigurations) requestOrientation(it) }
            originalOrientation = null
        }
    }

    // Rotate the frame containing the TextureView so the transform affects the decoded pixels.
    private fun rotate(delta: Int) {
        currentRotation = (currentRotation + delta + 360) % 360
        userZoomed = false
        resetPosition()
        applyRotation()
    }

    private fun applyRotation() {
        if (videoWidth <= 0 || videoHeight <= 0) return
        videoFrame.rotation = currentRotation.toFloat()
        val width = binding.root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val height = binding.root.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        if (height == 0 || width == 0) return
        // Fit the rotated rectangle inside the actual window, including landscape and multi-window.
        fitScale = if (currentRotation % 180 != 0) {
            val normal = minOf(width.toFloat() / videoWidth, height.toFloat() / videoHeight)
            val rotated = minOf(width.toFloat() / videoHeight, height.toFloat() / videoWidth)
            rotated / normal
        } else 1f
        if (!userZoomed) {
            scale = fitScale
            resetPosition()
        }
        setSwipeEnabled(scale <= 1f)
    }

    private fun resetPosition() {
        videoFrame.translationX = 0f
        videoFrame.translationY = 0f
    }

    private lateinit var scaleDetector: ScaleGestureDetector
    private var fitScale = 1f
    private var scale = 1f
        set(value) {
            field = value
            videoFrame.scaleX = value
            videoFrame.scaleY = value
        }
    private var userZoomed = false
    private var touchSlop = 0
    private var leftGestureInset = 0
    private var rightGestureInset = 0
    private val controlLocation = IntArray(2)
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var scrubStart = 0L
    private var scrubbing = false
    private var dragging = false
    private var multiTouch = false
    private var rejected = false
    private var touchedControls = false

    private inner class VideoScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            multiTouch = true
            userZoomed = true
            scale = (scale * detector.scaleFactor).coerceIn(0.5f, 3f)
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            if (abs(scale - fitScale) <= 0.05f) {
                userZoomed = false
                scale = fitScale
                resetPosition()
            } else if (scale <= 1f) {
                resetPosition()
            }
            setSwipeEnabled(scale <= 1f)
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!::scaleDetector.isInitialized || inPip()) return super.dispatchTouchEvent(ev)
        scaleDetector.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                lastX = ev.x
                lastY = ev.y
                scrubbing = false
                dragging = false
                multiTouch = false
                touchedControls = insideControls(ev)
                // Let the timeline and system back gestures own touches that begin there.
                val width = binding.root.width
                rejected = touchedControls || ev.x < leftGestureInset || (width > 0 && ev.x > width - rightGestureInset)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (scrubbing) endScrub()
                multiTouch = true
                rejected = true
                lockGesture()
            }
            MotionEvent.ACTION_MOVE -> {
                if (!multiTouch && !rejected && ev.pointerCount == 1 && !scaleDetector.isInProgress) {
                    if (handleDrag(ev)) return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val consumed = scrubbing
                if (consumed) endScrub()
                videoFrame.parent?.requestDisallowInterceptTouchEvent(false)
                setSwipeEnabled(scale <= 1f)
                if (consumed) return true
                if (ev.actionMasked == MotionEvent.ACTION_UP && !multiTouch && !dragging &&
                    abs(ev.x - downX) <= touchSlop && abs(ev.y - downY) <= touchSlop &&
                    !touchedControls && !insideControls(ev)
                ) {
                    if (controls.isVisible) controls.hide() else controls.show()
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun handleDrag(ev: MotionEvent): Boolean {
        val dx = abs(ev.x - downX)
        val dy = abs(ev.y - downY)
        if (scale > 1f) {
            if (!dragging && maxOf(dx, dy) > touchSlop) {
                dragging = true
                lockGesture()
            }
            if (!dragging) return false
            val maxX = videoFrame.width * (scale - 1f) / 2f
            val maxY = videoFrame.height * (scale - 1f) / 2f
            videoFrame.translationX = (videoFrame.translationX + ev.x - lastX).coerceIn(-maxX, maxX)
            videoFrame.translationY = (videoFrame.translationY + ev.y - lastY).coerceIn(-maxY, maxY)
            lastX = ev.x
            lastY = ev.y
            return true
        }

        val current = player ?: return false
        val duration = current.duration
        val width = binding.root.width
        if (duration <= 0 || width <= 0) return false
        if (!scrubbing) {
            if (dx <= touchSlop || dx <= dy * 1.5f) {
                if (dy > touchSlop) rejected = true
                return false
            }
            scrubbing = true
            scrubStart = current.currentPosition
            lockGesture()
            controls.showTimeoutMs = 0
            controls.show()
        }
        // A drag across the entire window spans the duration, anchored at the first touch.
        val fraction = (ev.x - downX) / width
        current.seekTo((scrubStart + (fraction * duration).toLong()).coerceIn(0L, duration))
        return true
    }

    private fun endScrub() {
        scrubbing = false
        controls.showTimeoutMs = VIDEO_CONTROLS_SHOW_TIMEOUT_MS
        controls.show()
    }

    private fun insideControls(ev: MotionEvent): Boolean {
        if (!controls.isVisible) return false
        controls.getLocationOnScreen(controlLocation)
        return ev.rawX - controlLocation[0] in 0f..controls.width.toFloat() &&
            ev.rawY - controlLocation[1] in 0f..controls.height.toFloat()
    }

    private fun lockGesture() {
        setSwipeEnabled(false)
        videoFrame.parent?.requestDisallowInterceptTouchEvent(true)
    }

    private fun setSwipeEnabled(enabled: Boolean) {
        binding.haulerView.setDragEnabled(enabled)
        binding.nestedScrollView.setScrollEnabled(enabled)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_video_activity, menu)
        menu.applyMediaFont(typeface)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_download_view_video_activity -> requestDownload()
            R.id.action_share_view_video_activity -> scheduleVideo(share = true)
            R.id.action_playback_speed_view_video_activity -> changePlaybackSpeed()
            else -> return false
        }
        return true
    }

    private fun requestDownload() {
        if (viewVideoViewModel.isDownloading || scheduling?.isActive == true) return
        if (viewVideoViewModel.videoDownloadUrl.isNullOrBlank()) return toast(R.string.fetching_video_info_please_wait)
        val write = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT in 23..28 && ContextCompat.checkSelfPermission(this, write) != PackageManager.PERMISSION_GRANTED) {
            viewVideoViewModel.isDownloading = true
            permission.launch(write)
        } else {
            prepareDownload()
        }
    }

    private fun prepareDownload() {
        val model = viewVideoViewModel
        if (!mSharedPreferences.hasMediaLocation(model.isNSFW, Prefs.VIDEO_DOWNLOAD_LOCATION)) {
            return toast(R.string.download_location_not_set)
        }
        val post = model.post
        val variant = post?.mp4Variant
        if (redditStream || post?.postType != Post.GIF_TYPE || variant.isNullOrBlank()) {
            scheduleVideo(share = false)
            return
        }
        if (isFinishing || formatDialog?.isShowing == true) return
        var asVideo = false
        formatDialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.action_download)
            .setSingleChoiceItems(arrayOf(getString(R.string.download_gif), getString(R.string.download_video)), 0) { _, which ->
                asVideo = which == 1
            }
            .setPositiveButton(R.string.ok) { _, _ -> scheduleVideo(share = false, mp4 = variant.takeIf { asVideo }) }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener { formatDialog = null }
            .show()
    }

    private fun scheduleVideo(share: Boolean, mp4: String? = null) {
        if (scheduling?.isActive == true) return
        val model = viewVideoViewModel
        val embedded = model.videoType == VIDEO_TYPE_MARKDOWN_PARSED
        val post = model.post
        val downloadUrl = model.videoDownloadUrl
        if (downloadUrl.isNullOrBlank() || (!embedded && post == null)) {
            return toast(R.string.fetching_video_info_please_wait)
        }

        // Reddit embeds are video-only tracks. They need the muxer even on a GIF or Tumblr post.
        val mux = embedded || (model.videoType == VIDEO_TYPE_NORMAL && post?.isTumblr != true)
        val gif = !mux && post?.postType == Post.GIF_TYPE && mp4 == null
        val url = if (gif) post.videoUrl else mp4 ?: downloadUrl
        if (url.isNullOrBlank()) return toast(R.string.downloading_media_failed_cannot_download_media)
        val fileName = when {
            embedded -> MediaFileNameUtils.getEmbeddedMediaFileName(
                intent.getStringExtra(EXTRA_POST_TITLE), intent.getStringExtra(EXTRA_POST_ID),
                intent.getStringExtra(EXTRA_COMMENT_ID), url, DownloadMediaService.EXTRA_MEDIA_TYPE_VIDEO,
            )
            post == null -> return
            mp4 != null -> MediaFileNameUtils.getEmbeddedMediaFileName(
                post.title, post.id, null, mp4, DownloadMediaService.EXTRA_MEDIA_TYPE_VIDEO,
            )
            else -> MediaFileNameUtils.getDownloadFileName(post, 0)
        }
        val nsfw = if (model.isNSFW) 1 else 0
        val extras = PersistableBundle().apply {
            if (mux) {
                putString(DownloadRedditVideoService.EXTRA_VIDEO_URL, url)
                putString(DownloadRedditVideoService.EXTRA_POST_ID, if (embedded) model.id else post?.id)
                putString(DownloadRedditVideoService.EXTRA_SUBREDDIT, model.subredditName)
                putInt(DownloadRedditVideoService.EXTRA_IS_NSFW, nsfw)
                putString(DownloadRedditVideoService.EXTRA_FILE_NAME, fileName)
                if (share) putInt(DownloadRedditVideoService.EXTRA_IS_SHARE, 1)
            } else {
                putString(DownloadMediaService.EXTRA_URL, url)
                putInt(
                    DownloadMediaService.EXTRA_MEDIA_TYPE,
                    if (gif) DownloadMediaService.EXTRA_MEDIA_TYPE_GIF else DownloadMediaService.EXTRA_MEDIA_TYPE_VIDEO,
                )
                putString(DownloadMediaService.EXTRA_SUBREDDIT_NAME, model.subredditName)
                putInt(DownloadMediaService.EXTRA_IS_NSFW, nsfw)
                putString(DownloadMediaService.EXTRA_FILE_NAME, fileName)
                if (share) putInt(DownloadMediaService.EXTRA_IS_SHARE, 1)
            }
        }
        if (share) toast(R.string.preparing_video_for_sharing)
        scheduling = scheduleMediaJob(share) {
            if (mux) DownloadRedditVideoService.constructJobInfo(applicationContext, 5_000_000L, extras)
            else DownloadMediaService.constructJobInfo(applicationContext, 5_000_000L, extras)
        }
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        this.typeface = typeface
    }

    @Subscribe
    fun onFinishViewMediaActivityEvent(e: FinishViewMediaActivityEvent) = finish()

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onShareMediaEvent(event: ShareMediaEvent) {
        if (isFinishing || isDestroyed) return
        lifecycleScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    FileProvider.getUriForFile(applicationContext, BuildConfig.APPLICATION_ID + ".provider", File(event.filePath))
                }
                lifecycle.withResumed {
                    if (!isFinishing) shareMediaFile(uri, event.mimeType)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                toast(R.string.error_sharing_video)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        saveResumeState(outState)
        outState.putInt(STATE_ROTATION, currentRotation)
        outState.putBoolean(STATE_PLAYING, player?.playWhenReady ?: viewVideoViewModel.wasPlaying)
        outState.putBoolean(STATE_MUTE, viewVideoViewModel.isMute)
        outState.putInt(STATE_SPEED, viewVideoViewModel.playbackSpeed)
    }

    override fun saveResumeState(out: Bundle) {
        if (!::viewVideoViewModel.isInitialized) return
        val position = player?.currentPosition ?: viewVideoViewModel.resumePosition
        if (position >= 0) out.putLong(STATE_RESUME_POSITION, position)
    }

    override fun restoreResumeState(state: Bundle) {
        resumePositionFromSnapshot = state.getLong(STATE_RESUME_POSITION, -1)
    }

    override fun resumeLaunchExtras(): Bundle? {
        val extras = intent.extras ?: return null
        // Only portable launch identifiers and the display title belong in the replay.
        return Bundle(extras).apply {
            remove(EXTRA_POST)
            if (!containsKey(EXTRA_POST_TITLE)) {
                IntentCompat.getParcelableExtra(intent, EXTRA_POST, Post::class.java)?.let {
                    putString(EXTRA_POST_TITLE, it.title)
                }
            }
        }
    }
}
