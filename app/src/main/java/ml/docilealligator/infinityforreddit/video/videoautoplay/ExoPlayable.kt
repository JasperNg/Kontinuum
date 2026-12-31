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
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.source.BehindLiveWindowException
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.trackselection.MappingTrackSelector.MappedTrackInfo.RENDERER_SUPPORT_UNSUPPORTED_TRACKS
import androidx.media3.ui.PlayerView
import com.google.common.collect.ImmutableList
import ml.docilealligator.infinityforreddit.R

@OptIn(UnstableApi::class)
open class ExoPlayable(creator: ExoCreator, uri: Uri, fileExt: String?) :
    PlayableImpl(creator, uri, fileExt) {
    private val listener = Listener()
    @JvmField protected var inErrorState = false
    @JvmField protected var lastSeenTrackGroupArray: ImmutableList<Tracks.Group>? = null

    private fun clearErrorState() {
        lastSeenTrackGroupArray = null
        inErrorState = false
    }

    override fun prepare(prepareSource: Boolean) {
        addEventListener(listener)
        super.prepare(prepareSource)
        clearErrorState()
    }

    override var playerView: PlayerView?
        get() = super.playerView
        set(value) {
            if (value !== super.playerView) clearErrorState()
            super.playerView = value
        }

    override fun reset() {
        super.reset()
        clearErrorState()
    }

    override fun release() {
        removeEventListener(listener)
        super.release()
        clearErrorState()
    }

    protected open fun onErrorMessage(message: String) {
        if (errorListeners.isNotEmpty()) {
            errorListeners.onError(RuntimeException(message))
        } else {
            playerView?.let { Toast.makeText(it.context, message, Toast.LENGTH_SHORT).show() }
        }
    }

    private inner class Listener : Playable.DefaultEventListener() {
        override fun onTracksChanged(tracks: Tracks) {
            val groups = tracks.groups
            if (groups === lastSeenTrackGroupArray) return
            lastSeenTrackGroupArray = groups
            val selector = player?.player?.trackSelector as? DefaultTrackSelector ?: return
            val info = selector.currentMappedTrackInfo ?: return
            val context = creator.getContext() ?: playerView?.context ?: return
            if (info.getTypeSupport(C.TRACK_TYPE_VIDEO) == RENDERER_SUPPORT_UNSUPPORTED_TRACKS) {
                onErrorMessage(context.getString(R.string.error_unsupported_video))
            }
            if (info.getTypeSupport(C.TRACK_TYPE_AUDIO) == RENDERER_SUPPORT_UNSUPPORTED_TRACKS) {
                onErrorMessage(context.getString(R.string.error_unsupported_audio))
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            inErrorState = true
            if (isBehindLiveWindow(error)) super@ExoPlayable.reset() else updatePlaybackInfo()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (inErrorState) updatePlaybackInfo()
        }
    }

    companion object {
        @JvmStatic
        fun isBehindLiveWindow(error: PlaybackException): Boolean {
            if (error is ExoPlaybackException && error.type != ExoPlaybackException.TYPE_SOURCE) return false
            var cause = error.cause
            while (cause != null) {
                if (cause is BehindLiveWindowException) return true
                cause = cause.cause
            }
            return false
        }
    }
}
