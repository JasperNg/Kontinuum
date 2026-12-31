package ml.docilealligator.infinityforreddit.customviews

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.LinearLayout

class SwipeLockLinearLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr, defStyleRes), SwipeLockView {
    private var listener: SwipeLockInterface? = null
    private var locked = false

    override fun setSwipeLockInterface(swipeLockInterface: SwipeLockInterface?) {
        listener = swipeLockInterface
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        updateSwipeLock(ev)
        return locked
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        updateSwipeLock(ev)
        return super.onTouchEvent(ev)
    }

    private fun updateSwipeLock(ev: MotionEvent) {
        val listener = listener ?: return
        val shouldLock = ev.action != MotionEvent.ACTION_UP && ev.action != MotionEvent.ACTION_CANCEL
        // Unlocking aborts the current swipe, so only do it once.
        if (locked != shouldLock) {
            if (shouldLock) listener.lockSwipe() else listener.unlockSwipe()
            locked = shouldLock
        }
        listener.setSwipeLocked(locked)
    }
}
