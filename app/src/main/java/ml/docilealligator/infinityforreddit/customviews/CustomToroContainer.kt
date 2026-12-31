package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

class CustomToroContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : Container(context, attrs, defStyleAttr) {
    private val occluderRect = Rect()
    private var listener: OnWindowFocusChangedListener? = null

    public override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        listener?.onWindowFocusChanged(hasWindowFocus)
    }

    fun addOnWindowFocusChangedListener(listener: OnWindowFocusChangedListener?) {
        this.listener = listener
    }

    /** Exclude full-width bars drawn over feed rows from the autoplay visible area. */
    override fun clipToViewport(contentRect: Rect) {
        // The fragment and the activity each have their own CoordinatorLayout.
        var branch: View = this
        while (true) {
            val group = branch.parent as? ViewGroup ?: break
            for (i in 0 until group.childCount) {
                val child = group.getChildAt(i)
                if (child !== branch) clipByOccluder(child, contentRect)
            }
            if (group.id == android.R.id.content) break
            branch = group
        }
    }

    private fun clipByOccluder(child: View, contentRect: Rect) {
        if (child.visibility != View.VISIBLE || child.alpha == 0f) return
        if (!child.getGlobalVisibleRect(occluderRect)) return
        if (occluderRect.left > contentRect.left || occluderRect.right < contentRect.right) return
        if (occluderRect.top <= contentRect.top) {
            contentRect.top = maxOf(contentRect.top, occluderRect.bottom)
        } else {
            contentRect.bottom = minOf(contentRect.bottom, occluderRect.top)
        }
    }

    fun interface OnWindowFocusChangedListener {
        fun onWindowFocusChanged(hasWindowsFocus: Boolean)
    }
}
