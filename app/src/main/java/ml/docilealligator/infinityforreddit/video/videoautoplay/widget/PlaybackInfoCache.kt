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

package ml.docilealligator.infinityforreddit.video.videoautoplay.widget

import android.annotation.SuppressLint
import android.util.SparseArray
import androidx.recyclerview.widget.RecyclerView
import java.util.TreeMap
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo

@SuppressLint("UseSparseArrays")
internal class PlaybackInfoCache(private val container: Container) : RecyclerView.AdapterDataObserver() {
    // Attached holders use adapter positions. Detached ones need a stable media key.
    private val coldCache = HashMap<Any?, PlaybackInfo?>()
    private var hotCache: TreeMap<Int, PlaybackInfo>? = null
    private val keysByOrder = TreeMap<Int, Any?>()
    val savedOrders: List<Int> get() = keysByOrder.keys.toList()

    fun onAttach() {
        hotCache = TreeMap()
    }

    fun onDetach() {
        hotCache = null
        keysByOrder.clear()
    }

    fun onPlayerAttached(player: ToroPlayer) {
        val order = player.getPlayerOrder()
        val key = getKey(order)
        if (key != null) keysByOrder[order] = key
        val cached = key?.let(coldCache::get)
        val info = if (cached == null || cached === PlaybackInfo.SCRAP) {
            container.playerInitializer.initPlaybackInfo(order).also {
                if (key != null) coldCache[key] = it
            }
        } else cached
        hotCache?.put(order, info)
    }

    fun onPlayerDetached(player: ToroPlayer) {
        val order = player.getPlayerOrder()
        val info = hotCache?.remove(order) ?: return
        getKey(order)?.let { coldCache[it] = info }
    }

    override fun onChanged() = invalidate { true }

    override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
        if (itemCount > 0) invalidate { it in positionStart until positionStart + itemCount }
    }

    private inline fun invalidate(affected: (Int) -> Boolean) {
        if (container.cacheManager != null) {
            for (entry in keysByOrder.entries) {
                if (!affected(entry.key)) continue
                val key = getKey(entry.key)
                coldCache[key] = PlaybackInfo.SCRAP
                entry.setValue(key)
            }
        }
        hotCache?.entries?.forEach { if (affected(it.key)) it.setValue(PlaybackInfo.SCRAP) }
    }

    override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
        if (itemCount > 0) remap({ it >= positionStart }) { it + itemCount }
    }

    override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
        if (itemCount == 0) return
        val end = positionStart + itemCount
        hotCache?.subMap(positionStart, end)?.clear()
        remap({ it >= end }) { it - itemCount }
    }

    override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) {
        if (fromPosition == toPosition) return
        val low = minOf(fromPosition, toPosition)
        val high = maxOf(fromPosition, toPosition)
        val shift = if (fromPosition < toPosition) -1 else 1
        remap({ it in low..high }) { if (it == low) high else it + shift }
    }

    // Remove all affected entries before writing any destinations, since the ranges can overlap.
    private inline fun remap(affected: (Int) -> Boolean, destination: (Int) -> Int) {
        if (container.cacheManager != null) {
            val moved = keysByOrder.keys.filter { affected(it) }.associateWith {
                coldCache.remove(keysByOrder[it])
            }
            for ((order, info) in moved) coldCache[getKey(destination(order))] = info
            for (order in moved.keys) keysByOrder[order] = getKey(order)
        }
        hotCache?.let { cache ->
            val moved = cache.keys.filter { affected(it) }.associateWith { cache.remove(it) }
            for ((order, info) in moved) if (info != null) cache[destination(order)] = info
        }
    }

    private fun getKey(position: Int): Any? =
        if (position == RecyclerView.NO_POSITION) null else container.cacheManager?.getKeyForOrder(position)

    fun getPlaybackInfo(position: Int): PlaybackInfo {
        val info = hotCache?.get(position) ?: getKey(position)?.let(coldCache::get)
        return if (info == null || info === PlaybackInfo.SCRAP) container.playerInitializer.initPlaybackInfo(position) else info
    }

    fun savePlaybackInfo(position: Int, playbackInfo: PlaybackInfo) {
        hotCache?.put(position, playbackInfo)
        getKey(position)?.let { coldCache[it] = playbackInfo }
    }

    fun saveStates(): SparseArray<PlaybackInfo> {
        val states = SparseArray<PlaybackInfo>()
        if (container.cacheManager != null) {
            for ((order, key) in keysByOrder) states.put(order, coldCache[key])
        } else {
            hotCache?.forEach { (order, info) -> states.put(order, info) }
        }
        return states
    }

    fun restoreStates(savedStates: SparseArray<*>) {
        for (i in 0 until savedStates.size()) {
            val order = savedStates.keyAt(i)
            keysByOrder[order] = getKey(order)
            val info = savedStates.valueAt(i) as? PlaybackInfo ?: continue
            savePlaybackInfo(order, info)
        }
    }

    fun clearCache() {
        coldCache.clear()
        hotCache?.clear()
    }
}
