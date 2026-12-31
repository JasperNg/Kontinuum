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

import android.graphics.Rect
import android.view.View
import android.view.ViewParent
import androidx.annotation.FloatRange
import androidx.coordinatorlayout.widget.CoordinatorLayout
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

object ToroUtil {
    // View geometry is read on the UI thread for every autoplay candidate.
    private object Geometry {
        val visible = Rect()
        val content = Rect()
        val location = IntArray(2)
    }

    @JvmStatic
    @FloatRange(from = 0.0, to = 1.0)
    fun visibleAreaOffset(player: ToroPlayer, container: ViewParent?): Float =
        if (container == null) 0f else visibleAreaOffset(player.getPlayerView(), container)

    @JvmStatic
    @FloatRange(from = 0.0, to = 1.0)
    fun visibleAreaOffset(view: View, container: ViewParent?): Float {
        if (container !is View) return 0f
        val visible = Geometry.visible
        val content = Geometry.content
        val location = Geometry.location
        view.getDrawingRect(visible)
        val area = visible.width() * visible.height()
        if (area <= 0) return 0f

        if (!view.getGlobalVisibleRect(visible) || !container.getGlobalVisibleRect(content)) return 0f

        // Exclude padding and any app bars drawn over the viewport.
        container.getLocationInWindow(location)
        val (x, y) = location
        content.left = maxOf(content.left, x + container.paddingLeft)
        content.top = maxOf(content.top, y + container.paddingTop)
        content.right = minOf(content.right, x + container.width - container.paddingRight)
        content.bottom = minOf(content.bottom, y + container.height - container.paddingBottom)
        if (container is Container) container.clipToViewport(content)
        if (!visible.intersect(content)) return 0f
        return visible.width() * visible.height() / area.toFloat()
    }

    @JvmStatic
    fun <T : Any> checkNotNull(reference: T?): T = reference ?: throw NullPointerException()

    @JvmStatic
    fun <T : Any> checkNotNull(reference: T?, errorMessage: Any?): T =
        reference ?: throw NullPointerException(errorMessage.toString())

    @JvmStatic
    fun wrapParamBehavior(container: Container, callback: Container.BehaviorCallback?) {
        container.setBehaviorCallback(callback)
        val params = container.layoutParams as? CoordinatorLayout.LayoutParams ?: return
        params.behavior?.let { params.behavior = Container.Behavior(it) }
    }
}
