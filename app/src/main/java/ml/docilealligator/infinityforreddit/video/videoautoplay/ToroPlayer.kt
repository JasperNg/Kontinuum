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

package ml.docilealligator.infinityforreddit.video.videoautoplay

import android.view.View
import androidx.annotation.IntDef
import java.util.concurrent.CopyOnWriteArraySet
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

interface ToroPlayer {
    fun getPlayerView(): View
    fun getCurrentPlaybackInfo(): PlaybackInfo
    fun initialize(container: Container, playbackInfo: PlaybackInfo)
    fun play()
    fun pause()
    fun isPlaying(): Boolean
    fun release()
    fun wantsToPlay(): Boolean
    fun getPlayerOrder(): Int

    interface EventListener {
        fun onFirstFrameRendered()
        fun onBuffering()
        fun onPlaying()
        fun onPaused()
        fun onCompleted()
    }

    fun interface OnVolumeChangeListener {
        fun onVolumeChanged(volumeInfo: VolumeInfo)
    }

    fun interface OnErrorListener {
        fun onError(error: Exception)
    }

    class EventListeners : CopyOnWriteArraySet<EventListener>(), EventListener {
        override fun onFirstFrameRendered() = forEach { it.onFirstFrameRendered() }
        override fun onBuffering() = forEach { it.onBuffering() }
        override fun onPlaying() = forEach { it.onPlaying() }
        override fun onPaused() = forEach { it.onPaused() }
        override fun onCompleted() = forEach { it.onCompleted() }
    }

    class ErrorListeners : CopyOnWriteArraySet<OnErrorListener>(), OnErrorListener {
        override fun onError(error: Exception) = forEach { it.onError(error) }
    }

    class VolumeChangeListeners : CopyOnWriteArraySet<OnVolumeChangeListener>(), OnVolumeChangeListener {
        override fun onVolumeChanged(volumeInfo: VolumeInfo) = forEach { it.onVolumeChanged(volumeInfo) }
    }

    @Retention(AnnotationRetention.SOURCE)
    @IntDef(State.STATE_IDLE, State.STATE_BUFFERING, State.STATE_READY, State.STATE_END)
    annotation class State {
        companion object {
            const val STATE_IDLE = 1
            const val STATE_BUFFERING = 2
            const val STATE_READY = 3
            const val STATE_END = 4
        }
    }
}
