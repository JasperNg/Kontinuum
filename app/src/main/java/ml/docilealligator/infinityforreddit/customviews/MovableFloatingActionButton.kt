package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Display
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlin.math.abs
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class MovableFloatingActionButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.floatingActionButtonStyle,
) : FloatingActionButton(context, attrs, defStyleAttr), View.OnTouchListener {
    private var downTime = 0L
    private var moved = false
    private var longClicked = false
    private var downRawX = 0f
    private var downRawY = 0f
    private var dx = 0f
    private var dy = 0f
    private var preferences: SharedPreferences? = null
    private lateinit var keyX: String
    private lateinit var keyY: String
    private var sliderPanel: SliderPanel? = null

    init {
        setOnTouchListener(this)
        Handler(Looper.getMainLooper()).post {
            var ancestor = parent
            while (ancestor != null && ancestor !is SliderPanel) ancestor = ancestor.parent
            sliderPanel = ancestor as? SliderPanel
        }
    }

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downTime = System.currentTimeMillis()
                moved = false
                downRawX = event.rawX
                downRawY = event.rawY
                dx = view.x - downRawX
                dy = view.y - downRawY
                sliderPanel?.lock()
            }
            MotionEvent.ACTION_MOVE -> {
                if (!moved) {
                    if (System.currentTimeMillis() - downTime >= 300) {
                        if (!longClicked) {
                            longClicked = true
                            return performLongClick()
                        }
                        moved = true
                    }
                    if (withinTolerance(event)) return true
                    moved = true
                }
                position(event.rawX + dx, event.rawY + dy, dragging = true)
            }
            MotionEvent.ACTION_UP -> {
                if (longClicked) {
                    longClicked = false
                    return true
                }
                sliderPanel?.unlock()
                if (withinTolerance(event)) {
                    return if (System.currentTimeMillis() - downTime >= 300) performLongClick() else performClick()
                }
            }
            else -> {
                sliderPanel?.unlock()
                return super.onTouchEvent(event)
            }
        }
        return true
    }

    private fun withinTolerance(event: MotionEvent) =
        abs(event.rawX - downRawX) < CLICK_DRAG_TOLERANCE && abs(event.rawY - downRawY) < CLICK_DRAG_TOLERANCE

    private fun position(rawX: Float, rawY: Float, dragging: Boolean) {
        val margins = layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val container = parent as? View ?: return
        val newX = rawX.coerceAtLeast(margins.leftMargin.toFloat())
            .coerceAtMost((container.width - width - margins.rightMargin).toFloat())
        val newY = rawY.coerceAtLeast(margins.topMargin.toFloat())
            .coerceAtMost((container.height - height - margins.bottomMargin).toFloat())
        if (dragging) {
            preferences?.edit()?.putFloat(keyX, newX)?.putFloat(keyY, newY)?.apply()
            animate().x(newX).y(newY).setDuration(0).start()
        } else {
            x = newX
            y = newY
        }
    }

    fun bindRequiredData(display: Display?, postDetailsSharedPreferences: SharedPreferences, portrait: Boolean) {
        // Compute display-specific keys once, outside the move event path.
        if (portrait) {
            keyX = SharedPreferencesUtils.getPostDetailFabPortraitX(display)
            keyY = SharedPreferencesUtils.getPostDetailFabPortraitY(display)
        } else {
            keyX = SharedPreferencesUtils.getPostDetailFabLandscapeX(display)
            keyY = SharedPreferencesUtils.getPostDetailFabLandscapeY(display)
        }
        preferences = postDetailsSharedPreferences
    }

    fun setCoordinates() {
        val prefs = preferences ?: return
        if (prefs.contains(keyX) && prefs.contains(keyY)) {
            position(prefs.getFloat(keyX, 0f), prefs.getFloat(keyY, 0f), dragging = false)
        }
    }

    fun resetCoordinates() {
        preferences?.edit()?.remove(keyX)?.remove(keyY)?.apply()
        translationX = 0f
        translationY = 0f
    }

    private companion object {
        const val CLICK_DRAG_TOLERANCE = 50f
    }
}
