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

package ml.docilealligator.infinityforreddit.video.videoautoplay.widget

import android.graphics.Point
import android.graphics.Rect
import androidx.annotation.RestrictTo
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer

@RestrictTo(RestrictTo.Scope.LIBRARY)
internal object Common {
    private val visibleRect = Rect()
    private val origin = Point()
    val ORDER_COMPARATOR = compareBy(ToroPlayer::getPlayerOrder)

    fun allowsToPlay(player: ToroPlayer): Boolean {
        if (player !is RecyclerView.ViewHolder || player.itemView.parent == null) return false
        visibleRect.setEmpty()
        origin.set(0, 0)
        return player.getPlayerView().getGlobalVisibleRect(visibleRect, origin)
    }
}
