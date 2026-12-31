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

package ml.docilealligator.infinityforreddit.video.videoautoplay.widget

import android.app.Activity
import android.content.Context
import android.content.Context.POWER_SERVICE
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Parcel
import android.os.Parcelable
import android.os.PowerManager
import android.util.AttributeSet
import android.util.Log
import android.util.SparseArray
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver.OnGlobalLayoutListener
import androidx.annotation.CallSuper
import androidx.annotation.ColorInt
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.WindowInsetsCompat
import androidx.customview.view.AbsSavedState
import androidx.recyclerview.widget.RecyclerView
import java.lang.ref.WeakReference
import java.util.IdentityHashMap
import java.util.concurrent.atomic.AtomicBoolean
import ml.docilealligator.infinityforreddit.video.videoautoplay.CacheManager
import ml.docilealligator.infinityforreddit.video.videoautoplay.PlayerDispatcher
import ml.docilealligator.infinityforreddit.video.videoautoplay.PlayerSelector
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer
import ml.docilealligator.infinityforreddit.video.videoautoplay.annotations.RemoveIn
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo

/** Selects attached players on idle and uses [cacheManager] to retain positions across recycling. */
@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
open class Container @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : RecyclerView(context, attrs, defStyleAttr) {
    private val playerManager = PlayerManager()
    private val playbackInfoCache = PlaybackInfoCache(this)
    private val dataObserver = ToroDataObserver()
    private val tmpStates = SparseArray<PlaybackInfo>()
    private var playerDispatcher = PlayerDispatcher.DEFAULT
    private var animatorFinishHandler: Handler? = null
    private var behaviorCallback: BehaviorCallback? = null
    private var recycleListener: RecyclerListenerImpl? = null
    private var screenState = SCREEN_STATE_OFF
    private val pendingLayouts = IdentityHashMap<View, OnGlobalLayoutListener>()
    private val childLayoutChangeListener = ChildLayoutChangeListener(this)
    private val behavior: Behavior?
        get() = (layoutParams as? CoordinatorLayout.LayoutParams)?.behavior as? Behavior

    var playerInitializer: Initializer = Initializer.DEFAULT
    var playerSelector: PlayerSelector? = PlayerSelector.DEFAULT
        set(value) {
            if (field === value) return
            field = value
            onScrollStateChanged(SCROLL_STATE_IDLE)
        }

    var cacheManager: CacheManager? = null
        set(value) {
            if (field === value) return
            playbackInfoCache.clearCache()
            field = value
        }

    init {
        requestDisallowInterceptTouchEvent(true)
    }

    final override fun setRecyclerListener(listener: RecyclerListener?) {
        val wrapper = recycleListener ?: RecyclerListenerImpl().also { recycleListener = it }
        wrapper.delegate = listener
        super.setRecyclerListener(wrapper)
    }

