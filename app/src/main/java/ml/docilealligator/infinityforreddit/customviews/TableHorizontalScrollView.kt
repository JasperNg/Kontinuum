package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.HorizontalScrollView
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel

class TableHorizontalScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.horizontalScrollViewStyle,
    defStyleRes: Int = 0,
) : HorizontalScrollView(context, attrs, defStyleAttr, defStyleRes) {
    private var toroContainer: CustomToroContainer? = null
    private var viewPager2: ViewPager2? = null
    private var sliderPanel: SliderPanel? = null
    private var lastX = 0f
    private var lastY = 0f
    private var allowScroll = false
    private var isViewPager2Enabled = false
    private var touchSlop = 0

    init {
        Handler(Looper.getMainLooper()).post {
            var ancestor = parent
            while (ancestor != null) {
                when (ancestor) {
                    is CustomToroContainer -> toroContainer = ancestor
                    is ViewPager2 -> {
                        viewPager2 = ancestor
                        isViewPager2Enabled = ancestor.isUserInputEnabled
                    }
                    is SliderPanel -> sliderPanel = ancestor
                }
                ancestor = ancestor.parent
            }
            touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        processMotionEvent(ev)
        return allowScroll || super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        processMotionEvent(ev)
        return super.onTouchEvent(ev)
    }

    private fun processMotionEvent(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = ev.x
                lastY = ev.y
                toroContainer?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                allowScroll = false
                toroContainer?.requestDisallowInterceptTouchEvent(false)
                if (isViewPager2Enabled) viewPager2?.isUserInputEnabled = true
                sliderPanel?.unlock()
                return
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - lastX)
                val dy = abs(ev.y - lastY)
                allowScroll = dy < dx && dy > touchSlop && dx > touchSlop
                toroContainer?.requestDisallowInterceptTouchEvent(allowScroll)
            }
            else -> return
        }
        if (isViewPager2Enabled) viewPager2?.isUserInputEnabled = false
        sliderPanel?.lock()
    }
}
