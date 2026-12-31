package ml.docilealligator.infinityforreddit.customviews.slidr.util

import android.util.Log
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.Interpolator
import androidx.core.view.ViewCompat
import androidx.core.widget.ScrollerCompat
import kotlin.math.abs

/** Slidr's ViewDragHelper, adapted from Gabriele Guerrisi's 2017 fork. */
class ViewDragHelper private constructor(
    private val parent: ViewGroup,
    private val callback: Callback,
) {
    companion object {
        private const val TAG = "ViewDragHelper"
        const val INVALID_POINTER = -1
        const val STATE_IDLE = 0
        const val STATE_DRAGGING = 1
        const val STATE_SETTLING = 2
        const val EDGE_LEFT = 1
        const val EDGE_RIGHT = 1 shl 1
        const val EDGE_TOP = 1 shl 2
        const val EDGE_BOTTOM = 1 shl 3
        const val EDGE_ALL = EDGE_LEFT or EDGE_RIGHT or EDGE_TOP or EDGE_BOTTOM
        const val DIRECTION_HORIZONTAL = 1
        const val DIRECTION_VERTICAL = 1 shl 1
        const val DIRECTION_ALL = DIRECTION_HORIZONTAL or DIRECTION_VERTICAL
        private const val EDGE_SIZE = 20
        private const val BASE_SETTLE_DURATION = 256
        private const val MAX_SETTLE_DURATION = 600
        private val interpolator = Interpolator {
            val t = it - 1f
            t * t * t * t * t + 1f
        }

        @JvmStatic
        fun create(forParent: ViewGroup, cb: Callback) = ViewDragHelper(forParent, cb)

        @JvmStatic
        fun create(forParent: ViewGroup, sensitivity: Float, cb: Callback) =
            create(forParent, cb).apply { touchSlop = (touchSlop * (1f / sensitivity)).toInt() }
    }

    abstract class Callback {
        open fun onViewDragStateChanged(state: Int) {}
        open fun onViewPositionChanged(changedView: View, left: Int, top: Int, dx: Int, dy: Int) {}
        open fun onViewCaptured(capturedChild: View, activePointerId: Int) {}
        open fun onViewReleased(releasedChild: View, xvel: Float, yvel: Float) {}
        open fun onEdgeTouched(edgeFlags: Int, pointerId: Int) {}
        open fun onEdgeLock(edgeFlags: Int) = false
        open fun onEdgeDragStarted(edgeFlags: Int, pointerId: Int) {}
        open fun getOrderedChildIndex(index: Int) = index
        open fun getViewHorizontalDragRange(child: View) = 0
        open fun getViewVerticalDragRange(child: View) = 0
        abstract fun tryCaptureView(child: View, pointerId: Int): Boolean
        open fun clampViewPositionHorizontal(child: View, left: Int, dx: Int) = 0
        open fun clampViewPositionVertical(child: View, top: Int, dy: Int) = 0
    }

    var viewDragState = STATE_IDLE
        private set
    var activePointerId = INVALID_POINTER
        private set
    var capturedView: View? = null
        private set
    var touchSlop: Int
        private set
    var minVelocity: Float
    private val maxVelocity: Float
    val edgeSize = (EDGE_SIZE * parent.resources.displayMetrics.density + 0.5f).toInt()
    private var trackingEdges = 0
    private var releaseInProgress = false
    private var velocityTracker: VelocityTracker? = null
    private val scroller = ScrollerCompat.create(parent.context, interpolator)
    private val setIdle = Runnable { setDragState(STATE_IDLE) }

    // Motion arrays are indexed by pointer ID, which survives pointer index reordering.
    private var initialX = FloatArray(0)
    private var initialY = FloatArray(0)
    private var lastX = FloatArray(0)
    private var lastY = FloatArray(0)
    private var initialEdges = IntArray(0)
    private var edgeDrags = IntArray(0)
    private var lockedEdges = IntArray(0)
    private var pointersDown = 0

    init {
        val config = ViewConfiguration.get(parent.context)
        touchSlop = config.scaledTouchSlop
        maxVelocity = config.scaledMaximumFlingVelocity.toFloat()
        minVelocity = config.scaledMinimumFlingVelocity.toFloat()
    }

    fun setEdgeTrackingEnabled(edgeFlags: Int) {
        trackingEdges = edgeFlags
    }

    fun captureChildView(childView: View, activePointerId: Int) {
        require(childView.parent === parent) { "captureChildView requires a child of $parent" }
        capturedView = childView
        this.activePointerId = activePointerId
        callback.onViewCaptured(childView, activePointerId)
        setDragState(STATE_DRAGGING)
    }

    fun cancel() {
        activePointerId = INVALID_POINTER
        initialX.fill(0f)
        initialY.fill(0f)
        lastX.fill(0f)
        lastY.fill(0f)
        initialEdges.fill(0)
        edgeDrags.fill(0)
        lockedEdges.fill(0)
        pointersDown = 0
        velocityTracker?.recycle()
        velocityTracker = null
    }

    fun abort() {
        cancel()
        if (viewDragState == STATE_SETTLING) {
            val oldX = scroller.currX
            val oldY = scroller.currY
            scroller.abortAnimation()
            val x = scroller.currX
            val y = scroller.currY
            capturedView?.let { callback.onViewPositionChanged(it, x, y, x - oldX, y - oldY) }
        }
        setDragState(STATE_IDLE)
    }

    fun smoothSlideViewTo(child: View, finalLeft: Int, finalTop: Int): Boolean {
        capturedView = child
        activePointerId = INVALID_POINTER
        val sliding = forceSettleCapturedViewAt(finalLeft, finalTop, 0, 0)
        if (!sliding && viewDragState == STATE_IDLE) capturedView = null
        return sliding
    }

    fun settleCapturedViewAt(finalLeft: Int, finalTop: Int): Boolean {
        check(releaseInProgress) { "Cannot settleCapturedViewAt outside of a call to Callback#onViewReleased" }
        val tracker = velocityTracker ?: return false
        return forceSettleCapturedViewAt(
            finalLeft, finalTop, tracker.getXVelocity(activePointerId).toInt(), tracker.getYVelocity(activePointerId).toInt(),
        )
    }

    private fun forceSettleCapturedViewAt(finalLeft: Int, finalTop: Int, xvel: Int, yvel: Int): Boolean {
        val child = capturedView ?: return false
        val startLeft = child.left
        val startTop = child.top
        val dx = finalLeft - startLeft
        val dy = finalTop - startTop
        if (dx == 0 && dy == 0) {
            scroller.abortAnimation()
            setDragState(STATE_IDLE)
            return false
        }
        val duration = computeSettleDuration(child, dx, dy, xvel, yvel)
        scroller.startScroll(startLeft, startTop, dx, dy, duration)
        setDragState(STATE_SETTLING)
        return true
    }

    private fun computeSettleDuration(child: View, dx: Int, dy: Int, xvel: Int, yvel: Int): Int {
        val vx = clampVelocity(xvel)
        val vy = clampVelocity(yvel)
        val velocity = abs(vx) + abs(vy)
        val distance = abs(dx) + abs(dy)
        val xWeight = if (vx != 0) abs(vx).toFloat() / velocity else abs(dx).toFloat() / distance
        val yWeight = if (vy != 0) abs(vy).toFloat() / velocity else abs(dy).toFloat() / distance
        val xDuration = computeAxisDuration(dx, vx, callback.getViewHorizontalDragRange(child))
        val yDuration = computeAxisDuration(dy, vy, callback.getViewVerticalDragRange(child))
        return (xDuration * xWeight + yDuration * yWeight).toInt()
    }

    private fun computeAxisDuration(delta: Int, velocity: Int, motionRange: Int): Int {
        if (delta == 0) return 0
        val width = parent.width
        val halfWidth = width / 2
        val ratio = minOf(1f, abs(delta).toFloat() / width)
        val angle = ((ratio - 0.5f) * (0.3f * Math.PI / 2f)).toFloat()
        val distance = halfWidth + halfWidth * Math.sin(angle.toDouble()).toFloat()
        val duration = if (abs(velocity) > 0) {
            4 * Math.round(1000 * abs(distance / abs(velocity)))
        } else {
            ((abs(delta).toFloat() / motionRange + 1) * BASE_SETTLE_DURATION).toInt()
        }
        return minOf(duration, MAX_SETTLE_DURATION)
    }

    private fun clampVelocity(value: Int): Int = when {
        abs(value) < minVelocity.toInt() -> 0
        abs(value) > maxVelocity.toInt() -> if (value > 0) maxVelocity.toInt() else -maxVelocity.toInt()
        else -> value
    }

    private fun clampVelocity(value: Float): Float = when {
        abs(value) < minVelocity -> 0f
        abs(value) > maxVelocity -> if (value > 0) maxVelocity else -maxVelocity
        else -> value
    }

    fun flingCapturedView(minLeft: Int, minTop: Int, maxLeft: Int, maxTop: Int) {
        check(releaseInProgress) { "Cannot flingCapturedView outside of a call to Callback#onViewReleased" }
        val child = capturedView ?: return
        val tracker = velocityTracker ?: return
        scroller.fling(
            child.left, child.top,
            tracker.getXVelocity(activePointerId).toInt(), tracker.getYVelocity(activePointerId).toInt(),
            minLeft, maxLeft, minTop, maxTop,
        )
        setDragState(STATE_SETTLING)
    }

    fun continueSettling(deferCallbacks: Boolean): Boolean {
        if (viewDragState == STATE_SETTLING) {
            val child = capturedView ?: return false
            var keepGoing = scroller.computeScrollOffset()
            val x = scroller.currX
            val y = scroller.currY
            val dx = x - child.left
            val dy = y - child.top
            if (dx != 0) ViewCompat.offsetLeftAndRight(child, dx)
            if (dy != 0) ViewCompat.offsetTopAndBottom(child, dy)
            if (dx != 0 || dy != 0) callback.onViewPositionChanged(child, x, y, dx, dy)
            if (keepGoing && x == scroller.finalX && y == scroller.finalY) {
                scroller.abortAnimation()
                keepGoing = false
            }
            if (!keepGoing) {
                if (deferCallbacks) parent.post(setIdle) else setDragState(STATE_IDLE)
            }
        }
        return viewDragState == STATE_SETTLING
    }

    private fun dispatchViewReleased(xvel: Float, yvel: Float) {
        val child = capturedView ?: return
        releaseInProgress = true
        try {
            callback.onViewReleased(child, xvel, yvel)
        } finally {
            releaseInProgress = false
        }
        if (viewDragState == STATE_DRAGGING) setDragState(STATE_IDLE)
    }

    private fun clearMotionHistory(id: Int) {
        if (!isPointerDown(id)) return
        initialX[id] = 0f
        initialY[id] = 0f
        lastX[id] = 0f
        lastY[id] = 0f
        initialEdges[id] = 0
        edgeDrags[id] = 0
        lockedEdges[id] = 0
        pointersDown = pointersDown and (1 shl id).inv()
    }

    private fun saveInitialMotion(x: Float, y: Float, id: Int) {
        if (initialX.size <= id) {
            initialX = initialX.copyOf(id + 1)
            initialY = initialY.copyOf(id + 1)
            lastX = lastX.copyOf(id + 1)
            lastY = lastY.copyOf(id + 1)
            initialEdges = initialEdges.copyOf(id + 1)
            edgeDrags = edgeDrags.copyOf(id + 1)
            lockedEdges = lockedEdges.copyOf(id + 1)
        }
        initialX[id] = x
        initialY[id] = y
        lastX[id] = x
        lastY[id] = y
        initialEdges[id] = getEdgesTouched(x.toInt(), y.toInt())
        pointersDown = pointersDown or (1 shl id)
    }

    private fun saveLastMotion(ev: MotionEvent) {
        for (i in 0 until ev.pointerCount) {
            val id = ev.getPointerId(i)
            if (!isValidPointerForActionMove(id)) continue
            lastX[id] = ev.getX(i)
            lastY[id] = ev.getY(i)
        }
    }

    fun isPointerDown(pointerId: Int) =
        pointerId in initialX.indices && (pointersDown and (1 shl pointerId)) != 0

    private fun setDragState(state: Int) {
        parent.removeCallbacks(setIdle)
        if (viewDragState != state) {
            viewDragState = state
            callback.onViewDragStateChanged(state)
            if (viewDragState == STATE_IDLE) capturedView = null
        }
    }

    private fun tryCaptureViewForDrag(child: View?, id: Int): Boolean {
        if (child === capturedView && activePointerId == id) return true
        if (child == null || !callback.tryCaptureView(child, id)) return false
        activePointerId = id
        captureChildView(child, id)
        return true
    }

    protected fun canScroll(v: View, checkV: Boolean, dx: Int, dy: Int, x: Int, y: Int): Boolean {
        if (v is ViewGroup) {
            val sx = x + v.scrollX
            val sy = y + v.scrollY
            for (i in v.childCount - 1 downTo 0) {
                val child = v.getChildAt(i)
                if (isViewUnder(child, sx, sy) && canScroll(child, true, dx, dy, sx - child.left, sy - child.top)) {
                    return true
                }
            }
        }
        return checkV && (v.canScrollHorizontally(-dx) || v.canScrollVertically(-dy))
    }

    private fun trackMovement(ev: MotionEvent) {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) cancel()
        val tracker = velocityTracker ?: VelocityTracker.obtain().also { velocityTracker = it }
        tracker.addMovement(ev)
    }

    private fun notifyEdges(id: Int) {
        val edges = initialEdges[id] and trackingEdges
        if (edges != 0) callback.onEdgeTouched(edges, id)
    }

    fun shouldInterceptTouchEvent(ev: MotionEvent): Boolean {
        trackMovement(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val id = ev.getPointerId(0)
                saveInitialMotion(ev.x, ev.y, id)
                val child = findTopChildUnder(ev.x.toInt(), ev.y.toInt())
                if (child === capturedView && viewDragState == STATE_SETTLING) tryCaptureViewForDrag(child, id)
                notifyEdges(id)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val index = ev.actionIndex
                val id = ev.getPointerId(index)
                val x = ev.getX(index)
                val y = ev.getY(index)
                saveInitialMotion(x, y, id)
                when (viewDragState) {
                    STATE_IDLE -> notifyEdges(id)
                    STATE_SETTLING -> {
                        val child = findTopChildUnder(x.toInt(), y.toInt())
                        if (child === capturedView) tryCaptureViewForDrag(child, id)
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> if (initialX.isNotEmpty()) {
                for (i in 0 until ev.pointerCount) {
                    val id = ev.getPointerId(i)
                    if (!isValidPointerForActionMove(id)) continue
                    val x = ev.getX(i)
                    val y = ev.getY(i)
                    val dx = x - initialX[id]
                    val dy = y - initialY[id]
                    val child = findTopChildUnder(x.toInt(), y.toInt())
                    val pastSlop = checkTouchSlop(child, dx, dy)
                    if (pastSlop && child != null && cannotMove(child, dx.toInt(), dy.toInt())) break
                    reportNewEdgeDrags(dx, dy, id)
                    if (viewDragState == STATE_DRAGGING || (pastSlop && tryCaptureViewForDrag(child, id))) break
                }
                saveLastMotion(ev)
            }
            MotionEvent.ACTION_POINTER_UP -> clearMotionHistory(ev.getPointerId(ev.actionIndex))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancel()
        }
        return viewDragState == STATE_DRAGGING
    }

    private fun cannotMove(child: View, dx: Int, dy: Int): Boolean {
        val oldLeft = child.left
        val left = callback.clampViewPositionHorizontal(child, oldLeft + dx, dx)
        val oldTop = child.top
        val top = callback.clampViewPositionVertical(child, oldTop + dy, dy)
        val horizontal = callback.getViewHorizontalDragRange(child)
        val vertical = callback.getViewVerticalDragRange(child)
        return (horizontal == 0 || horizontal > 0 && left == oldLeft) &&
            (vertical == 0 || vertical > 0 && top == oldTop)
    }

    fun processTouchEvent(ev: MotionEvent) {
        trackMovement(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val id = ev.getPointerId(0)
                val child = findTopChildUnder(ev.x.toInt(), ev.y.toInt())
                saveInitialMotion(ev.x, ev.y, id)
                tryCaptureViewForDrag(child, id)
                notifyEdges(id)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val index = ev.actionIndex
                val id = ev.getPointerId(index)
                val x = ev.getX(index)
                val y = ev.getY(index)
                saveInitialMotion(x, y, id)
                if (viewDragState == STATE_IDLE) {
                    tryCaptureViewForDrag(findTopChildUnder(x.toInt(), y.toInt()), id)
                    notifyEdges(id)
                } else if (isCapturedViewUnder(x.toInt(), y.toInt())) {
                    tryCaptureViewForDrag(capturedView, id)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (viewDragState == STATE_DRAGGING) {
                    val id = activePointerId
                    if (!isValidPointerForActionMove(id)) return
                    val index = ev.findPointerIndex(id)
                    if (index < 0) return
                    dragBy((ev.getX(index) - lastX[id]).toInt(), (ev.getY(index) - lastY[id]).toInt())
                } else {
                    for (i in 0 until ev.pointerCount) {
                        val id = ev.getPointerId(i)
                        if (!isValidPointerForActionMove(id)) continue
                        val x = ev.getX(i)
                        val y = ev.getY(i)
                        val dx = x - initialX[id]
                        val dy = y - initialY[id]
                        reportNewEdgeDrags(dx, dy, id)
                        if (viewDragState == STATE_DRAGGING) break
                        val child = findTopChildUnder(x.toInt(), y.toInt())
                        if (checkTouchSlop(child, dx, dy) && tryCaptureViewForDrag(child, id)) break
                    }
                }
                saveLastMotion(ev)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val id = ev.getPointerId(ev.actionIndex)
                if (viewDragState == STATE_DRAGGING && id == activePointerId) {
                    var replacement = INVALID_POINTER
                    for (i in 0 until ev.pointerCount) {
                        val otherId = ev.getPointerId(i)
                        if (otherId == activePointerId) continue
                        if (findTopChildUnder(ev.getX(i).toInt(), ev.getY(i).toInt()) === capturedView &&
                            tryCaptureViewForDrag(capturedView, otherId)
                        ) {
                            replacement = activePointerId
                            break
                        }
                    }
                    if (replacement == INVALID_POINTER) releaseViewForPointerUp()
                }
                clearMotionHistory(id)
            }
            MotionEvent.ACTION_UP -> {
                if (viewDragState == STATE_DRAGGING) releaseViewForPointerUp()
                cancel()
            }
            MotionEvent.ACTION_CANCEL -> {
                if (viewDragState == STATE_DRAGGING) dispatchViewReleased(0f, 0f)
                cancel()
            }
        }
    }

    private fun reportNewEdgeDrags(dx: Float, dy: Float, id: Int) {
        var started = 0
        if (checkNewEdgeDrag(dx, dy, id, EDGE_LEFT)) started = started or EDGE_LEFT
        if (checkNewEdgeDrag(dy, dx, id, EDGE_TOP)) started = started or EDGE_TOP
        if (checkNewEdgeDrag(dx, dy, id, EDGE_RIGHT)) started = started or EDGE_RIGHT
        if (checkNewEdgeDrag(dy, dx, id, EDGE_BOTTOM)) started = started or EDGE_BOTTOM
        if (started != 0) {
            edgeDrags[id] = edgeDrags[id] or started
            callback.onEdgeDragStarted(started, id)
        }
    }

    private fun checkNewEdgeDrag(delta: Float, otherDelta: Float, id: Int, edge: Int): Boolean {
        val distance = abs(delta)
        val other = abs(otherDelta)
        if ((initialEdges[id] and edge) != edge || (trackingEdges and edge) == 0 ||
            (lockedEdges[id] and edge) == edge || (edgeDrags[id] and edge) == edge ||
            (distance <= touchSlop && other <= touchSlop)
        ) return false
        if (distance < other * 0.5f && callback.onEdgeLock(edge)) {
            lockedEdges[id] = lockedEdges[id] or edge
            return false
        }
        return (edgeDrags[id] and edge) == 0 && distance > touchSlop
    }

    private fun checkTouchSlop(child: View?, dx: Float, dy: Float): Boolean {
        if (child == null) return false
        val horizontal = callback.getViewHorizontalDragRange(child) > 0
        val vertical = callback.getViewVerticalDragRange(child) > 0
        return when {
            horizontal && vertical -> dx * dx + dy * dy > touchSlop * touchSlop
            vertical -> abs(dy) > touchSlop
            // Slidr deliberately compares the signed horizontal displacement here.
            horizontal && 3 * abs(dy) < dx -> abs(dx) > touchSlop
            else -> false
        }
    }

    fun checkTouchSlop(directions: Int): Boolean {
        for (id in initialX.indices) if (checkTouchSlop(directions, id)) return true
        return false
    }

    fun checkTouchSlop(directions: Int, pointerId: Int): Boolean {
        if (!isPointerDown(pointerId)) return false
        val horizontal = (directions and DIRECTION_HORIZONTAL) != 0
        val vertical = (directions and DIRECTION_VERTICAL) != 0
        val dx = lastX[pointerId] - initialX[pointerId]
        val dy = lastY[pointerId] - initialY[pointerId]
        return when {
            horizontal && vertical -> dx * dx + dy * dy > touchSlop * touchSlop
            horizontal -> abs(dx) > touchSlop
            vertical -> abs(dy) > touchSlop
            else -> false
        }
    }

    fun isEdgeTouched(edges: Int): Boolean {
        for (id in initialEdges.indices) if (isEdgeTouched(edges, id)) return true
        return false
    }

    fun isEdgeTouched(edges: Int, pointerId: Int) =
        isPointerDown(pointerId) && (initialEdges[pointerId] and edges) != 0

    private fun releaseViewForPointerUp() {
        val tracker = velocityTracker ?: return
        tracker.computeCurrentVelocity(1000, maxVelocity)
        dispatchViewReleased(
            clampVelocity(tracker.getXVelocity(activePointerId)),
            clampVelocity(tracker.getYVelocity(activePointerId)),
        )
    }

    private fun dragBy(dx: Int, dy: Int) {
        val child = capturedView ?: return
        val oldLeft = child.left
        val oldTop = child.top
        var left = oldLeft
        var top = oldTop
        if (dx != 0) {
            left = callback.clampViewPositionHorizontal(child, oldLeft + dx, dx)
            ViewCompat.offsetLeftAndRight(child, left - oldLeft)
        }
        if (dy != 0) {
            top = callback.clampViewPositionVertical(child, oldTop + dy, dy)
            ViewCompat.offsetTopAndBottom(child, top - oldTop)
        }
        if (dx != 0 || dy != 0) callback.onViewPositionChanged(child, left, top, left - oldLeft, top - oldTop)
    }

    fun isCapturedViewUnder(x: Int, y: Int) = isViewUnder(capturedView, x, y)

    fun isViewUnder(view: View?, x: Int, y: Int) =
        view != null && x >= view.left && x < view.right && y >= view.top && y < view.bottom

    fun findTopChildUnder(x: Int, y: Int): View? {
        for (i in parent.childCount - 1 downTo 0) {
            val child = parent.getChildAt(callback.getOrderedChildIndex(i))
            if (isViewUnder(child, x, y)) return child
        }
        return null
    }

    private fun getEdgesTouched(x: Int, y: Int): Int {
        var edges = 0
        if (x < parent.left + edgeSize) edges = edges or EDGE_LEFT
        if (y < parent.top + edgeSize) edges = edges or EDGE_TOP
        if (x > parent.right - edgeSize) edges = edges or EDGE_RIGHT
        if (y > parent.bottom - edgeSize) edges = edges or EDGE_BOTTOM
        return edges
    }

    private fun isValidPointerForActionMove(pointerId: Int): Boolean {
        if (isPointerDown(pointerId)) return true
        Log.e(TAG, "Ignoring pointerId=$pointerId because ACTION_DOWN was not received before ACTION_MOVE.")
        return false
    }
}