    @CallSuper
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        adapter?.let(dataObserver::registerAdapter)
        if (animatorFinishHandler == null) {
            animatorFinishHandler = Handler(Looper.getMainLooper()) {
                onScrollStateChanged(SCROLL_STATE_IDLE)
                true
            }
        }
        val power = context.getSystemService(POWER_SERVICE) as? PowerManager
        screenState = if (power?.isScreenOn == true) SCREEN_STATE_ON else SCREEN_STATE_OFF
        if (recycleListener == null) setRecyclerListener(DEFAULT_LISTENER)
        playbackInfoCache.onAttach()
        playerManager.onAttach()
        behavior?.onViewAttached(this)
    }

    @CallSuper
    override fun onDetachedFromWindow() {
        for ((child, listener) in pendingLayouts) {
            child.viewTreeObserver.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
        }
        pendingLayouts.clear()
        super.onDetachedFromWindow()
        behavior?.onViewDetached()
        if (recycleListener?.delegate === DEFAULT_LISTENER) {
            super.setRecyclerListener(null)
            recycleListener = null
        }
        animatorFinishHandler?.removeCallbacksAndMessages(null)
        animatorFinishHandler = null

        val players = playerManager.getPlayers()
        for (i in players.indices.reversed()) {
            saveAndPause(players[i])
            playerManager.release(players[i])
        }
        playerManager.clear()
        playerManager.onDetach()
        playbackInfoCache.onDetach()
        dataObserver.registerAdapter(null)
    }

    /** Subclasses can subtract bars drawn over the list in window coordinates. */
    open fun clipToViewport(contentRect: Rect) {}

    fun filterBy(filter: Filter): List<ToroPlayer> =
        playerManager.getPlayers().apply {
            retainAll { filter.accept(it) }
            sortWith(Common.ORDER_COMPARATOR)
        }

    @CallSuper
    override fun onChildAttachedToWindow(child: View) {
        super.onChildAttachedToWindow(child)
        child.addOnLayoutChangeListener(childLayoutChangeListener)
        val player = getChildViewHolder(child) as? ToroPlayer ?: return
        playbackInfoCache.onPlayerAttached(player)
        if (playerManager.manages(player)) {
            Log.w(TAG, "Already managed player [$player]")
            if (scrollState == SCROLL_STATE_IDLE && !player.isPlaying()) {
                playerManager.play(player, playerDispatcher)
            }
        } else {
            val listener = object : OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    // A layout dispatch can still hold a snapshot after a detach/rebind.
                    if (pendingLayouts[child] !== this) return
                    removePendingLayout(child)
                    if (child.parent === this@Container && Common.allowsToPlay(player) &&
                        playerManager.attachPlayer(player)
                    ) dispatchUpdateOnAnimationFinished(false)
                }
            }
            removePendingLayout(child)
            pendingLayouts[child] = listener
            child.viewTreeObserver.addOnGlobalLayoutListener(listener)
        }
    }

    private fun removePendingLayout(child: View) {
        val listener = pendingLayouts.remove(child) ?: return
        child.viewTreeObserver.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
    }

    @CallSuper
    override fun onChildDetachedFromWindow(child: View) {
        super.onChildDetachedFromWindow(child)
        removePendingLayout(child)
        child.removeOnLayoutChangeListener(childLayoutChangeListener)
        val player = getChildViewHolder(child) as? ToroPlayer ?: return
        val managed = playerManager.manages(player)
        if (player.isPlaying()) {
            if (!managed) player.pause()
            savePlaybackInfo(player.getPlayerOrder(), player.getCurrentPlaybackInfo())
            playerManager.pause(player)
        }
        if (managed) playerManager.detachPlayer(player)
        playbackInfoCache.onPlayerDetached(player)
        dispatchUpdateOnAnimationFinished(true)
        if (!playerManager.release(player)) player.release()
    }

    private fun saveAndPause(player: ToroPlayer) {
        if (!player.isPlaying()) {
            playerManager.recycle(player)
            return
        }
        savePlaybackInfo(player.getPlayerOrder(), player.getCurrentPlaybackInfo())
        playerManager.pause(player)
    }

    @CallSuper
    override fun onScrollStateChanged(state: Int) {
        for (player in playerManager.getPlayers()) {
            if (Common.allowsToPlay(player)) continue
            saveAndPause(player)
            if (!playerManager.release(player)) player.release()
            playerManager.detachPlayer(player)
        }

        val layout = layoutManager
        if (layout == null || layout.childCount == 0 || state != SCROLL_STATE_IDLE) {
            playerManager.deferPlaybacks()
            return
        }
        for (i in 0 until layout.childCount) {
            val child = layout.getChildAt(i) ?: continue
            val player = getChildViewHolder(child) as? ToroPlayer ?: continue
            if (!Common.allowsToPlay(player)) continue
            if (!playerManager.manages(player)) playerManager.attachPlayer(player)
            if (!player.isPlaying()) playerManager.initialize(player, this)
        }

        val players = playerManager.getPlayers()
        if (players.isEmpty()) return
        val candidates = players.filterTo(ArrayList(players.size)) { it.wantsToPlay() }
        candidates.sortWith(Common.ORDER_COMPARATOR)
        val selected = playerSelector?.select(this, candidates).orEmpty()
        for (player in selected) {
            if (!player.isPlaying()) playerManager.play(player, playerDispatcher)
        }
        for (player in players) if (player !in selected) saveAndPause(player)
    }

    fun setPlayerDispatcher(playerDispatcher: PlayerDispatcher) {
        this.playerDispatcher = playerDispatcher
    }

    fun setBehaviorCallback(behaviorCallback: BehaviorCallback?) {
        this.behaviorCallback = behaviorCallback
    }

    private fun dispatchUpdateOnAnimationFinished(immediate: Boolean) {
        if (scrollState != SCROLL_STATE_IDLE) return
        val handler = animatorFinishHandler ?: return
        val animator = itemAnimator
        val duration = if (immediate || animator == null) SOME_BLINKS else with(animator) {
            maxOf(maxOf(addDuration, moveDuration), maxOf(removeDuration, changeDuration))
        }
        fun schedule() {
            if (handler !== animatorFinishHandler) return
            handler.removeCallbacksAndMessages(null)
            handler.sendEmptyMessageDelayed(-1, duration)
        }
        if (animator != null) animator.isRunning { schedule() } else schedule()
    }

    @CallSuper
    override fun setAdapter(adapter: Adapter<*>?) {
        super.setAdapter(adapter)
        dataObserver.registerAdapter(adapter)
    }

    @CallSuper
    override fun swapAdapter(adapter: Adapter<*>?, removeAndRecycleExistingViews: Boolean) {
        super.swapAdapter(adapter, removeAndRecycleExistingViews)
        dataObserver.registerAdapter(adapter)
    }

    fun savePlaybackInfo(order: Int, playbackInfo: PlaybackInfo?) {
        if (playbackInfo != null) playbackInfoCache.savePlaybackInfo(order, playbackInfo)
    }

    fun getPlaybackInfo(order: Int) = playbackInfoCache.getPlaybackInfo(order)

    @RemoveIn(version = "3.6.0")
    @Deprecated("Use getLatestPlaybackInfos()")
    open fun getSavedPlayerOrders(): List<Int> = playbackInfoCache.savedOrders

    open fun getLatestPlaybackInfos(): SparseArray<PlaybackInfo> {
        for (player in filterBy(Filter.PLAYING)) {
            savePlaybackInfo(player.getPlayerOrder(), player.getCurrentPlaybackInfo())
        }
        return playbackInfoCache.saveStates()
    }

    @CallSuper
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        when (visibility) {
            GONE -> playerManager.getPlayers().forEach(::saveAndPause)
            VISIBLE -> restoreTemporaryStates()
        }
        dispatchWindowVisibilityMayChange()
    }

    override fun onScreenStateChanged(screenState: Int) {
        super.onScreenStateChanged(screenState)
        this.screenState = screenState
        dispatchWindowVisibilityMayChange()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        dispatchWindowVisibilityMayChange()
    }

    private fun dispatchWindowVisibilityMayChange() {
        if (screenState == SCREEN_STATE_OFF) {
            playerManager.getPlayers().forEach(::saveAndPause)
        } else if (screenState == SCREEN_STATE_ON && hasFocus() && hasWindowFocus()) {
            restoreTemporaryStates()
        }
    }

    private fun restoreTemporaryStates() {
        for (i in 0 until tmpStates.size()) savePlaybackInfo(tmpStates.keyAt(i), tmpStates.valueAt(i))
        tmpStates.clear()
        dispatchUpdateOnAnimationFinished(true)
    }

    override fun onSaveInstanceState(): Parcelable {
        val superState = super.onSaveInstanceState() ?: AbsSavedState.EMPTY_STATE
        val players = playerManager.getPlayers()
        players.forEach(::saveAndPause)
        val states = playbackInfoCache.saveStates()
        if ((context as? Activity)?.isChangingConfigurations == true) {
            for (player in players) {
                if (!playerManager.release(player)) player.release()
                playerManager.detachPlayer(player)
            }
        }
        for (i in 0 until states.size()) {
            states.valueAt(i)?.let { tmpStates.put(states.keyAt(i), it) }
        }
        return PlayerViewState(superState).apply { statesCache = states }
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is PlayerViewState) return super.onRestoreInstanceState(state)
        super.onRestoreInstanceState(state.superState)
        state.statesCache?.let(playbackInfoCache::restoreStates)
    }

    open class PlayerViewState : AbsSavedState {
        internal var statesCache: SparseArray<*>? = null

        internal constructor(superState: Parcelable) : super(superState)

        @JvmOverloads
        internal constructor(source: Parcel, loader: ClassLoader? = null) : super(source, loader) {
            statesCache = source.readSparseArray<Any>(loader ?: PlaybackInfo::class.java.classLoader)
        }

        @Suppress("UNCHECKED_CAST")
        override fun writeToParcel(dest: Parcel, flags: Int) {
            super.writeToParcel(dest, flags)
            dest.writeSparseArray(statesCache as? SparseArray<Any>)
        }

        override fun toString() = "Cache{states=$statesCache}"

        companion object {
            @JvmField
            val CREATOR: Parcelable.Creator<PlayerViewState> =
                object : Parcelable.ClassLoaderCreator<PlayerViewState> {
                    override fun createFromParcel(source: Parcel, loader: ClassLoader?) =
                        PlayerViewState(source, loader)

                    override fun createFromParcel(source: Parcel) = PlayerViewState(source)
                    override fun newArray(size: Int) = arrayOfNulls<PlayerViewState>(size)
                }
        }
    }

    private inner class ToroDataObserver : AdapterDataObserver() {
        private var registered: Adapter<*>? = null

        fun registerAdapter(adapter: Adapter<*>?) {
            if (registered === adapter) return
            registered?.unregisterAdapterDataObserver(this)
            registered?.unregisterAdapterDataObserver(playbackInfoCache)
            registered = adapter
            adapter?.registerAdapterDataObserver(this)
            adapter?.registerAdapterDataObserver(playbackInfoCache)
        }

        override fun onChanged() = dispatchUpdateOnAnimationFinished(true)
        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) =
            dispatchUpdateOnAnimationFinished(false)
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) =
            dispatchUpdateOnAnimationFinished(false)
        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) =
            dispatchUpdateOnAnimationFinished(false)
        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) =
            dispatchUpdateOnAnimationFinished(false)
    }

    private inner class RecyclerListenerImpl : RecyclerListener {
        var delegate: RecyclerListener? = null

        override fun onViewRecycled(holder: ViewHolder) {
            delegate?.onViewRecycled(holder)
            if (holder is ToroPlayer) playerManager.recycle(holder)
        }
    }

    fun interface Filter {
        fun accept(player: ToroPlayer): Boolean

        companion object {
            @JvmField val PLAYING = Filter { it.isPlaying() }
            @JvmField val MANAGING = Filter { true }
        }
    }

    open class Behavior(private val delegate: CoordinatorLayout.Behavior<in Container>) :
        CoordinatorLayout.Behavior<Container>(), Handler.Callback {
        private var callback: BehaviorCallback? = null
        private val scrollConsumed = AtomicBoolean()
        private var handler: Handler? = null

        internal fun onViewAttached(container: Container) {
            if (handler == null) handler = Handler(Looper.getMainLooper(), this)
            callback = container.behaviorCallback
        }

        internal fun onViewDetached() {
            clearHandler()
            callback = null
        }

        private fun clearHandler() {
            handler?.removeCallbacksAndMessages(null)
            handler = null
        }

        override fun handleMessage(msg: Message): Boolean {
            val callback = callback ?: return true
            when (msg.what) {
                EVENT_SCROLL, EVENT_TOUCH -> {
                    scrollConsumed.set(false)
                    handler?.removeMessages(EVENT_IDLE)
                    handler?.sendEmptyMessageDelayed(EVENT_IDLE, EVENT_DELAY)
                }
                EVENT_IDLE -> if (!scrollConsumed.getAndSet(true)) callback.onFinishInteraction()
            }
            return true
        }

        private fun notifyInteraction(event: Int) {
            handler?.removeCallbacksAndMessages(null)
            handler?.sendEmptyMessage(event)
        }

        override fun onInterceptTouchEvent(parent: CoordinatorLayout, child: Container, ev: MotionEvent): Boolean {
            notifyInteraction(EVENT_TOUCH)
            return delegate.onInterceptTouchEvent(parent, child, ev)
        }

        override fun onTouchEvent(parent: CoordinatorLayout, child: Container, ev: MotionEvent): Boolean {
            notifyInteraction(EVENT_TOUCH)
            return delegate.onTouchEvent(parent, child, ev)
        }

        override fun onStartNestedScroll(
            layout: CoordinatorLayout,
            child: Container,
            directTargetChild: View,
            target: View,
            axes: Int,
            type: Int,
        ): Boolean {
            notifyInteraction(EVENT_SCROLL)
            return delegate.onStartNestedScroll(layout, child, directTargetChild, target, axes, type)
        }

        override fun onAttachedToLayoutParams(params: CoordinatorLayout.LayoutParams) {
            if (handler == null) handler = Handler(Looper.getMainLooper(), this)
            delegate.onAttachedToLayoutParams(params)
        }

        override fun onDetachedFromLayoutParams() {
            clearHandler()
            delegate.onDetachedFromLayoutParams()
        }

        @ColorInt
        override fun getScrimColor(parent: CoordinatorLayout, child: Container) =
            delegate.getScrimColor(parent, child)

        override fun getScrimOpacity(parent: CoordinatorLayout, child: Container) =
            delegate.getScrimOpacity(parent, child)

        override fun blocksInteractionBelow(parent: CoordinatorLayout, child: Container) =
            delegate.blocksInteractionBelow(parent, child)

        override fun layoutDependsOn(parent: CoordinatorLayout, child: Container, dependency: View) =
            delegate.layoutDependsOn(parent, child, dependency)

        override fun onDependentViewChanged(parent: CoordinatorLayout, child: Container, dependency: View) =
            delegate.onDependentViewChanged(parent, child, dependency)

        override fun onDependentViewRemoved(parent: CoordinatorLayout, child: Container, dependency: View) =
            delegate.onDependentViewRemoved(parent, child, dependency)

        override fun onMeasureChild(
            parent: CoordinatorLayout,
            child: Container,
            parentWidthMeasureSpec: Int,
            widthUsed: Int,
            parentHeightMeasureSpec: Int,
            heightUsed: Int,
        ) =
            delegate.onMeasureChild(parent, child, parentWidthMeasureSpec, widthUsed, parentHeightMeasureSpec, heightUsed)

        override fun onLayoutChild(parent: CoordinatorLayout, child: Container, layoutDirection: Int) =
            delegate.onLayoutChild(parent, child, layoutDirection)

        override fun onNestedScrollAccepted(
            layout: CoordinatorLayout,
            child: Container,
            directTargetChild: View,
            target: View,
            axes: Int,
            type: Int,
        ) =
            delegate.onNestedScrollAccepted(layout, child, directTargetChild, target, axes, type)

        override fun onStopNestedScroll(layout: CoordinatorLayout, child: Container, target: View, type: Int) =
            delegate.onStopNestedScroll(layout, child, target, type)

        override fun onNestedScroll(
            layout: CoordinatorLayout,
            child: Container,
            target: View,
            dxConsumed: Int,
            dyConsumed: Int,
            dxUnconsumed: Int,
            dyUnconsumed: Int,
            type: Int,
        ) =
            delegate.onNestedScroll(layout, child, target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type)

        override fun onNestedPreScroll(
            layout: CoordinatorLayout,
            child: Container,
            target: View,
            dx: Int,
            dy: Int,
            consumed: IntArray,
            type: Int,
        ) =
            delegate.onNestedPreScroll(layout, child, target, dx, dy, consumed, type)

        override fun onNestedFling(
            layout: CoordinatorLayout,
            child: Container,
            target: View,
            velocityX: Float,
            velocityY: Float,
            consumed: Boolean,
        ) =
            delegate.onNestedFling(layout, child, target, velocityX, velocityY, consumed)

        override fun onNestedPreFling(
            layout: CoordinatorLayout,
            child: Container,
            target: View,
            velocityX: Float,
            velocityY: Float,
        ) =
            delegate.onNestedPreFling(layout, child, target, velocityX, velocityY)

        override fun onApplyWindowInsets(layout: CoordinatorLayout, child: Container, insets: WindowInsetsCompat) =
            delegate.onApplyWindowInsets(layout, child, insets)

        override fun onRequestChildRectangleOnScreen(
            layout: CoordinatorLayout,
            child: Container,
            rectangle: Rect,
            immediate: Boolean,
        ) =
            delegate.onRequestChildRectangleOnScreen(layout, child, rectangle, immediate)

        override fun onRestoreInstanceState(parent: CoordinatorLayout, child: Container, state: Parcelable) =
            delegate.onRestoreInstanceState(parent, child, state)

        override fun onSaveInstanceState(parent: CoordinatorLayout, child: Container) =
            delegate.onSaveInstanceState(parent, child)

        override fun getInsetDodgeRect(parent: CoordinatorLayout, child: Container, rect: Rect) =
            delegate.getInsetDodgeRect(parent, child, rect)

        private companion object {
            const val EVENT_IDLE = 1
            const val EVENT_SCROLL = 2
            const val EVENT_TOUCH = 3
            const val EVENT_DELAY = 150L
        }
    }

    fun interface BehaviorCallback {
        fun onFinishInteraction()
    }

    fun interface Initializer {
        fun initPlaybackInfo(order: Int): PlaybackInfo

        companion object {
            @JvmField val DEFAULT = Initializer { PlaybackInfo() }
        }
    }

    private class ChildLayoutChangeListener(container: Container) : OnLayoutChangeListener {
        private val containerRef = WeakReference(container)

        override fun onLayoutChange(
            v: View, left: Int, top: Int, right: Int, bottom: Int,
            oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int,
        ) {
            if (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom) {
                containerRef.get()?.dispatchUpdateOnAnimationFinished(false)
            }
        }
    }

    private companion object {
        const val TAG = "ToroLib:Container"
        const val SOME_BLINKS = 50L
        val DEFAULT_LISTENER = RecyclerListener {}
    }
}
