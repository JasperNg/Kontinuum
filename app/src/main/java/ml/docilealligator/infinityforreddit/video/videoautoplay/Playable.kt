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

import androidx.annotation.FloatRange
import androidx.annotation.OptIn
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.metadata.MetadataOutput
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.ui.PlayerView
import java.util.concurrent.CopyOnWriteArraySet
import ml.docilealligator.infinityforreddit.video.videoautoplay.annotations.RemoveIn
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo

@OptIn(UnstableApi::class)
interface Playable {
    fun prepare(prepareSource: Boolean)
    var playerView: PlayerView?
    fun play()
    fun pause()
    fun reset()
    fun release()
    var playbackInfo: PlaybackInfo
    fun addEventListener(listener: EventListener)
    fun removeEventListener(listener: EventListener)
    fun addOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener)
    fun removeOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener?)
    fun isPlaying(): Boolean
    fun isEnded(): Boolean

    @RemoveIn(version = "3.6.0")
    @Deprecated("Use setVolumeInfo")
    fun setVolume(@FloatRange(from = 0.0, to = 1.0) volume: Float)

    @RemoveIn(version = "3.6.0")
    @Deprecated("Use getVolumeInfo")
    @FloatRange(from = 0.0, to = 1.0)
    fun getVolume(): Float

    fun setVolumeInfo(volumeInfo: VolumeInfo): Boolean
    fun getVolumeInfo(): VolumeInfo
    var parameters: PlaybackParameters?
    fun addErrorListener(listener: ToroPlayer.OnErrorListener)
    fun removeErrorListener(listener: ToroPlayer.OnErrorListener?)

    @UnstableApi
    interface EventListener : Player.Listener, TextOutput, MetadataOutput {
        @Suppress("OVERRIDE_DEPRECATION")
        override fun onCues(cues: List<Cue>) {}
        override fun onCues(cueGroup: CueGroup) {}
        override fun onMetadata(metadata: Metadata) {}
    }

    @UnstableApi
    open class DefaultEventListener : EventListener

    @UnstableApi
    open class EventListeners : CopyOnWriteArraySet<EventListener>(), EventListener {
        override fun onEvents(player: Player, events: Player.Events) =
            forEach { it.onEvents(player, events) }

        override fun onVideoSizeChanged(videoSize: VideoSize) =
            forEach { it.onVideoSizeChanged(videoSize) }

        override fun onRenderedFirstFrame() =
            forEach { it.onRenderedFirstFrame() }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) =
            forEach { it.onTimelineChanged(timeline, reason) }

        override fun onTracksChanged(tracks: Tracks) =
            forEach { it.onTracksChanged(tracks) }

        override fun onIsLoadingChanged(isLoading: Boolean) =
            forEach { it.onIsLoadingChanged(isLoading) }

        override fun onPlaybackStateChanged(playbackState: Int) =
            forEach { it.onPlaybackStateChanged(playbackState) }

        override fun onRepeatModeChanged(repeatMode: Int) =
            forEach { it.onRepeatModeChanged(repeatMode) }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) =
            forEach { it.onShuffleModeEnabledChanged(shuffleModeEnabled) }

        override fun onPlayerError(error: PlaybackException) =
            forEach { it.onPlayerError(error) }

        override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) =
            forEach { it.onPositionDiscontinuity(oldPosition, newPosition, reason) }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) =
            forEach { it.onPlaybackParametersChanged(playbackParameters) }

        override fun onCues(cueGroup: CueGroup) =
            forEach { it.onCues(cueGroup) }

        override fun onMetadata(metadata: Metadata) =
            forEach { it.onMetadata(metadata) }
    }
}
