/*
 * Copyright (c) 2018 Nam Nguyen, nam@ene.im
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ml.docilealligator.infinityforreddit.video.videoautoplay

import android.net.Uri
import androidx.annotation.CallSuper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.ui.PlayerView
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo

@OptIn(UnstableApi::class)
@Suppress("OVERRIDE_DEPRECATION")
open class PlayableImpl internal constructor(
    protected val creator: ExoCreator,
    protected val mediaUri: Uri,
    protected val fileExt: String?,
) : Playable {
    private val resume = PlaybackInfo()
    protected val listeners = Playable.EventListeners()
    protected val volumeChangeListeners = ToroPlayer.VolumeChangeListeners()
    protected val errorListeners = ToroPlayer.ErrorListeners()
    internal var player: ToroExoPlayer? = null
        private set
    protected var mediaSource: MediaSource? = null
    private var sourcePrepared = false

    @CallSuper
    override fun prepare(prepareSource: Boolean) {
        if (prepareSource) {
            ensureMediaSource()
            ensurePlayerView()
        }
    }

    override var playerView: PlayerView? = null
        @CallSuper set(value) {
            if (field === value) return
            if (value == null) {
                field?.player = null
            } else {
                player?.let { PlayerView.switchTargetView(it.durationAwareSeekPlayer, field, value) }
            }
            field = value
        }

    @CallSuper
    override fun play() {
        ensureMediaSource()
        ensurePlayerView()
        requireNotNull(player).player.playWhenReady = true
    }

    @CallSuper
    override fun pause() {
        player?.player?.playWhenReady = false
    }

    @CallSuper
    override fun reset() {
        resume.reset()
        stopAndClear()
    }

    private fun stopAndClear() {
        player?.let {
            it.setVolumeInfo(VolumeInfo(false, 1f))
            it.player.stop()
            it.player.clearMediaItems()
        }
        mediaSource = null
        sourcePrepared = false
    }

    private fun pool() = ToroExo.with(requireNotNull(creator.getContext()) { "ExoCreator has no Context" })

    @CallSuper
    override fun release() {
        playerView = null
        stopAndClear()
        player?.let {
            it.player.removeListener(listeners)
            it.removeOnVolumeChangeListener(volumeChangeListeners)
            if (!pool().releasePlayer(creator, it.player)) it.player.release()
        }
        player = null
    }

    override var playbackInfo: PlaybackInfo
        @CallSuper get() {
            updatePlaybackInfo()
            return PlaybackInfo(resume)
        }
        @CallSuper set(value) {
            resume.resumeWindow = value.resumeWindow
            resume.resumePosition = value.resumePosition
            setVolumeInfo(value.volumeInfo)
            player?.let(::applyResumePoint)
        }

    final override fun addEventListener(listener: Playable.EventListener) {
        listeners.add(listener)
    }

    final override fun removeEventListener(listener: Playable.EventListener) {
        listeners.remove(listener)
    }

    @CallSuper
    override fun setVolume(volume: Float) {
        resume.volumeInfo.setTo(volume == 0f, volume)
        player?.setVolumeInfo(resume.volumeInfo)
    }

    @CallSuper
    override fun getVolume(): Float = player?.player?.volume ?: resume.volumeInfo.volume

    override fun setVolumeInfo(volumeInfo: VolumeInfo): Boolean {
        if (resume.volumeInfo == volumeInfo) return false
        resume.volumeInfo.setTo(volumeInfo.isMute, volumeInfo.volume)
        player?.setVolumeInfo(resume.volumeInfo)
        return true
    }

    override fun getVolumeInfo(): VolumeInfo = resume.volumeInfo

    override var parameters: PlaybackParameters?
        get() = player?.player?.playbackParameters
        set(value) {
            player?.player?.playbackParameters = value ?: PlaybackParameters.DEFAULT
        }

    override fun addOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener) {
        volumeChangeListeners.add(listener)
    }

    override fun removeOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener?) {
        if (listener != null) volumeChangeListeners.remove(listener)
    }

    override fun isPlaying(): Boolean {
        val current = player?.player ?: return false
        return current.playWhenReady && current.playbackState != Player.STATE_IDLE &&
            current.playbackState != Player.STATE_ENDED
    }

    override fun isEnded() = player?.player?.playbackState == Player.STATE_ENDED

    override fun addErrorListener(listener: ToroPlayer.OnErrorListener) {
        errorListeners.add(listener)
    }

    override fun removeErrorListener(listener: ToroPlayer.OnErrorListener?) {
        if (listener != null) errorListeners.remove(listener)
    }

    protected fun updatePlaybackInfo() {
        val current = player ?: return
        val exo = current.player
        if (exo.playbackState == Player.STATE_IDLE) return
        resume.resumeWindow = exo.currentMediaItemIndex
        resume.resumePosition = if (exo.isCurrentMediaItemSeekable) {
            exo.currentPosition.coerceAtLeast(0)
        } else PlaybackInfo.TIME_UNSET
        resume.volumeInfo = ToroExo.getVolumeInfo(current)
    }

    private fun ensurePlayerView() {
        val view = playerView ?: return
        val target = player?.durationAwareSeekPlayer ?: return
        if (view.player !== target) view.player = target
    }

    private fun ensureMediaSource() {
        if (sourcePrepared) {
            val state = player?.player?.playbackState
            if (state == Player.STATE_IDLE || state == Player.STATE_ENDED) {
                mediaSource = null
                sourcePrepared = false
            }
        }
        val source = mediaSource ?: creator.createMediaSource(mediaUri, fileExt).also {
            sourcePrepared = false
            mediaSource = it
        }
        if (sourcePrepared) return

        val current = player ?: pool().requestPlayer(creator).also {
            player = it
            it.addOnVolumeChangeListener(volumeChangeListeners)
            it.player.addListener(listeners)
        }
        applyResumePoint(current)
        beforePrepareMediaSource()
        current.player.setMediaSource(source, resume.resumeWindow == C.INDEX_UNSET)
        current.player.prepare()
        sourcePrepared = true
    }

    private fun applyResumePoint(current: ToroExoPlayer) {
        current.setVolumeInfo(resume.volumeInfo)
        if (resume.resumeWindow != C.INDEX_UNSET) {
            current.player.seekTo(resume.resumeWindow, resume.resumePosition)
        }
    }

    protected open fun beforePrepareMediaSource() {}
}
