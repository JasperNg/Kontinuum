package ml.docilealligator.infinityforreddit.customviews.slidr.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import java.util.concurrent.CancellationException
import kotlin.math.abs
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrConfig
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrInterface
import ml.docilealligator.infinityforreddit.customviews.slidr.model.SlidrPosition
import ml.docilealligator.infinityforreddit.customviews.slidr.util.ViewDragHelper

class SliderPanel private constructor(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
    private val config: SlidrConfig,
) : FrameLayout(context, attrs, defStyleAttr) {
    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
        this(context, attrs, defStyleAttr, SlidrConfig.Builder().build())

    constructor(context: Context, decorView: View, config: SlidrConfig?) :
        this(context, null, 0, config ?: SlidrConfig.Builder().build()) {
        bindDecor(decorView)
    }

    private val screenWidth = resources.displayMetrics.widthPixels
    private var screenHeight = 0
    private var decorView: View? = null
    private var listener: OnPanelSlideListener? = null
    private var scrimRenderer: ScrimRenderer? = null
    private val scrimPaint = Paint().apply {
        color = config.scrimColor
        alpha = (config.scrimStartAlpha * 255).toInt()
    }
    var isLocked = false
        private set
    private var edgeTouched = false
    private val edgePosition = when (config.position) {
        SlidrPosition.LEFT -> ViewDragHelper.EDGE_LEFT
        SlidrPosition.RIGHT -> ViewDragHelper.EDGE_RIGHT
        SlidrPosition.TOP -> ViewDragHelper.EDGE_TOP
        SlidrPosition.BOTTOM -> ViewDragHelper.EDGE_BOTTOM
        SlidrPosition.VERTICAL -> ViewDragHelper.EDGE_TOP or ViewDragHelper.EDGE_BOTTOM
        SlidrPosition.HORIZONTAL -> ViewDragHelper.EDGE_LEFT or ViewDragHelper.EDGE_RIGHT
    }
    private val dragHelper = ViewDragHelper.create(this, config.sensitivity, DragCallback()).apply {
        minVelocity = MIN_FLING_VELOCITY * resources.displayMetrics.density
        setEdgeTrackingEnabled(edgePosition)
    }
    private val defaultSlidrInterface = object : SlidrInterface {
        override fun lock() = this@SliderPanel.lock()
        override fun unlock() = this@SliderPanel.unlock()
    }

    init {
        setWillNotDraw(false)
        isMotionEventSplittingEnabled = false
        post { screenHeight = height }
    }

    private fun bindDecor(view: View) {
        decorView = view
        scrimRenderer = ScrimRenderer(this, view)
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        if (decorView == null) getChildAt(0)?.let(::bindDecor)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (isLocked) return false
        if (config.isEdgeOnly) edgeTouched = canDragFromEdge(ev)
        return try {
            dragHelper.shouldInterceptTouchEvent(ev) && !isLocked
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isLocked) return false
        return try {
            dragHelper.processTouchEvent(event)
            true
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    override fun computeScroll() {
        super.computeScroll()
        if (dragHelper.continueSettling(true)) postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        scrimRenderer?.render(canvas, config.position, scrimPaint)
    }

    fun setOnPanelSlideListener(listener: OnPanelSlideListener?) {
        this.listener = listener
    }

    fun getDefaultInterface(): SlidrInterface = defaultSlidrInterface

    fun lock() {
        dragHelper.abort()
        isLocked = true
    }

    fun unlock() {
        dragHelper.abort()
        isLocked = false
    }

    private fun canDragFromEdge(ev: MotionEvent): Boolean {
        val xEdge = config.getEdgeSize(width.toFloat())
        val yEdge = config.getEdgeSize(height.toFloat())
        return when (config.position) {
            SlidrPosition.LEFT -> ev.x < xEdge
            SlidrPosition.RIGHT -> ev.x > width - xEdge
            SlidrPosition.BOTTOM -> ev.y > height - yEdge
            SlidrPosition.TOP -> ev.y < yEdge
            SlidrPosition.HORIZONTAL -> ev.x < xEdge || ev.x > width - xEdge
            SlidrPosition.VERTICAL -> ev.y < yEdge || ev.y > height - yEdge
        }
    }

    private inner class DragCallback : ViewDragHelper.Callback() {
        private val horizontal = when (config.position) {
            SlidrPosition.LEFT, SlidrPosition.RIGHT, SlidrPosition.HORIZONTAL -> true
            else -> false
        }
        private val positive = config.position != SlidrPosition.RIGHT && config.position != SlidrPosition.BOTTOM
        private val negative = config.position != SlidrPosition.LEFT && config.position != SlidrPosition.TOP

        override fun tryCaptureView(child: View, pointerId: Int): Boolean {
            if (child.id != decorView?.id) return false
            if (!config.isEdgeOnly) return true
            return if (horizontal) dragHelper.isEdgeTouched(edgePosition, pointerId) else edgeTouched
        }

        override fun clampViewPositionHorizontal(child: View, left: Int, dx: Int) =
            if (horizontal) clamp(left, screenWidth) else 0

        override fun clampViewPositionVertical(child: View, top: Int, dy: Int) =
            if (horizontal) 0 else clamp(top, screenHeight)

        private fun clamp(value: Int, extent: Int) =
            value.coerceIn(if (negative) -extent else 0, if (positive) extent else 0)

        override fun getViewHorizontalDragRange(child: View) = if (horizontal) screenWidth else 0
        override fun getViewVerticalDragRange(child: View) = if (horizontal) 0 else screenHeight

        override fun onViewReleased(releasedChild: View, xvel: Float, yvel: Float) {
            val offset = if (horizontal) releasedChild.left else releasedChild.top
            val extent = if (horizontal) screenWidth else screenHeight
            val threshold = ((if (horizontal) width else height) * config.distanceThreshold).toInt()
            val velocity = if (horizontal) xvel else yvel
            val crossVelocity = if (horizontal) yvel else xvel
            val fling = abs(velocity) > config.velocityThreshold && !(abs(crossVelocity) > config.velocityThreshold)
            // A fling in the opposite direction cancels a close even beyond the distance threshold.
            val target = when {
                positive && velocity > 0 && (fling || offset > threshold) -> extent
                negative && velocity < 0 && (fling || offset < -threshold) -> -extent
                positive && velocity == 0f && offset > threshold -> extent
                negative && velocity == 0f && offset < -threshold -> -extent
                else -> 0
            }
            if (horizontal) {
                dragHelper.settleCapturedViewAt(target, releasedChild.top)
            } else {
                dragHelper.settleCapturedViewAt(releasedChild.left, target)
            }
            invalidate()
        }

        override fun onViewPositionChanged(changedView: View, left: Int, top: Int, dx: Int, dy: Int) {
            val offset = if (horizontal) left else top
            val extent = if (horizontal) screenWidth else screenHeight
            val distance = if (config.position == SlidrPosition.LEFT) offset else abs(offset)
            val percent = 1f - distance.toFloat() / extent
            listener?.onSlideChange(percent)
            val alpha = percent * (config.scrimStartAlpha - config.scrimEndAlpha) + config.scrimEndAlpha
            scrimPaint.alpha = (alpha * 255).toInt()
            scrimRenderer?.let { invalidate(it.getDirtyRect(config.position)) }
        }

        override fun onViewDragStateChanged(state: Int) {
            listener?.onStateChanged(state)
            val decor = decorView ?: return
            if (state == ViewDragHelper.STATE_IDLE) {
                val offset = if (horizontal) decor.left else decor.top
                if (offset == 0) listener?.onOpened() else listener?.onClosed()
            }
        }
    }

    interface OnPanelSlideListener {
        fun onStateChanged(state: Int)
        fun onClosed()
        fun onOpened()
        fun onSlideChange(percent: Float)
    }

    private companion object {
        const val MIN_FLING_VELOCITY = 400
    }
}
