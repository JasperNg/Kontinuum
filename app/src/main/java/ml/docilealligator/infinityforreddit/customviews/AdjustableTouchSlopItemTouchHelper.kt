package ml.docilealligator.infinityforreddit.customviews

import android.animation.Animator
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.GestureDetectorCompat
import androidx.recyclerview.widget.ItemTouchUIUtil
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.ViewHolder
import kotlin.math.abs
import ml.docilealligator.infinityforreddit.R

/**
 * RecyclerView drag and swipe handling with a configurable touch slop. The movement flags
 * pack idle, swipe and drag directions into consecutive bytes, as in AndroidX ItemTouchHelper.
 */
class AdjustableTouchSlopItemTouchHelper(
    private val callback: Callback,
) : RecyclerView.ItemDecoration(), RecyclerView.OnChildAttachStateChangeListener {
    companion object {
        const val UP = 1
        const val DOWN = 1 shl 1
        const val LEFT = 1 shl 2
        const val RIGHT = 1 shl 3
        const val START = LEFT shl 2
        const val END = RIGHT shl 2
        const val ACTION_STATE_IDLE = 0
        const val ACTION_STATE_SWIPE = 1
        const val ACTION_STATE_DRAG = 2
        const val ANIMATION_TYPE_SWIPE_SUCCESS = 1 shl 1
        const val ANIMATION_TYPE_SWIPE_CANCEL = 1 shl 2
        const val ANIMATION_TYPE_DRAG = 1 shl 3
        private const val TAG = "ItemTouchHelper"
        private const val ACTIVE_POINTER_ID_NONE = -1
        private const val DIRECTION_FLAG_COUNT = 8
        private const val ACTION_MODE_IDLE_MASK = (1 shl DIRECTION_FLAG_COUNT) - 1
        private const val ACTION_MODE_SWIPE_MASK = ACTION_MODE_IDLE_MASK shl DIRECTION_FLAG_COUNT
        private const val ACTION_MODE_DRAG_MASK = ACTION_MODE_SWIPE_MASK shl DIRECTION_FLAG_COUNT
        private const val PIXELS_PER_SECOND = 1000

        private fun hitTest(child: View, x: Float, y: Float, left: Float, top: Float) =
            x >= left && x <= left + child.width && y >= top && y <= top + child.height

        private fun swipeFlags(flags: Int) =
            (flags and ACTION_MODE_SWIPE_MASK) shr (ACTION_STATE_SWIPE * DIRECTION_FLAG_COUNT)
    }

    private var recyclerView: RecyclerView? = null
    private var selected: ViewHolder? = null
    private var actionState = ACTION_STATE_IDLE
    private var selectedFlags = 0
    private var activePointerId = ACTIVE_POINTER_ID_NONE
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var dx = 0f
    private var dy = 0f
    private var selectedStartX = 0f
    private var selectedStartY = 0f
    private var swipeEscapeVelocity = 0f
    private var maxSwipeVelocity = 0f
    private var slop = 0
    private var dragScrollStartTime = Long.MIN_VALUE
    private var velocityTracker: VelocityTracker? = null
    private var gestureDetector: GestureDetectorCompat? = null
    private var gestureListener: GestureListener? = null
    private var drawingOrderCallback: RecyclerView.ChildDrawingOrderCallback? = null
    private var overdrawChild: View? = null
    private var overdrawChildPosition = -1
    private val tmpRect = Rect()
    private val pendingCleanup = ArrayList<View>()
    private val recoverAnimations = ArrayList<RecoverAnimation>()
    private val swapTargets = ArrayList<ViewHolder>()
    private val distances = ArrayList<Int>()

    private val scrollRunnable = object : Runnable {
        override fun run() {
            val rv = recyclerView ?: return
            val holder = selected ?: return
            if (scrollIfNecessary(rv, holder)) {
                selected?.let { moveIfNecessary(rv, it) }
                rv.removeCallbacks(this)
                rv.postOnAnimation(this)
            }
        }
    }

    private val touchListener = object : RecyclerView.OnItemTouchListener {
        override fun onInterceptTouchEvent(rv: RecyclerView, event: MotionEvent): Boolean {
            gestureDetector?.onTouchEvent(event)
            when (val action = event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    activePointerId = event.getPointerId(0)
                    initialTouchX = event.x
                    initialTouchY = event.y
                    obtainVelocityTracker()
                    if (selected == null) {
                        findAnimation(event)?.let { animation ->
                            initialTouchX -= animation.x
                            initialTouchY -= animation.y
                            val holder = animation.viewHolder
                            endRecoverAnimation(holder, true)
                            if (pendingCleanup.remove(holder.itemView)) callback.clearView(rv, holder)
                            select(holder, animation.actionState)
                            updateDxDy(event, 0)
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                    activePointerId = ACTIVE_POINTER_ID_NONE
                    select(null, ACTION_STATE_IDLE)
                }
                else -> if (activePointerId != ACTIVE_POINTER_ID_NONE) {
                    val index = event.findPointerIndex(activePointerId)
                    if (index >= 0) checkSelectForSwipe(rv, action, event, index)
                }
            }
            velocityTracker?.addMovement(event)
            return selected != null
        }

        override fun onTouchEvent(rv: RecyclerView, event: MotionEvent) {
            gestureDetector?.onTouchEvent(event)
            velocityTracker?.addMovement(event)
            if (activePointerId == ACTIVE_POINTER_ID_NONE) return
            val action = event.actionMasked
            val index = event.findPointerIndex(activePointerId)
            if (index >= 0) checkSelectForSwipe(rv, action, event, index)
            val holder = selected ?: return
            when (action) {
                MotionEvent.ACTION_MOVE -> if (index >= 0) {
                    updateDxDy(event, index)
                    moveIfNecessary(rv, holder)
                    rv.removeCallbacks(scrollRunnable)
                    scrollRunnable.run()
                    rv.invalidate()
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                    if (action == MotionEvent.ACTION_CANCEL) velocityTracker?.clear()
                    select(null, ACTION_STATE_IDLE)
                    activePointerId = ACTIVE_POINTER_ID_NONE
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    val lifted = event.actionIndex
                    if (event.getPointerId(lifted) == activePointerId) {
                        val replacement = if (lifted == 0) 1 else 0
                        if (replacement >= event.pointerCount) return
                        activePointerId = event.getPointerId(replacement)
                        // Preserve the last displacement of the departing finger.
                        updateDxDy(event, lifted)
                    }
                }
            }
        }

        override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
            if (disallowIntercept) select(null, ACTION_STATE_IDLE)
        }
    }

    fun attachToRecyclerView(recyclerView: RecyclerView?, touchSlopCoefficient: Float) {
        if (this.recyclerView === recyclerView) return
        this.recyclerView?.let(::destroyCallbacks)
        this.recyclerView = recyclerView
        if (recyclerView == null) return
        val resources = recyclerView.resources
        swipeEscapeVelocity = resources.getDimension(R.dimen.item_touch_helper_swipe_escape_velocity)
        maxSwipeVelocity = resources.getDimension(R.dimen.item_touch_helper_swipe_escape_max_velocity)
        slop = (ViewConfiguration.get(recyclerView.context).scaledTouchSlop * touchSlopCoefficient).toInt()
        recyclerView.addItemDecoration(this)
        recyclerView.addOnItemTouchListener(touchListener)
        recyclerView.addOnChildAttachStateChangeListener(this)
        val listener = GestureListener()
        gestureListener = listener
        gestureDetector = GestureDetectorCompat(recyclerView.context, listener)
    }

    private fun destroyCallbacks(rv: RecyclerView) {
        rv.removeItemDecoration(this)
        rv.removeOnItemTouchListener(touchListener)
        rv.removeOnChildAttachStateChangeListener(this)
        rv.removeCallbacks(scrollRunnable)
        for (i in recoverAnimations.indices.reversed()) {
            val animation = recoverAnimations[i]
            animation.overridden = true
            animation.cancel()
            callback.clearView(rv, animation.viewHolder)
        }
        recoverAnimations.clear()
        pendingCleanup.clear()
        swapTargets.clear()
        distances.clear()
        selected?.let { callback.clearView(rv, it) }
        selected = null
        actionState = ACTION_STATE_IDLE
        activePointerId = ACTIVE_POINTER_ID_NONE
        if (drawingOrderCallback != null) rv.setChildDrawingOrderCallback(null)
        overdrawChild = null
        overdrawChildPosition = -1
        releaseVelocityTracker()
        gestureListener = null
        gestureDetector = null
    }

    private fun selectedDx(view: View): Float =
        if ((selectedFlags and (LEFT or RIGHT)) != 0) selectedStartX + dx - view.left else view.translationX

    private fun selectedDy(view: View): Float =
        if ((selectedFlags and (UP or DOWN)) != 0) selectedStartY + dy - view.top else view.translationY

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        overdrawChildPosition = -1
        drawItems(c, parent, over = false)
    }

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        drawItems(c, parent, over = true)
        var running = false
        for (i in recoverAnimations.indices.reversed()) {
            val animation = recoverAnimations[i]
            if (animation.ended && !animation.pendingCleanup) recoverAnimations.removeAt(i)
            else if (!animation.ended) running = true
        }
        if (running) parent.invalidate()
    }

    private fun drawItems(c: Canvas, parent: RecyclerView, over: Boolean) {
        val holder = selected
        val x = holder?.let { selectedDx(it.itemView) } ?: 0f
        val y = holder?.let { selectedDy(it.itemView) } ?: 0f
        for (i in recoverAnimations.indices) {
            val animation = recoverAnimations[i]
            if (!over) animation.update()
            drawItem(c, parent, animation.viewHolder, animation.x, animation.y, animation.actionState, false, over)
        }
        if (holder != null) drawItem(c, parent, holder, x, y, actionState, true, over)
    }

    private fun drawItem(
        c: Canvas, parent: RecyclerView, holder: ViewHolder, x: Float, y: Float, state: Int, active: Boolean, over: Boolean,
    ) {
        val count = c.save()
        if (over) callback.onChildDrawOver(c, parent, holder, x, y, state, active)
        else callback.onChildDraw(c, parent, holder, x, y, state, active)
        c.restoreToCount(count)
    }

    private fun select(next: ViewHolder?, state: Int) {
        val rv = recyclerView ?: return
        if (next === selected && state == actionState) return
        dragScrollStartTime = Long.MIN_VALUE
        val previousState = actionState
        endRecoverAnimation(next, true)
        actionState = state
        if (state == ACTION_STATE_DRAG) {
            requireNotNull(next) { "Must pass a ViewHolder when dragging" }
            overdrawChild = next.itemView
            addChildDrawingOrderCallback(rv)
        }
        val mask = (1 shl (DIRECTION_FLAG_COUNT + DIRECTION_FLAG_COUNT * state)) - 1
        var preventLayout = false
        selected?.let { previous ->
            if (previous.itemView.parent != null) {
                recoverSelection(rv, previous, previousState)
                preventLayout = true
            } else {
                removeDrawingOrderCallback(previous.itemView)
                callback.clearView(rv, previous)
            }
            selected = null
        }
        if (next != null) {
            selectedFlags = (callback.getAbsoluteMovementFlags(rv, next) and mask) shr (state * DIRECTION_FLAG_COUNT)
            selectedStartX = next.itemView.left.toFloat()
            selectedStartY = next.itemView.top.toFloat()
            selected = next
            if (state == ACTION_STATE_DRAG) next.itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        rv.parent?.requestDisallowInterceptTouchEvent(selected != null)
        if (!preventLayout) rv.layoutManager?.requestSimpleAnimationsInNextLayout()
        callback.onSelectedChanged(selected, actionState)
        rv.invalidate()
    }

    private fun recoverSelection(rv: RecyclerView, previous: ViewHolder, previousState: Int) {
        val swipeDir = if (previousState == ACTION_STATE_DRAG) 0 else swipeIfNecessary(rv, previous)
        releaseVelocityTracker()
        val targetX = when (swipeDir) {
            LEFT, RIGHT, START, END -> Math.signum(dx) * rv.width
            else -> 0f
        }
        val targetY = when (swipeDir) {
            UP, DOWN -> Math.signum(dy) * rv.height
            else -> 0f
        }
        val type = when {
            previousState == ACTION_STATE_DRAG -> ANIMATION_TYPE_DRAG
            swipeDir > 0 -> ANIMATION_TYPE_SWIPE_SUCCESS
            else -> ANIMATION_TYPE_SWIPE_CANCEL
        }
        val startX = selectedDx(previous.itemView)
        val startY = selectedDy(previous.itemView)
        val recovery = object : RecoverAnimation(previous, type, previousState, startX, startY, targetX, targetY) {
            override fun onAnimationEnd(animation: Animator) {
                super.onAnimationEnd(animation)
                if (overridden) return
                if (swipeDir <= 0) {
                    callback.clearView(rv, previous)
                } else {
                    this@AdjustableTouchSlopItemTouchHelper.pendingCleanup.add(previous.itemView)
                    pendingCleanup = true
                    postDispatchSwipe(rv, this, swipeDir)
                }
                removeDrawingOrderCallback(previous.itemView)
            }
        }
        recovery.setDuration(callback.getAnimationDuration(rv, type, targetX - startX, targetY - startY))
        recoverAnimations.add(recovery)
        recovery.start()
    }

    private fun postDispatchSwipe(rv: RecyclerView, animation: RecoverAnimation, direction: Int) {
        rv.post(object : Runnable {
            override fun run() {
                if (recyclerView !== rv || !rv.isAttachedToWindow || animation.overridden ||
                    animation.viewHolder.absoluteAdapterPosition == RecyclerView.NO_POSITION
                ) return
                if (rv.itemAnimator?.isRunning(null) != true && !hasRunningRecoverAnimation()) {
                    callback.onSwiped(animation.viewHolder, direction)
                } else {
                    rv.post(this)
                }
            }
        })
    }

    private fun hasRunningRecoverAnimation(): Boolean {
        for (i in recoverAnimations.indices) if (!recoverAnimations[i].ended) return true
        return false
    }

    private fun scrollIfNecessary(rv: RecyclerView, holder: ViewHolder): Boolean {
        val now = System.currentTimeMillis()
        val duration = if (dragScrollStartTime == Long.MIN_VALUE) 0L else now - dragScrollStartTime
        val layout = rv.layoutManager ?: return false
        val view = holder.itemView
        var scrollX = 0
        var scrollY = 0
        layout.calculateItemDecorationsForChild(view, tmpRect)
        if (layout.canScrollHorizontally()) {
            val x = (selectedStartX + dx).toInt()
            val left = x - tmpRect.left - rv.paddingLeft
            if (dx < 0 && left < 0) {
                scrollX = left
            } else if (dx > 0) {
                val right = x + view.width + tmpRect.right - (rv.width - rv.paddingRight)
                if (right > 0) scrollX = right
            }
        }
        if (layout.canScrollVertically()) {
            val y = (selectedStartY + dy).toInt()
            val top = y - tmpRect.top - rv.paddingTop
            if (dy < 0 && top < 0) {
                scrollY = top
            } else if (dy > 0) {
                val bottom = y + view.height + tmpRect.bottom - (rv.height - rv.paddingBottom)
                if (bottom > 0) scrollY = bottom
            }
        }
        if (scrollX != 0) scrollX = callback.interpolateOutOfBoundsScroll(rv, view.width, scrollX, rv.width, duration)
        if (scrollY != 0) scrollY = callback.interpolateOutOfBoundsScroll(rv, view.height, scrollY, rv.height, duration)
        if (scrollX != 0 || scrollY != 0) {
            if (dragScrollStartTime == Long.MIN_VALUE) dragScrollStartTime = now
            rv.scrollBy(scrollX, scrollY)
            return true
        }
        dragScrollStartTime = Long.MIN_VALUE
        return false
    }

    private fun findSwapTargets(rv: RecyclerView, holder: ViewHolder) {
        swapTargets.clear()
        distances.clear()
        val margin = callback.getBoundingBoxMargin()
        val left = Math.round(selectedStartX + dx) - margin
        val top = Math.round(selectedStartY + dy) - margin
        val right = left + holder.itemView.width + 2 * margin
        val bottom = top + holder.itemView.height + 2 * margin
        val centerX = (left + right) / 2
        val centerY = (top + bottom) / 2
        val layout = rv.layoutManager ?: return
        for (i in 0 until layout.childCount) {
            val other = layout.getChildAt(i) ?: continue
            if (other === holder.itemView) continue
            if (other.bottom < top || other.top > bottom || other.right < left || other.left > right) continue
            val target = rv.getChildViewHolder(other) ?: continue
            if (callback.canDropOver(rv, holder, target)) {
                val x = abs(centerX - (other.left + other.right) / 2)
                val y = abs(centerY - (other.top + other.bottom) / 2)
                val distance = x * x + y * y
                var index = 0
                while (index < distances.size && distance > distances[index]) index++
                swapTargets.add(index, target)
                distances.add(index, distance)
            }
        }
    }

    private fun moveIfNecessary(rv: RecyclerView, holder: ViewHolder) {
        if (rv.isLayoutRequested || actionState != ACTION_STATE_DRAG) return
        val threshold = callback.getMoveThreshold(holder)
        val x = (selectedStartX + dx).toInt()
        val y = (selectedStartY + dy).toInt()
        val view = holder.itemView
        if (abs(y - view.top) < view.height * threshold && abs(x - view.left) < view.width * threshold) return
        findSwapTargets(rv, holder)
        if (swapTargets.isEmpty()) return
        val target = callback.chooseDropTarget(holder, swapTargets, x, y)
        if (target == null) {
            swapTargets.clear()
            distances.clear()
            return
        }
        val to = target.absoluteAdapterPosition
        val from = holder.absoluteAdapterPosition
        if (callback.onMove(rv, holder, target)) callback.onMoved(rv, holder, from, target, to, x, y)
    }

    override fun onChildViewAttachedToWindow(view: View) {}

    override fun onChildViewDetachedFromWindow(view: View) {
        removeDrawingOrderCallback(view)
        val rv = recyclerView ?: return
        val holder = rv.getChildViewHolder(view) ?: return
        if (holder === selected) {
            select(null, ACTION_STATE_IDLE)
        } else {
            endRecoverAnimation(holder, false)
            if (pendingCleanup.remove(holder.itemView)) callback.clearView(rv, holder)
        }
    }

    private fun endRecoverAnimation(holder: ViewHolder?, override: Boolean) {
        for (i in recoverAnimations.indices.reversed()) {
            val animation = recoverAnimations[i]
            if (animation.viewHolder === holder) {
                animation.overridden = animation.overridden || override
                if (!animation.ended) animation.cancel()
                recoverAnimations.removeAt(i)
                return
            }
        }
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        outRect.setEmpty()
    }

    private fun obtainVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = VelocityTracker.obtain()
    }

    private fun releaseVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun findSwipedView(rv: RecyclerView, event: MotionEvent): ViewHolder? {
        val layout = rv.layoutManager ?: return null
        if (activePointerId == ACTIVE_POINTER_ID_NONE) return null
        val index = event.findPointerIndex(activePointerId)
        if (index < 0) return null
        val x = abs(event.getX(index) - initialTouchX)
        val y = abs(event.getY(index) - initialTouchY)
        if (x < slop && y < slop) return null
        if (x > y && layout.canScrollHorizontally() || y > x && layout.canScrollVertically()) return null
        val child = findChildView(event) ?: return null
        return rv.getChildViewHolder(child)
    }

    private fun checkSelectForSwipe(rv: RecyclerView, action: Int, event: MotionEvent, index: Int) {
        if (selected != null || action != MotionEvent.ACTION_MOVE ||
            actionState == ACTION_STATE_DRAG || !callback.isItemViewSwipeEnabled()
        ) return
        if (rv.scrollState == RecyclerView.SCROLL_STATE_DRAGGING) return
        val holder = findSwipedView(rv, event) ?: return
        val flags = swipeFlags(callback.getAbsoluteMovementFlags(rv, holder))
        if (flags == 0) return
        val x = event.getX(index) - initialTouchX
        val y = event.getY(index) - initialTouchY
        if (abs(x) < slop && abs(y) < slop) return
        if (abs(x) > abs(y)) {
            if (x < 0 && (flags and LEFT) == 0 || x > 0 && (flags and RIGHT) == 0) return
        } else {
            if (y < 0 && (flags and UP) == 0 || y > 0 && (flags and DOWN) == 0) return
        }
        dx = 0f
        dy = 0f
        activePointerId = event.getPointerId(0)
        select(holder, ACTION_STATE_SWIPE)
    }

    private fun findChildView(event: MotionEvent): View? {
        val x = event.x
        val y = event.y
        selected?.itemView?.let {
            if (hitTest(it, x, y, selectedStartX + dx, selectedStartY + dy)) return it
        }
        for (i in recoverAnimations.indices.reversed()) {
            val animation = recoverAnimations[i]
            val view = animation.viewHolder.itemView
            if (hitTest(view, x, y, animation.x, animation.y)) return view
        }
        return recyclerView?.findChildViewUnder(x, y)
    }

    fun startDrag(viewHolder: ViewHolder) = startGesture(viewHolder, ACTION_STATE_DRAG)

    fun startSwipe(viewHolder: ViewHolder) = startGesture(viewHolder, ACTION_STATE_SWIPE)

    private fun startGesture(holder: ViewHolder, state: Int) {
        val rv = recyclerView ?: return
        val mask = if (state == ACTION_STATE_DRAG) ACTION_MODE_DRAG_MASK else ACTION_MODE_SWIPE_MASK
        if ((callback.getAbsoluteMovementFlags(rv, holder) and mask) == 0) {
            Log.e(TAG, "Cannot start gesture $state because it is disabled")
            return
        }
        if (holder.itemView.parent !== rv) {
            Log.e(TAG, "Cannot start a gesture on a view outside the attached RecyclerView")
            return
        }
        obtainVelocityTracker()
        dx = 0f
        dy = 0f
        select(holder, state)
    }

    private fun findAnimation(event: MotionEvent): RecoverAnimation? {
        if (recoverAnimations.isEmpty()) return null
        val target = findChildView(event)
        for (i in recoverAnimations.indices.reversed()) {
            val animation = recoverAnimations[i]
            if (animation.viewHolder.itemView === target) return animation
        }
        return null
    }

    private fun updateDxDy(event: MotionEvent, index: Int) {
        dx = event.getX(index) - initialTouchX
        dy = event.getY(index) - initialTouchY
        if ((selectedFlags and LEFT) == 0) dx = maxOf(0f, dx)
        if ((selectedFlags and RIGHT) == 0) dx = minOf(0f, dx)
        if ((selectedFlags and UP) == 0) dy = maxOf(0f, dy)
        if ((selectedFlags and DOWN) == 0) dy = minOf(0f, dy)
    }

    private fun swipeIfNecessary(rv: RecyclerView, holder: ViewHolder): Int {
        if (actionState == ACTION_STATE_DRAG) return 0
        val original = callback.getMovementFlags(rv, holder)
        val flags = swipeFlags(callback.convertToAbsoluteDirection(original, rv.layoutDirection))
        if (flags == 0) return 0
        val horizontalFirst = abs(dx) > abs(dy)
        var direction = checkSwipe(rv, holder, flags, horizontalFirst)
        if (direction == 0) direction = checkSwipe(rv, holder, flags, !horizontalFirst)
        if ((direction and (LEFT or RIGHT)) != 0 && (swipeFlags(original) and direction) == 0) {
            return Callback.convertToRelativeDirection(direction, rv.layoutDirection)
        }
        return direction
    }

    private fun checkSwipe(rv: RecyclerView, holder: ViewHolder, flags: Int, horizontal: Boolean): Int {
        val positive = if (horizontal) RIGHT else DOWN
        val negative = if (horizontal) LEFT else UP
        if ((flags and (positive or negative)) == 0) return 0
        val delta = if (horizontal) dx else dy
        val direction = if (delta > 0) positive else negative
        val tracker = velocityTracker
        if (tracker != null && activePointerId > -1) {
            tracker.computeCurrentVelocity(PIXELS_PER_SECOND, callback.getSwipeVelocityThreshold(maxSwipeVelocity))
            val xVelocity = tracker.getXVelocity(activePointerId)
            val yVelocity = tracker.getYVelocity(activePointerId)
            val velocity = if (horizontal) xVelocity else yVelocity
            val crossVelocity = if (horizontal) yVelocity else xVelocity
            val velocityDirection = if (velocity > 0f) positive else negative
            if ((velocityDirection and flags) != 0 && direction == velocityDirection &&
                abs(velocity) >= callback.getSwipeEscapeVelocity(swipeEscapeVelocity) && abs(velocity) > abs(crossVelocity)
            ) return velocityDirection
        }
        val threshold = (if (horizontal) rv.width else rv.height) * callback.getSwipeThreshold(holder)
        return if ((flags and direction) != 0 && abs(delta) > threshold) direction else 0
    }

    private fun addChildDrawingOrderCallback(rv: RecyclerView) {
        if (Build.VERSION.SDK_INT >= 21) return
        if (drawingOrderCallback == null) {
            drawingOrderCallback = RecyclerView.ChildDrawingOrderCallback { count, index ->
                val child = overdrawChild ?: return@ChildDrawingOrderCallback index
                if (overdrawChildPosition == -1) overdrawChildPosition = recyclerView?.indexOfChild(child) ?: -1
                when {
                    index == count - 1 -> overdrawChildPosition
                    index < overdrawChildPosition -> index
                    else -> index + 1
                }
            }
        }
        rv.setChildDrawingOrderCallback(drawingOrderCallback)
    }

    private fun removeDrawingOrderCallback(view: View) {
        if (view === overdrawChild) {
            overdrawChild = null
            if (drawingOrderCallback != null) recyclerView?.setChildDrawingOrderCallback(null)
        }
    }

    fun interface ViewDropHandler {
        fun prepareForDrop(view: View, target: View, x: Int, y: Int)
    }

    abstract class Callback {
        companion object {
            const val DEFAULT_DRAG_ANIMATION_DURATION = 200
            const val DEFAULT_SWIPE_ANIMATION_DURATION = 250
            private const val RELATIVE_DIR_FLAGS = START or END or
                ((START or END) shl DIRECTION_FLAG_COUNT) or ((START or END) shl (2 * DIRECTION_FLAG_COUNT))
            private const val ABS_HORIZONTAL_DIR_FLAGS = LEFT or RIGHT or
                ((LEFT or RIGHT) shl DIRECTION_FLAG_COUNT) or ((LEFT or RIGHT) shl (2 * DIRECTION_FLAG_COUNT))
            private const val DRAG_SCROLL_ACCELERATION_LIMIT_TIME_MS = 2000L

            @JvmStatic
            fun getDefaultUIUtil(): ItemTouchUIUtil = ItemTouchUIUtilImpl

            @JvmStatic
            fun convertToRelativeDirection(flags: Int, layoutDirection: Int): Int {
                val masked = flags and ABS_HORIZONTAL_DIR_FLAGS
                if (masked == 0) return flags
                val remaining = flags and masked.inv()
                if (layoutDirection == View.LAYOUT_DIRECTION_LTR) return remaining or (masked shl 2)
                val shifted = masked shl 1
                return remaining or (shifted and ABS_HORIZONTAL_DIR_FLAGS.inv()) or
                    ((shifted and ABS_HORIZONTAL_DIR_FLAGS) shl 2)
            }

            @JvmStatic
            fun makeMovementFlags(dragFlags: Int, swipeFlags: Int) =
                makeFlag(ACTION_STATE_IDLE, swipeFlags or dragFlags) or
                    makeFlag(ACTION_STATE_SWIPE, swipeFlags) or makeFlag(ACTION_STATE_DRAG, dragFlags)

            @JvmStatic
            fun makeFlag(actionState: Int, directions: Int) = directions shl (actionState * DIRECTION_FLAG_COUNT)
        }

        private var cachedMaxScrollSpeed = -1

        abstract fun getMovementFlags(recyclerView: RecyclerView, viewHolder: ViewHolder): Int

        open fun convertToAbsoluteDirection(flags: Int, layoutDirection: Int): Int {
            val masked = flags and RELATIVE_DIR_FLAGS
            if (masked == 0) return flags
            val remaining = flags and masked.inv()
            if (layoutDirection == View.LAYOUT_DIRECTION_LTR) return remaining or (masked shr 2)
            val shifted = masked shr 1
            return remaining or (shifted and RELATIVE_DIR_FLAGS.inv()) or ((shifted and RELATIVE_DIR_FLAGS) shr 2)
        }

        internal fun getAbsoluteMovementFlags(recyclerView: RecyclerView, viewHolder: ViewHolder) =
            convertToAbsoluteDirection(getMovementFlags(recyclerView, viewHolder), recyclerView.layoutDirection)

        open fun canDropOver(recyclerView: RecyclerView, current: ViewHolder, target: ViewHolder) = true

        abstract fun onMove(recyclerView: RecyclerView, viewHolder: ViewHolder, target: ViewHolder): Boolean

        open fun isLongPressDragEnabled() = true
        open fun isItemViewSwipeEnabled() = true
        open fun getBoundingBoxMargin() = 0
        open fun getSwipeThreshold(viewHolder: ViewHolder) = 0.5f
        open fun getMoveThreshold(viewHolder: ViewHolder) = 0.5f
        open fun getSwipeEscapeVelocity(defaultValue: Float) = defaultValue
        open fun getSwipeVelocityThreshold(defaultValue: Float) = defaultValue

        @JvmSuppressWildcards
        open fun chooseDropTarget(
            selected: ViewHolder, dropTargets: List<ViewHolder>, curX: Int, curY: Int,
        ): ViewHolder? {
            val source = selected.itemView
            val right = curX + source.width
            val bottom = curY + source.height
            val dx = curX - source.left
            val dy = curY - source.top
            var winner: ViewHolder? = null
            var winnerScore = -1
            for (i in dropTargets.indices) {
                val target = dropTargets[i]
                val view = target.itemView
                val horizontal = when {
                    dx > 0 && view.right < right && view.right > source.right -> abs(view.right - right)
                    dx < 0 && view.left > curX && view.left < source.left -> abs(view.left - curX)
                    else -> -1
                }
                val vertical = when {
                    dy < 0 && view.top > curY && view.top < source.top -> abs(view.top - curY)
                    dy > 0 && view.bottom < bottom && view.bottom > source.bottom -> abs(view.bottom - bottom)
                    else -> -1
                }
                val score = maxOf(horizontal, vertical)
                if (score > winnerScore) {
                    winnerScore = score
                    winner = target
                }
            }
            return winner
        }

        abstract fun onSwiped(viewHolder: ViewHolder, direction: Int)

        open fun onSelectedChanged(viewHolder: ViewHolder?, actionState: Int) {
            if (viewHolder != null) ItemTouchUIUtilImpl.onSelected(viewHolder.itemView)
        }

        open fun onMoved(
            recyclerView: RecyclerView, viewHolder: ViewHolder, fromPos: Int, target: ViewHolder, toPos: Int, x: Int, y: Int,
        ) {
            val layout = recyclerView.layoutManager ?: return
            val view = target.itemView
            if (layout is ViewDropHandler) {
                layout.prepareForDrop(viewHolder.itemView, view, x, y)
                return
            }
            if (layout.canScrollHorizontally()) {
                if (layout.getDecoratedLeft(view) <= recyclerView.paddingLeft) recyclerView.scrollToPosition(toPos)
                if (layout.getDecoratedRight(view) >= recyclerView.width - recyclerView.paddingRight) {
                    recyclerView.scrollToPosition(toPos)
                }
            }
            if (layout.canScrollVertically()) {
                if (layout.getDecoratedTop(view) <= recyclerView.paddingTop) recyclerView.scrollToPosition(toPos)
                if (layout.getDecoratedBottom(view) >= recyclerView.height - recyclerView.paddingBottom) {
                    recyclerView.scrollToPosition(toPos)
                }
            }
        }

        open fun clearView(recyclerView: RecyclerView, viewHolder: ViewHolder) {
            ItemTouchUIUtilImpl.clearView(viewHolder.itemView)
        }

        open fun onChildDraw(
            c: Canvas, recyclerView: RecyclerView, viewHolder: ViewHolder,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
        ) {
            ItemTouchUIUtilImpl.onDraw(c, recyclerView, viewHolder.itemView, dX, dY, actionState, isCurrentlyActive)
        }

        open fun onChildDrawOver(
            c: Canvas, recyclerView: RecyclerView, viewHolder: ViewHolder,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
        ) {
            ItemTouchUIUtilImpl.onDrawOver(c, recyclerView, viewHolder.itemView, dX, dY, actionState, isCurrentlyActive)
        }

        open fun getAnimationDuration(
            recyclerView: RecyclerView, animationType: Int, animateDx: Float, animateDy: Float,
        ): Long {
            val animator = recyclerView.itemAnimator
            return if (animationType == ANIMATION_TYPE_DRAG) {
                animator?.moveDuration ?: DEFAULT_DRAG_ANIMATION_DURATION.toLong()
            } else {
                animator?.removeDuration ?: DEFAULT_SWIPE_ANIMATION_DURATION.toLong()
            }
        }

        open fun interpolateOutOfBoundsScroll(
            recyclerView: RecyclerView, viewSize: Int, viewSizeOutOfBounds: Int, totalSize: Int, msSinceStartScroll: Long,
        ): Int {
            if (cachedMaxScrollSpeed == -1) {
                cachedMaxScrollSpeed = recyclerView.resources.getDimensionPixelSize(
                    R.dimen.item_touch_helper_max_drag_scroll_per_frame,
                )
            }
            val direction = Math.signum(viewSizeOutOfBounds.toFloat()).toInt()
            val ratio = minOf(1f, abs(viewSizeOutOfBounds).toFloat() / viewSize)
            val t = ratio - 1f
            val cappedScroll = (direction * cachedMaxScrollSpeed * (t * t * t * t * t + 1f)).toInt()
            val time = if (msSinceStartScroll > DRAG_SCROLL_ACCELERATION_LIMIT_TIME_MS) {
                1f
            } else {
                msSinceStartScroll.toFloat() / DRAG_SCROLL_ACCELERATION_LIMIT_TIME_MS
            }
            val value = (cappedScroll * (time * time * time * time * time)).toInt()
            return when {
                value != 0 -> value
                viewSizeOutOfBounds > 0 -> 1
                else -> -1
            }
        }
    }

    abstract class SimpleCallback(dragDirs: Int, swipeDirs: Int) : Callback() {
        private var defaultSwipeDirs = swipeDirs
        private var defaultDragDirs = dragDirs

        open fun setDefaultSwipeDirs(defaultSwipeDirs: Int) {
            this.defaultSwipeDirs = defaultSwipeDirs
        }

        open fun setDefaultDragDirs(defaultDragDirs: Int) {
            this.defaultDragDirs = defaultDragDirs
        }

        open fun getSwipeDirs(recyclerView: RecyclerView, viewHolder: ViewHolder) = defaultSwipeDirs
        open fun getDragDirs(recyclerView: RecyclerView, viewHolder: ViewHolder) = defaultDragDirs

        override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: ViewHolder) =
            makeMovementFlags(getDragDirs(recyclerView, viewHolder), getSwipeDirs(recyclerView, viewHolder))
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true

        override fun onLongPress(e: MotionEvent) {
            if (gestureListener !== this) return
            val rv = recyclerView ?: return
            val child = findChildView(e) ?: return
            val holder = rv.getChildViewHolder(child) ?: return
            if ((callback.getAbsoluteMovementFlags(rv, holder) and ACTION_MODE_DRAG_MASK) == 0) return
            if (e.getPointerId(0) != activePointerId) return
            val index = e.findPointerIndex(activePointerId)
            if (index < 0) return
            initialTouchX = e.getX(index)
            initialTouchY = e.getY(index)
            dx = 0f
            dy = 0f
            if (callback.isLongPressDragEnabled()) select(holder, ACTION_STATE_DRAG)
        }
    }

    private open class RecoverAnimation(
        val viewHolder: ViewHolder,
        val animationType: Int,
        val actionState: Int,
        private val startDx: Float,
        private val startDy: Float,
        private val targetX: Float,
        private val targetY: Float,
    ) : Animator.AnimatorListener {
        var pendingCleanup = false
        var x = 0f
            private set
        var y = 0f
            private set
        var overridden = false
        var ended = false
            private set
        private var fraction = 0f
        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            addUpdateListener { fraction = it.animatedFraction }
            setTarget(viewHolder.itemView)
            addListener(this@RecoverAnimation)
        }

        fun setDuration(duration: Long) {
            animator.duration = duration
        }

        fun start() {
            viewHolder.setIsRecyclable(false)
            animator.start()
        }

        fun cancel() = animator.cancel()

        fun update() {
            x = if (startDx == targetX) viewHolder.itemView.translationX else startDx + fraction * (targetX - startDx)
            y = if (startDy == targetY) viewHolder.itemView.translationY else startDy + fraction * (targetY - startDy)
        }

        override fun onAnimationStart(animation: Animator) {}

        override fun onAnimationEnd(animation: Animator) {
            if (!ended) viewHolder.setIsRecyclable(true)
            ended = true
        }

        override fun onAnimationCancel(animation: Animator) {
            fraction = 1f
        }

        override fun onAnimationRepeat(animation: Animator) {}
    }

    private object ItemTouchUIUtilImpl : ItemTouchUIUtil {
        override fun onDraw(
            c: Canvas, recyclerView: RecyclerView, view: View,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
        ) {
            if (Build.VERSION.SDK_INT >= 21 && isCurrentlyActive && view.getTag(R.id.item_touch_helper_previous_elevation) == null) {
                val originalElevation = view.elevation
                var max = 0f
                for (i in 0 until recyclerView.childCount) {
                    val child = recyclerView.getChildAt(i)
                    if (child !== view && child.elevation > max) max = child.elevation
                }
                view.elevation = 1f + max
                view.setTag(R.id.item_touch_helper_previous_elevation, originalElevation)
            }
            view.translationX = dX
            view.translationY = dY
        }

        override fun onDrawOver(
            c: Canvas, recyclerView: RecyclerView, view: View,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
        ) {}

        override fun clearView(view: View) {
            if (Build.VERSION.SDK_INT >= 21) {
                val original = view.getTag(R.id.item_touch_helper_previous_elevation)
                if (original is Float) view.elevation = original
                view.setTag(R.id.item_touch_helper_previous_elevation, null)
            }
            view.translationX = 0f
            view.translationY = 0f
        }

        override fun onSelected(view: View) {}
    }
}
