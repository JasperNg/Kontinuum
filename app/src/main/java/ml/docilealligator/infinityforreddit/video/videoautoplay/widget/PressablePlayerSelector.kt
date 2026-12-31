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

import android.view.View
import android.view.View.OnLongClickListener
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.NO_POSITION
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicInteger
import ml.docilealligator.infinityforreddit.video.videoautoplay.PlayerSelector
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer
import ml.docilealligator.infinityforreddit.video.videoautoplay.annotations.Beta
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Common.allowsToPlay

@Beta
open class PressablePlayerSelector internal constructor(
    @JvmField protected val weakContainer: WeakReference<Container>,
    @JvmField protected val delegate: PlayerSelector,
) : PlayerSelector, OnLongClickListener {
    @JvmField protected val toPlay = AtomicInteger(NO_POSITION)
    @JvmField protected val toPause = AtomicInteger(NO_POSITION)

    @JvmOverloads
    constructor(container: Container, delegate: PlayerSelector = PlayerSelector.DEFAULT) :
        this(WeakReference(container), delegate)

    override fun onLongClick(v: View): Boolean {
        val container = weakContainer.get() ?: return false
        toPause.set(NO_POSITION)
        val holder = container.findContainingViewHolder(v)
        if (holder !is ToroPlayer || !allowsToPlay(holder)) return false
        return requestPlay(container, holder.absoluteAdapterPosition)
    }

    override fun select(container: Container, items: List<ToroPlayer>): Collection<ToroPlayer> {
        if (container !== weakContainer.get()) return emptyList()
        val paused = if (toPause.get() >= 0) {
            items.firstOrNull { it.getPlayerOrder() == toPause.get() }
                .also { if (it == null) toPause.set(NO_POSITION) }
        } else null

        if (toPlay.get() >= 0) {
            val player = items.firstOrNull { it.getPlayerOrder() == toPlay.get() }
            if (player != null && allowsToPlay(player)) return listOf(player)
        }
        toPlay.set(NO_POSITION)
        val selected = delegate.select(container, items)
        return if (paused == null) selected else selected.toMutableList().apply { remove(paused) }
    }

    override fun reverse(): PlayerSelector = PressablePlayerSelector(weakContainer, delegate.reverse())

    fun toPlay(position: Int): Boolean {
        if (toPause.get() == position) toPause.set(NO_POSITION)
        return requestPlay(weakContainer.get() ?: return false, position)
    }

    private fun requestPlay(container: Container, position: Int): Boolean {
        if (position == toPlay.getAndSet(position)) return false
        container.onScrollStateChanged(RecyclerView.SCROLL_STATE_IDLE)
        return true
    }

    fun toPause(position: Int) {
        toPlay.set(NO_POSITION)
        toPause.set(position)
    }
}
