package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import androidx.viewpager.widget.ViewPager

class ViewPagerBugFixed @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : ViewPager(context, attrs) {
    override fun onTouchEvent(ev: MotionEvent): Boolean = try {
        super.onTouchEvent(ev)
    } catch (error: IllegalArgumentException) {
        Log.d("ViewPagerBugFixed", "onTouchEvent: ignoring IllegalArgumentException", error)
        false
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = try {
        super.onInterceptTouchEvent(ev)
    } catch (error: IllegalArgumentException) {
        Log.d("ViewPagerBugFixed", "onInterceptTouchEvent: ignoring IllegalArgumentException", error)
        false
    }
}
