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
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MediaSourceEventListener
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.utils.APIUtils

@UnstableApi
open class DefaultExoCreator(
    private val toro: ToroExo,
    config: Config,
) : ExoCreator, MediaSourceEventListener {
    constructor(context: Context, config: Config) : this(ToroExo.with(context), config)

    private val mediaSourceBuilder = config.mediaSourceBuilder
    private val renderersFactory = DefaultRenderersFactory(toro.context)
        .setExtensionRendererMode(config.extensionMode)
    private val mediaDataSourceFactory: DataSource.Factory
    private val manifestDataSourceFactory: DataSource.Factory

    init {
        // DASH and SmoothStreaming manifests otherwise bypass the injected OkHttp media client.
        val testHttp = NetworkModule.testRouting?.let { OkHttpDataSource.Factory(NetworkModule.clientBuilder().build()) }
        manifestDataSourceFactory = testHttp ?: DefaultDataSource.Factory(toro.context)
        val base = config.dataSourceFactory ?: testHttp ?: DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent(APIUtils.USER_AGENT)
        mediaDataSourceFactory = config.cache?.let {
            CacheDataSource.Factory().setCache(it).setUpstreamDataSourceFactory(base)
        } ?: DefaultDataSource.Factory(toro.context, base)
    }

    override fun equals(other: Any?): Boolean = this === other ||
        other is DefaultExoCreator && javaClass == other.javaClass && toro == other.toro &&
        mediaSourceBuilder == other.mediaSourceBuilder && renderersFactory == other.renderersFactory &&
        mediaDataSourceFactory == other.mediaDataSourceFactory &&
        manifestDataSourceFactory == other.manifestDataSourceFactory

    override fun hashCode(): Int {
        var result = toro.hashCode()
        result = 31 * result + mediaSourceBuilder.hashCode()
        result = 31 * result + renderersFactory.hashCode()
        result = 31 * result + mediaDataSourceFactory.hashCode()
        return 31 * result + manifestDataSourceFactory.hashCode()
    }

    override fun getContext(): Context = toro.context

    override fun createPlayer(): ExoPlayer = ToroExoPlayer(
        toro.context,
        renderersFactory,
        DefaultTrackSelector(toro.context),
        DefaultLoadControl(),
        DefaultBandwidthMeter.Builder(toro.context).build(),
        Util.getCurrentOrMainLooper(),
    ).player

    override fun reusePlayer(player: ExoPlayer) {}

    override fun createMediaSource(uri: Uri, fileExt: String?): MediaSource =
        mediaSourceBuilder.buildMediaSource(
            toro.context, uri, fileExt, Handler(Util.getCurrentOrMainLooper()),
            manifestDataSourceFactory, mediaDataSourceFactory, this,
        )

    override fun createPlayable(uri: Uri, fileExt: String?): Playable = PlayableImpl(this, uri, fileExt)
}
