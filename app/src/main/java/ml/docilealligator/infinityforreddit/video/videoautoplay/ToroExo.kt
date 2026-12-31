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

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.annotation.RestrictTo
import androidx.annotation.StringRes
import androidx.core.util.Pools
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import java.net.CookieHandler
import java.net.CookieManager
import java.net.CookiePolicy
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo

@UnstableApi
class ToroExo private constructor(val context: Context) {
    private val creators = HashMap<Config, ExoCreator>()
    private val playerPools = HashMap<ExoCreator, Pools.Pool<ExoPlayer>>()
    val defaultConfig: Config by lazy { Config.Builder(context).build() }
    val defaultCreator: ExoCreator get() = getCreator(defaultConfig)

    init {
        CookieHandler.setDefault(CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER))
    }

    fun getCreator(config: Config): ExoCreator =
        creators.getOrPut(config) { DefaultExoCreator(this, config) }

    fun requestPlayer(creator: ExoCreator): ToroExoPlayer {
        val player = getPool(creator).acquire()?.also(creator::reusePlayer) ?: creator.createPlayer()
        return ToroExoPlayer(player)
    }

    fun releasePlayer(creator: ExoCreator, player: ExoPlayer) = getPool(creator).release(player)

    fun cleanUp() {
        for (pool in playerPools.values) {
            while (true) {
                val player = pool.acquire() ?: break
                player.release()
            }
        }
        playerPools.clear()
    }

    private fun getPool(creator: ExoCreator) =
        playerPools.getOrPut(creator) { Pools.SimplePool(MAX_POOL_SIZE) }

    internal fun getString(@StringRes resId: Int, vararg params: Any): String =
        if (params.isEmpty()) context.getString(resId) else context.getString(resId, *params)

    companion object {
        private val MAX_POOL_SIZE = maxOf(Build.VERSION.SDK_INT / 6, Runtime.getRuntime().availableProcessors())

        @SuppressLint("StaticFieldLeak")
        @Volatile private var instance: ToroExo? = null

        @JvmStatic
        fun with(context: Context): ToroExo = instance ?: synchronized(this) {
            instance ?: ToroExo(context.applicationContext).also { instance = it }
        }

        @JvmStatic
        @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
        fun setVolumeInfo(player: ToroExoPlayer, volumeInfo: VolumeInfo) {
            player.setVolumeInfo(volumeInfo)
        }

        @JvmStatic
        @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
        fun getVolumeInfo(player: ToroExoPlayer) = VolumeInfo(player.volumeInfo)
    }
}
