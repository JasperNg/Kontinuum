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

import java.util.TreeMap
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroUtil.visibleAreaOffset
import ml.docilealligator.infinityforreddit.video.videoautoplay.annotations.Sorted
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

interface PlayerSelector {
    @JvmSuppressWildcards
    fun select(container: Container, @Sorted items: List<ToroPlayer>): Collection<ToroPlayer>
    fun reverse(): PlayerSelector

    companion object {
        @JvmField val TAG = "ToroLib:Selector"

        @JvmField
        val DEFAULT: PlayerSelector = object : PlayerSelector {
            override fun select(container: Container, items: List<ToroPlayer>) = items.take(1)
            override fun reverse() = DEFAULT_REVERSE
        }

        @JvmField
        val DEFAULT_REVERSE: PlayerSelector = object : PlayerSelector {
            override fun select(container: Container, items: List<ToroPlayer>) = items.takeLast(1)
            override fun reverse() = DEFAULT
        }

        @JvmField
        val BY_AREA: PlayerSelector = object : PlayerSelector {
            override fun select(container: Container, items: List<ToroPlayer>): Collection<ToroPlayer> {
                // At equal visible areas the later item replaces the earlier one.
                val areas = TreeMap<Float, ToroPlayer>(reverseOrder())
                for (item in items) {
                    if (!areas.containsValue(item)) areas[visibleAreaOffset(item, container)] = item
                }
                return listOfNotNull(areas.firstEntry()?.value)
            }

            override fun reverse(): PlayerSelector = this
        }

        @JvmField
        val NONE: PlayerSelector = object : PlayerSelector {
            override fun select(container: Container, items: List<ToroPlayer>) = emptyList<ToroPlayer>()
            override fun reverse(): PlayerSelector = this
        }
    }
}
