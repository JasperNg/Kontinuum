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
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import ml.docilealligator.infinityforreddit.video.videoautoplay.annotations.RemoveIn
import ml.docilealligator.infinityforreddit.video.videoautoplay.helper.ToroPlayerHelper
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

@OptIn(UnstableApi::class)
@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
open class ExoPlayerViewHelper(
    player: ToroPlayer,
    private val playable: ExoPlayable,
) : ToroPlayerHelper(player) {
    private val listeners = MyEventListeners()

    init {
        require(player.getPlayerView() is PlayerView) { "Require non-null PlayerView" }
    }

    @RemoveIn(version = "3.6.0")
    @Deprecated("Use ExoPlayerViewHelper(player, uri)")
    constructor(container: Container, player: ToroPlayer, uri: Uri) : this(player, uri)

    @JvmOverloads
    constructor(player: ToroPlayer, uri: Uri, fileExt: String? = null) :
        this(player, uri, fileExt, ToroExo.with(player.getPlayerView().context).defaultCreator)

    constructor(player: ToroPlayer, uri: Uri, fileExt: String?, config: Config) :
        this(player, uri, fileExt, ToroExo.with(player.getPlayerView().context).getCreator(config))

    constructor(player: ToroPlayer, uri: Uri, fileExt: String?, creator: ExoCreator) :
        this(player, ExoPlayable(creator, uri, fileExt))

    override fun initialize(playbackInfo: PlaybackInfo) {
        playable.playbackInfo = playbackInfo
        playable.addEventListener(listeners)
        playable.addErrorListener(errorListeners)
        playable.addOnVolumeChangeListener(volumeChangeListeners)
        playable.prepare(prepareSource = false)
        playable.playerView = player.getPlayerView() as PlayerView
    }

    override fun release() {
        super.release()
        playable.playerView = null
        playable.removeOnVolumeChangeListener(volumeChangeListeners)
        playable.removeErrorListener(errorListeners)
        playable.removeEventListener(listeners)
        playable.release()
    }

    override fun play() = playable.play()
    override fun pause() = playable.pause()
    override fun isPlaying() = playable.isPlaying()
    fun isEnded() = playable.isEnded()
    override fun setVolume(volume: Float) = playable.setVolume(volume)
    override fun getVolume() = playable.getVolume()

    override fun setVolumeInfo(volumeInfo: VolumeInfo) {
        playable.setVolumeInfo(volumeInfo)
    }

    override fun getVolumeInfo() = playable.getVolumeInfo()
    override fun getLatestPlaybackInfo() = playable.playbackInfo

    override fun setPlaybackInfo(playbackInfo: PlaybackInfo) {
        playable.playbackInfo = playbackInfo
    }

    fun addEventListener(listener: Playable.EventListener?) {
        if (listener != null) listeners.add(listener)
    }

    fun removeEventListener(listener: Playable.EventListener?) {
        if (listener != null) listeners.remove(listener)
    }

    fun getPlayer(): ExoPlayer = requireNotNull(playable.player) { "Playback has not started" }.player

    private inner class MyEventListeners : Playable.EventListeners() {
        override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
            onPlayerStateUpdated(playWhenReady, playbackState)
            super.onPlayerStateChanged(playWhenReady, playbackState)
        }

        override fun onRenderedFirstFrame() {
            super.onRenderedFirstFrame()
            internalListener.onFirstFrameRendered()
            eventListeners.onFirstFrameRendered()
        }
    }
}
