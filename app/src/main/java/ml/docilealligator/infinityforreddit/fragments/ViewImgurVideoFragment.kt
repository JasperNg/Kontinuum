package ml.docilealligator.infinityforreddit.fragments

import android.media.AudioManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.google.android.material.button.MaterialButton
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewImgurMediaActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PlaybackSpeedBottomSheetFragment
import ml.docilealligator.infinityforreddit.databinding.FragmentViewImgurVideoBinding
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.video.videoautoplay.DurationAwareSeekPlayer
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
class ViewImgurVideoFragment : GalleryVideoFragment() {
    companion object {
        const val EXTRA_IMGUR_VIDEO = "EIV"
        const val EXTRA_INDEX = "EI"
        const val EXTRA_MEDIA_COUNT = "EMC"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val host = activity as? ViewImgurMediaActivity ?: return null
        val args = arguments ?: return null
        val url = imgurItem(args)?.link ?: return null
        (host.application as Infinity).appComponent.inject(this)
        val controls = ViewImgurVideoFragmentBindingAdapter(
            FragmentViewImgurVideoBinding.inflate(inflater, container, false)
        )
        controls.titleTextView.text = getString(
            R.string.view_imgur_media_activity_video_label, args.getInt(EXTRA_INDEX) + 1, args.getInt(EXTRA_MEDIA_COUNT)
        )
        setupVideo(controls, url, savedInstanceState)
        return controls.root
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflateMenu(menu, inflater, R.menu.view_imgur_video_fragment)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_download_view_imgur_video_fragment -> download()
            R.id.action_playback_speed_view_imgur_video_fragment -> changePlaybackSpeed()
            else -> return false
        }
        return true
    }
}

@OptIn(UnstableApi::class)
abstract class GalleryVideoFragment : GalleryMediaFragment() {
    @field:Inject @field:Named("media3") lateinit var mOkHttpClient: OkHttpClient
    @field:Inject lateinit var mSimpleCache: SimpleCache

    private var binding: GalleryVideoControls? = null
    private var player: ExoPlayer? = null
    private var listener: Player.Listener? = null
    private var source = ""
    private var muted = false
    private var resumePlayback = true
    private var position = 0L
    private var speed = 100
    private var rotation = 0
    private var initialized = false

    protected fun setupVideo(controls: GalleryVideoControls, url: String, savedState: Bundle?) {
        setHasOptionsMenu(true)
        binding = controls
        source = url
        activity?.volumeControlStream = AudioManager.STREAM_MUSIC
        if (!initialized) {
            val defaultSpeed = Prefs.getInt(mSharedPreferences, Prefs.DEFAULT_PLAYBACK_SPEED, "100")
            speed = (savedState?.getInt(PLAYBACK_SPEED_STATE, defaultSpeed) ?: defaultSpeed).coerceAtLeast(1)
            muted = savedState?.getBoolean(IS_MUTE_STATE) ?: mSharedPreferences.getBoolean(Prefs.MUTE_VIDEO, false)
            position = savedState?.getLong(POSITION_STATE) ?: 0L
            rotation = savedState?.getInt(ROTATION_STATE) ?: 0
            resumePlayback = savedState?.getBoolean(PLAYING_STATE, true) ?: true
            initialized = true
        }
        with(controls) {
            pageTypeface?.let { titleTextView.typeface = it }
            bottomAppBar.visibility = View.VISIBLE
            downloadButton.setOnClickListener { download() }
            playbackSpeedButton.setOnClickListener { changePlaybackSpeed() }
            shareButton.setOnClickListener { scheduleMedia(true) }
            rotateLeftButton.setOnClickListener { rotate(-90) }
            rotateRightButton.setOnClickListener { rotate(90) }
            muteButton.setOnClickListener {
                muted = !muted
                applyMute()
            }
            root.findViewById<MaterialButton>(R.id.exo_play_pause_button_exo_playback_control_view)
                .setOnClickListener { player?.let { Util.handlePlayPauseButtonAction(it) } }
            setupDownloadAll(downloadAllButton)
            observeInsets(controller)
        }
    }

    protected fun changePlaybackSpeed() {
        if (!isAdded || binding == null || childFragmentManager.isStateSaved) return
        val sheet = PlaybackSpeedBottomSheetFragment().apply {
            arguments = bundleOf(PlaybackSpeedBottomSheetFragment.EXTRA_PLAYBACK_SPEED to speed)
        }
        sheet.show(childFragmentManager, null)
    }

