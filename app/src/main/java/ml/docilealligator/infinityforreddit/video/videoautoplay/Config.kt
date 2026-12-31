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
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter

@UnstableApi
class Config internal constructor(
    context: Context?,
    val extensionMode: @DefaultRenderersFactory.ExtensionRendererMode Int,
    val meter: BaseMeter<*>,
    val dataSourceFactory: DataSource.Factory?,
    val mediaSourceBuilder: MediaSourceBuilder,
    val cache: Cache?,
) {
    private val context = context?.applicationContext

    override fun equals(other: Any?) = this === other || other is Config &&
        extensionMode == other.extensionMode && meter == other.meter &&
        mediaSourceBuilder == other.mediaSourceBuilder && cache == other.cache &&
        dataSourceFactory == other.dataSourceFactory

    override fun hashCode(): Int {
        var result = extensionMode
        result = 31 * result + meter.hashCode()
        result = 31 * result + mediaSourceBuilder.hashCode()
        result = 31 * result + cache.hashCode()
        return 31 * result + dataSourceFactory.hashCode()
    }

    fun newBuilder(): Builder = Builder(context)
        .setCache(cache)
        .setExtensionMode(extensionMode)
        .setMediaSourceBuilder(mediaSourceBuilder)
        .setMeter(meter)

    @UnstableApi
    class Builder(context: Context?) {
        @Deprecated("Pass an application context")
        constructor() : this(null)

        private val context = context?.applicationContext
        private var extensionMode = EXTENSION_RENDERER_MODE_OFF
        private var meter: BaseMeter<*>? = null
        private var dataSourceFactory: DataSource.Factory? = null
        private var mediaSourceBuilder = MediaSourceBuilder.DEFAULT
        private var cache: Cache? = null

        fun setExtensionMode(extensionMode: @DefaultRenderersFactory.ExtensionRendererMode Int) =
            apply { this.extensionMode = extensionMode }

        fun setMeter(meter: BaseMeter<*>) = apply { this.meter = meter }

        fun setDataSourceFactory(dataSourceFactory: DataSource.Factory) =
            apply { this.dataSourceFactory = dataSourceFactory }

        fun setMediaSourceBuilder(mediaSourceBuilder: MediaSourceBuilder) =
            apply { this.mediaSourceBuilder = mediaSourceBuilder }

        fun setCache(cache: Cache?) = apply { this.cache = cache }

        fun build(): Config {
            val bandwidthMeter = meter ?: BaseMeter(
                DefaultBandwidthMeter.Builder(requireNotNull(context) { "Supply a context or meter" }).build()
            ).also { meter = it }
            return Config(context, extensionMode, bandwidthMeter, dataSourceFactory, mediaSourceBuilder, cache)
        }
    }
}
