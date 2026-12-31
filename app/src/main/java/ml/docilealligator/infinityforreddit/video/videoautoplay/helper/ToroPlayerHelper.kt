/*
 * Copyright (c) 2017 Nam Nguyen, nam@ene.im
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

package ml.docilealligator.infinityforreddit.video.videoautoplay.helper

import android.os.Handler
import android.os.Looper
import androidx.annotation.CallSuper
import androidx.annotation.FloatRange
import androidx.annotation.RestrictTo
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer
import ml.docilealligator.infinityforreddit.video.videoautoplay.annotations.RemoveIn
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

abstract class ToroPlayerHelper(@JvmField protected val player: ToroPlayer) {
    @JvmField protected var container: Container? = null
    protected val eventListeners by lazy(LazyThreadSafetyMode.NONE) { ToroPlayer.EventListeners() }
    protected val volumeChangeListeners by lazy(LazyThreadSafetyMode.NONE) { ToroPlayer.VolumeChangeListeners() }
    protected val errorListeners by lazy(LazyThreadSafetyMode.NONE) { ToroPlayer.ErrorListeners() }

    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    @JvmField
    protected val internalListener = object : ToroPlayer.EventListener {
        override fun onFirstFrameRendered() {}
        override fun onBuffering() {}

        override fun onPlaying() {
            player.getPlayerView().keepScreenOn = true
        }

        override fun onPaused() {
            player.getPlayerView().keepScreenOn = false
            container?.savePlaybackInfo(player.getPlayerOrder(), player.getCurrentPlaybackInfo())
        }

        override fun onCompleted() {
            container?.savePlaybackInfo(player.getPlayerOrder(), PlaybackInfo.SCRAP)
        }
    }

    private val handler = Handler(Looper.getMainLooper()) { msg ->
        when (msg.what) {
            ToroPlayer.State.STATE_BUFFERING -> {
                internalListener.onBuffering()
                eventListeners.onBuffering()
            }
            ToroPlayer.State.STATE_READY -> if (msg.obj == true) {
                internalListener.onPlaying()
                eventListeners.onPlaying()
            } else {
                internalListener.onPaused()
                eventListeners.onPaused()
            }
            ToroPlayer.State.STATE_END -> {
                internalListener.onCompleted()
                eventListeners.onCompleted()
            }
        }
        true
    }

    fun addPlayerEventListener(listener: ToroPlayer.EventListener) {
        eventListeners.add(listener)
    }

    fun removePlayerEventListener(listener: ToroPlayer.EventListener) {
        eventListeners.remove(listener)
    }

    protected abstract fun initialize(playbackInfo: PlaybackInfo)

    fun initialize(container: Container, playbackInfo: PlaybackInfo) {
        this.container = container
        initialize(playbackInfo)
    }

    abstract fun play()
    abstract fun pause()
    abstract fun isPlaying(): Boolean

    @RemoveIn(version = "3.6.0")
    @Deprecated("Use setVolumeInfo")
    abstract fun setVolume(@FloatRange(from = 0.0, to = 1.0) volume: Float)

    @RemoveIn(version = "3.6.0")
    @Deprecated("Use getVolumeInfo")
    @FloatRange(from = 0.0, to = 1.0)
    abstract fun getVolume(): Float

    abstract fun setVolumeInfo(volumeInfo: VolumeInfo)
    abstract fun getVolumeInfo(): VolumeInfo
    abstract fun getLatestPlaybackInfo(): PlaybackInfo
    abstract fun setPlaybackInfo(playbackInfo: PlaybackInfo)

    @CallSuper
    open fun addOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener) {
        volumeChangeListeners.add(listener)
    }

    @CallSuper
    open fun removeOnVolumeChangeListener(listener: ToroPlayer.OnVolumeChangeListener) {
        volumeChangeListeners.remove(listener)
    }

    @CallSuper
    open fun addErrorListener(listener: ToroPlayer.OnErrorListener) {
        errorListeners.add(listener)
    }

    @CallSuper
    open fun removeErrorListener(listener: ToroPlayer.OnErrorListener) {
        errorListeners.remove(listener)
    }

    protected fun onPlayerStateUpdated(playWhenReady: Boolean, @ToroPlayer.State playbackState: Int) {
        handler.obtainMessage(playbackState, playWhenReady).sendToTarget()
    }

    @CallSuper
    open fun release() {
        handler.removeCallbacksAndMessages(null)
        container = null
    }

    override fun toString() = "ToroLib:Helper{player=$player, container=$container}"
}
