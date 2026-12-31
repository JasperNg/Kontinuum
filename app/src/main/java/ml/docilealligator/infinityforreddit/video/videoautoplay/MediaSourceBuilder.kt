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
import android.net.Uri
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util.inferContentType
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.DefaultDashChunkSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.smoothstreaming.DefaultSsChunkSource
import androidx.media3.exoplayer.smoothstreaming.SsMediaSource
import androidx.media3.exoplayer.source.LoopingMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MediaSourceEventListener
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import ml.docilealligator.infinityforreddit.video.RefusedPlaylistLoadErrorPolicy

@OptIn(UnstableApi::class)
fun interface MediaSourceBuilder {
    fun buildMediaSource(
        context: Context,
        uri: Uri,
        fileExt: String?,
        handler: Handler?,
        manifestDataSourceFactory: DataSource.Factory,
        mediaDataSourceFactory: DataSource.Factory,
        listener: MediaSourceEventListener?,
    ): MediaSource

    companion object {
        @JvmField
        val DEFAULT = MediaSourceBuilder { _, uri, ext, handler, manifest, media, listener ->
            val item = MediaItem.fromUri(uri)
            val type = inferContentType(if (ext.isNullOrEmpty()) uri else Uri.parse(".$ext"))
            val source = when (type) {
                C.CONTENT_TYPE_SS -> SsMediaSource.Factory(DefaultSsChunkSource.Factory(media), manifest)
                    .createMediaSource(item)
                C.CONTENT_TYPE_DASH -> DashMediaSource.Factory(DefaultDashChunkSource.Factory(media), manifest)
                    .setLoadErrorHandlingPolicy(RefusedPlaylistLoadErrorPolicy())
                    .createMediaSource(item)
                C.CONTENT_TYPE_HLS -> HlsMediaSource.Factory(media)
                    .setLoadErrorHandlingPolicy(RefusedPlaylistLoadErrorPolicy())
                    .createMediaSource(item)
                C.CONTENT_TYPE_OTHER -> ProgressiveMediaSource.Factory(media).createMediaSource(item)
                else -> error("Unsupported type: $type")
            }
            if (handler != null && listener != null) source.addEventListener(handler, listener)
            source
        }

        @Suppress("DEPRECATION")
        @JvmField
        val LOOPING = MediaSourceBuilder { context, uri, ext, handler, manifest, media, listener ->
            LoopingMediaSource(DEFAULT.buildMediaSource(context, uri, ext, handler, manifest, media, listener))
        }
    }
}