    fun setPlaybackSpeed(speed100X: Int) {
        if (speed100X <= 0) return
        speed = speed100X
        player?.setPlaybackSpeed(speed / 100f)
    }

    private fun applyMute() {
        player?.volume = if (muted) 0f else 1f
        binding?.muteButton?.setIconResource(if (muted) R.drawable.ic_mute_24dp else R.drawable.ic_unmute_24dp)
    }

    private fun rotate(delta: Int) {
        rotation = (rotation + delta + 360) % 360
        val surface = binding?.playerView?.videoSurfaceView ?: return
        val size = player?.videoSize ?: VideoSize.UNKNOWN
        val metrics = surface.resources.displayMetrics
        val scale = when {
            rotation % 180 == 0 || size.width <= 0 || size.height <= 0 -> 1f
            size.height > size.width -> metrics.widthPixels.toFloat() / metrics.heightPixels
            else -> size.width.toFloat() / size.height
        }
        surface.rotation = rotation.toFloat()
        surface.scaleX = scale
        surface.scaleY = scale
    }

    // Only the resumed pager item needs a decoder. Neighbours may stay STARTED indefinitely.
    override fun onResume() {
        super.onResume()
        val host = activity ?: return
        val controls = binding ?: return
        if (player != null || source.isEmpty()) return
        val factory = CacheDataSource.Factory().setCache(mSimpleCache)
            .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(mOkHttpClient).setUserAgent(APIUtils.USER_AGENT))
        val media = ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(source))
        val current = ExoPlayer.Builder(host)
            .setRenderersFactory(DefaultRenderersFactory(host).setEnableDecoderFallback(true))
            .setSeekBackIncrementMs(Constants.VIDEO_SEEK_BACK_INCREMENT_MS)
            .setSeekForwardIncrementMs(Constants.VIDEO_SEEK_FORWARD_INCREMENT_MS)
            .build()
        player = current
        fun active() = player === current && binding === controls && isAdded
        val play = controls.root.findViewById<MaterialButton>(R.id.exo_play_pause_button_exo_playback_control_view)
        controls.playerView.setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { visibility ->
            if (active() && (visibility == View.GONE || visibility == View.VISIBLE)) {
                setChromeHidden(visibility == View.GONE)
                controls.bottomAppBar.visibility = visibility
            }
        })
        controls.playerView.player = DurationAwareSeekPlayer(current)
        val events = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (active()) rotate(0)
            }

            override fun onEvents(player: Player, events: Player.Events) {
                if (active() && events.containsAny(
                        Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED
                    )
                ) {
                    play.setIconResource(if (Util.shouldShowPlayButton(player)) R.drawable.ic_play_arrow_24dp else R.drawable.ic_pause_24dp)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (active()) {
                    controls.muteButton.visibility =
                        if (tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO }) View.VISIBLE else View.GONE
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (active()) controls.playerView.keepScreenOn = isPlaying
            }
        }
        listener = events
        current.addListener(events)
        current.repeatMode = if (mSharedPreferences.getBoolean(Prefs.LOOP_VIDEO, true)) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        current.setMediaSource(media, position)
        setPlaybackSpeed(speed)
        applyMute()
        rotate(0)
        current.playWhenReady = resumePlayback
        current.prepare()
    }

    private fun releasePlayer() {
        val current = player ?: return
        player = null
        position = current.currentPosition
        resumePlayback = current.playWhenReady
        try {
            listener?.let(current::removeListener)
            binding?.playerView?.apply {
                setControllerVisibilityListener(null as PlayerView.ControllerVisibilityListener?)
                keepScreenOn = false
                player = null
            }
        } finally {
            listener = null
            current.release()
        }
    }

    override fun onPause() {
        releasePlayer()
        super.onPause()
    }

    override fun onStop() {
        releasePlayer()
        super.onStop()
    }

    override fun onDestroyView() {
        releasePlayer()
        binding = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(IS_MUTE_STATE, muted)
        outState.putBoolean(PLAYING_STATE, player?.playWhenReady ?: resumePlayback)
        outState.putLong(POSITION_STATE, player?.currentPosition ?: position)
        outState.putInt(PLAYBACK_SPEED_STATE, speed)
        outState.putInt(ROTATION_STATE, rotation)
    }

    private companion object {
        const val IS_MUTE_STATE = "IMS"
        const val PLAYING_STATE = "playing"
        const val POSITION_STATE = "PS"
        const val PLAYBACK_SPEED_STATE = "PSS"
        const val ROTATION_STATE = "RS"
    }
}
