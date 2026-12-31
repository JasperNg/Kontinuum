package ml.docilealligator.infinityforreddit.customviews.slidr.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrPosition

internal class ScrimRenderer(private val rootView: View, private val decorView: View) {
    private val dirtyRect = Rect()

    fun render(canvas: Canvas, position: SlidrPosition, paint: Paint) {
        canvas.drawRect(getDirtyRect(position), paint)
    }

    fun getDirtyRect(position: SlidrPosition): Rect {
        val width = rootView.measuredWidth
        val height = rootView.measuredHeight
        when (position) {
            SlidrPosition.LEFT -> dirtyRect.set(0, 0, decorView.left, height)
            SlidrPosition.RIGHT -> dirtyRect.set(decorView.right, 0, width, height)
            SlidrPosition.TOP -> dirtyRect.set(0, 0, width, decorView.top)
            SlidrPosition.BOTTOM -> dirtyRect.set(0, decorView.bottom, width, height)
            SlidrPosition.VERTICAL -> if (decorView.top > 0) {
                dirtyRect.set(0, 0, width, decorView.top)
            } else {
                dirtyRect.set(0, decorView.bottom, width, height)
            }
            SlidrPosition.HORIZONTAL -> if (decorView.left > 0) {
                dirtyRect.set(0, 0, decorView.left, height)
            } else {
                dirtyRect.set(decorView.right, 0, width, height)
            }
        }
        return dirtyRect
    }
}
