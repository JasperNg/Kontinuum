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

import android.content.Context
import android.os.Looper
import androidx.annotation.CallSuper
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.trackselection.TrackSelector
import androidx.media3.exoplayer.upstream.BandwidthMeter
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_BACK_INCREMENT_MS
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_FORWARD_INCREMENT_MS
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo

@OptIn(UnstableApi::class)
open class ToroExoPlayer(val player: ExoPlayer) {
    val durationAwareSeekPlayer: Player = DurationAwareSeekPlayer(player)
    val volumeInfo = VolumeInfo(false, 1f)
    private var listeners: ToroPlayer.VolumeChangeListeners? = null

    constructor(
        context: Context,
        renderersFactory: RenderersFactory,
        trackSelector: TrackSelector,
        loadControl: LoadControl,
        bandwidthMeter: BandwidthMeter,
        looper: Looper,
    ) : this(
        ExoPlayer.Builder(context)
            .setRenderersFactory(renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setBandwidthMeter(bandwidthMeter)
            .setLooper(looper)
            .setSeekBackIncrementMs(VIDEO_SEEK_BACK_INCREMENT_MS)
            .setSeekForwardIncrementMs(VIDEO_SEEK_FORWARD_INCREMENT_MS)
            .build()
    )

    fun addOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener) {
        val current = listeners ?: ToroPlayer.VolumeChangeListeners().also { listeners = it }
        current.add(listener)
    }

    fun removeOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener) {
        listeners?.remove(listener)
    }

    fun clearOnVolumeChangeListener() {
        listeners?.clear()
    }

    @CallSuper
    open fun setVolume(audioVolume: Float) {
        setVolumeInfo(VolumeInfo(audioVolume == 0f, audioVolume))
    }

    fun setVolumeInfo(volumeInfo: VolumeInfo): Boolean {
        if (this.volumeInfo == volumeInfo) return false
        this.volumeInfo.setTo(volumeInfo.isMute, volumeInfo.volume)
        player.volume = if (volumeInfo.isMute) 0f else volumeInfo.volume
        listeners?.onVolumeChanged(volumeInfo)
        return true
    }
}
