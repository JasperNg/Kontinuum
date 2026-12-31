package ml.docilealligator.infinityforreddit.fragments

import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bumptech.glide.Glide
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Provider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.adapters.CompactThumbnailPreloader
import ml.docilealligator.infinityforreddit.adapters.Paging3LoadingStateAdapter
import ml.docilealligator.infinityforreddit.adapters.PostRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.asynctasks.LoadSubredditIcon
import ml.docilealligator.infinityforreddit.asynctasks.LoadUserData
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.AdjustableTouchSlopItemTouchHelper
import ml.docilealligator.infinityforreddit.customviews.CustomToroContainer
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.customviews.SwipeActionPainter
import ml.docilealligator.infinityforreddit.customviews.TopBufferItemDecoration
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.ChangeAutoplayNsfwVideosEvent
import ml.docilealligator.infinityforreddit.events.ChangeCompactLayoutToolbarHiddenByDefaultEvent
import ml.docilealligator.infinityforreddit.events.ChangeDataSavingModeEvent
import ml.docilealligator.infinityforreddit.events.ChangeDefaultLinkPostLayoutEvent
import ml.docilealligator.infinityforreddit.events.ChangeDisableImagePreviewEvent
import ml.docilealligator.infinityforreddit.events.ChangeEasierToWatchInFullScreenEvent
import ml.docilealligator.infinityforreddit.events.ChangeEnableSwipeActionSwitchEvent
import ml.docilealligator.infinityforreddit.events.ChangeFixedHeightPreviewInCardEvent
import ml.docilealligator.infinityforreddit.events.ChangeHidePostFlairEvent
import ml.docilealligator.infinityforreddit.events.ChangeHidePostTypeEvent
import ml.docilealligator.infinityforreddit.events.ChangeHideSubredditAndUserPrefixEvent
import ml.docilealligator.infinityforreddit.events.ChangeHideTextPostContent
import ml.docilealligator.infinityforreddit.events.ChangeHideTheNumberOfCommentsEvent
import ml.docilealligator.infinityforreddit.events.ChangeHideTheNumberOfVotesEvent
import ml.docilealligator.infinityforreddit.events.ChangeLongPressToHideToolbarInCompactLayoutEvent
import ml.docilealligator.infinityforreddit.events.ChangeMuteAutoplayingVideosEvent
import ml.docilealligator.infinityforreddit.events.ChangeMuteNSFWVideoEvent
import ml.docilealligator.infinityforreddit.events.ChangeNSFWBlurEvent
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.ChangeOnlyDisablePreviewInVideoAndGifPostsEvent
import ml.docilealligator.infinityforreddit.events.ChangePostFeedMaxResolutionEvent
import ml.docilealligator.infinityforreddit.events.ChangePostLayoutEvent
import ml.docilealligator.infinityforreddit.events.ChangePullToRefreshEvent
import ml.docilealligator.infinityforreddit.events.ChangeRememberMutingOptionInPostFeedEvent
import ml.docilealligator.infinityforreddit.events.ChangeShowAbsoluteNumberOfVotesEvent
import ml.docilealligator.infinityforreddit.events.ChangeShowElapsedTimeEvent
import ml.docilealligator.infinityforreddit.events.ChangeSpoilerBlurEvent
import ml.docilealligator.infinityforreddit.events.ChangeStartAutoplayVisibleAreaOffsetEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionLevelsEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionThresholdEvent
import ml.docilealligator.infinityforreddit.events.ChangeTimeFormatEvent
import ml.docilealligator.infinityforreddit.events.ChangeVibrateWhenActionTriggeredEvent
import ml.docilealligator.infinityforreddit.events.ChangeVideoAutoplayEvent
import ml.docilealligator.infinityforreddit.events.ChangeVoteButtonsPositionEvent
import ml.docilealligator.infinityforreddit.events.PostPositionUpdateEventToPostList
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostList
import ml.docilealligator.infinityforreddit.events.ShowDividerInCompactLayoutPreferenceEvent
import ml.docilealligator.infinityforreddit.events.ShowThumbnailOnTheLeftInCompactLayoutEvent
import ml.docilealligator.infinityforreddit.events.UserTagChangedEvent
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ScrollAnchor
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.SwipeActionLevels
import ml.docilealligator.infinityforreddit.utils.SwipeActionPreferences
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.booleanLiveData
import ml.docilealligator.infinityforreddit.utils.stringLiveData
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoCreator
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container
import okhttp3.OkHttpClient
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

/** Draw the swipe action while dragging and spring back after consuming it once. */
internal class FeedSwipeCallback(
    private val painter: SwipeActionPainter,
    private val canSwipe: (RecyclerView.ViewHolder) -> Boolean,
    private val onAction: (RecyclerView.ViewHolder, Int) -> Unit,
) : AdjustableTouchSlopItemTouchHelper.Callback() {
    var shouldSwipeBack = false

    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) =
        makeMovementFlags(0, if (canSwipe(viewHolder)) ItemTouchHelper.START or ItemTouchHelper.END else 0)

    override fun onMove(
        recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder,
    ) = false

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = 1f

    override fun convertToAbsoluteDirection(flags: Int, layoutDirection: Int): Int {
        if (!shouldSwipeBack) return super.convertToAbsoluteDirection(flags, layoutDirection)
        shouldSwipeBack = false
        return 0
    }

    override fun onChildDraw(
        c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
        dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
    ) {
        val item = viewHolder.itemView
        if (isCurrentlyActive) painter.onDrag(item, dX)
        val travel = painter.draw(c, item, dX)
        if (!isCurrentlyActive) {
            val action = painter.consumeAction()
            if (action != SwipeActionLevels.NONE) onAction(viewHolder, action)
        }
        super.onChildDraw(c, recyclerView, viewHolder, travel, dY, actionState, isCurrentlyActive)
    }
}

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
abstract class PostFragmentBase : Fragment(), FragmentCommunicator {
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor
    @Inject lateinit var mVideoMuteManager: VideoMuteManager
    @Inject @field:Named("redgifs") lateinit var mRedgifsRetrofit: Retrofit
    @Inject lateinit var mStreamableApiProvider: Provider<StreamableAPI>
    @Inject @field:Named("short_clip") lateinit var mShortClipOkHttpClient: OkHttpClient
    @Inject @field:Named("image_host") lateinit var mImageHostOkHttpClient: OkHttpClient
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @field:Named("post_feed_scrolled_position_cache") lateinit var mPostFeedScrolledPositionSharedPreferences: SharedPreferences
    @Inject lateinit var mExoCreator: ExoCreator
    @Inject lateinit var loader: UserProfileImagesBatchLoader

    protected val mActivity get() = requireActivity() as BaseActivity
    protected abstract val recycler: CustomToroContainer?
    protected abstract val swipeRefresh: SwipeRefreshLayout?
    protected abstract val info: View?
    protected abstract val infoText: TextView?
    protected abstract val infoImage: ImageView?
    protected var mAdapter: PostRecyclerViewAdapter? = null
    protected var compactThumbnailPreloader: CompactThumbnailPreloader? = null
        private set
    protected var lazyModeItem: MenuItem? = null
    protected var hasPost = false
    protected var postLayout = 0
    protected val mainHandler = Handler(Looper.getMainLooper())
    var postFragmentId = 0L
        protected set
    var isInLazyMode = false
        protected set

    private var lazyModePaused = false
    private var lazyPosition = RecyclerView.NO_POSITION
    private var lazyInterval = 2.5f
    private val lazyDelay get() = (lazyInterval * 1000).toLong()
    private val resumeTimer = Runnable { resumeLazyMode(true) }
    private val lazyStep = object : Runnable {
        override fun run() {
            val list = recycler ?: return
            if (!isInLazyMode || lazyModePaused) return
            if (lazyPosition == RecyclerView.NO_POSITION) lazyPosition = firstPosition()
            if (lazyPosition >= 0 && lazyPosition + 1 < (mAdapter?.itemCount ?: 0)) {
                val scroller = object : LinearSmoothScroller(list.context) {
                    override fun getVerticalSnapPreference() = SNAP_TO_START
                }
                scroller.targetPosition = ++lazyPosition
                list.layoutManager?.startSmoothScroll(scroller)
            }
            mainHandler.postDelayed(this, lazyDelay)
        }
    }

    private val icons = HashMap<String, String?>()
    private var postFeedTopBufferPx = 0
    private var recyclerViewWidth = 0
    private var swipeActionEnabled = false
    private var painter: SwipeActionPainter? = null
    private var touchHelper: AdjustableTouchSlopItemTouchHelper? = null
    private val loadListener: (CombinedLoadStates) -> Unit = ::onLoadState
    private var pendingAnchorRestore: ((CombinedLoadStates) -> Unit)? = null
    private var pendingScrollToPostEvent: PostPositionUpdateEventToPostList? = null
    private val updateWidth = Runnable {
        mAdapter?.let {
            provideItemWidth(it)
            refreshAdapter()
        }
    }
    private val layoutListener = View.OnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
        val width = right - left
        if (width != recyclerViewWidth) {
            recyclerViewWidth = width
            v.removeCallbacks(updateWidth)
            v.post(updateWidth)
        }
    }

    protected fun initializeFeed(root: View, list: CustomToroContainer, swipe: SwipeRefreshLayout) {
        setHasOptionsMenu(true)
        applyTheme()
        if (mActivity.isImmersiveInterfaceRespectForcedEdgeToEdge) {
            ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
                val bottom = Utils.getInsets(insets, false, mActivity.isForcedImmersiveInterface).bottom
                list.setPadding(0, 0, 0, bottom)
                WindowInsetsCompat.CONSUMED
            }
        }
        list.addOnWindowFocusChangedListener { mAdapter?.setCanPlayVideo(it) }
        swipe.isEnabled = mSharedPreferences.getBoolean(Prefs.PULL_TO_REFRESH, true)
        swipe.setOnRefreshListener(::refresh)
        (activity as? RecyclerViewContentScrollingInterface)?.let { host ->
            list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dy > 0) host.contentScrollDown() else if (dy < 0) host.contentScrollUp()
                }
            })
        }
        lazyInterval = Prefs.getFloat(mSharedPreferences, Prefs.LAZY_MODE_INTERVAL_KEY, "2.5")
        val actions = SwipeActionPainter(mActivity, mCustomThemeWrapper, false)
        painter = actions
        actions.vibrateWhenActionTriggered = mSharedPreferences.getBoolean(Prefs.VIBRATE_WHEN_ACTION_TRIGGERED, true)
        configureSwipeActionLevels()
        val callback = FeedSwipeCallback(actions, { holder ->
            (holder is PostRecyclerViewAdapter.PostBaseViewHolder ||
                holder is PostRecyclerViewAdapter.PostCompactBaseViewHolder) && isRecyclerViewItemSwipeable(holder)
        }) { holder, action -> mAdapter?.onItemSwipe(holder, action) }
        touchHelper = AdjustableTouchSlopItemTouchHelper(callback)
        list.setOnTouchListener { _, event ->
            callback.shouldSwipeBack = event.action == MotionEvent.ACTION_CANCEL || event.action == MotionEvent.ACTION_UP
            if (isInLazyMode) pauseLazyMode(true)
            false
        }
        list.addOnLayoutChangeListener(layoutListener)
        compactThumbnailPreloader = CompactThumbnailPreloader(list, { mAdapter }, Glide.with(this))
            .also(list::addOnScrollListener)
        observePreferences()
    }

    protected fun attachAdapter(list: CustomToroContainer, adapter: PostRecyclerViewAdapter) {
        mAdapter = adapter
        configureLayout(list)
        list.adapter = adapter
        list.cacheManager = adapter
        list.playerInitializer = Container.Initializer {
            PlaybackInfo(PlaybackInfo.INDEX_UNSET, PlaybackInfo.TIME_UNSET, VolumeInfo(true, 0f))
        }
    }

    protected fun bindPaging(adapter: PostRecyclerViewAdapter) {
        adapter.addLoadStateListener(loadListener)
        recycler?.adapter = adapter.withLoadStateFooter(
            Paging3LoadingStateAdapter(mActivity, mCustomThemeWrapper, R.string.load_more_posts_error) { adapter.retry() },
        )
    }

    protected open fun onRefreshState(state: LoadState) {}

    private fun onLoadState(states: CombinedLoadStates) {
        val adapter = mAdapter ?: return
        val state = states.refresh
        swipeRefresh?.isRefreshing = state is LoadState.Loading
        onRefreshState(state)
        when (state) {
            is LoadState.Loading -> return
            is LoadState.Error -> {
                info?.setOnClickListener { refresh() }
                showLoadError(state.error)
            }
            is LoadState.NotLoading -> {
                hasPost = adapter.itemCount > 0
                info?.visibility = View.GONE
            }
        }
        if (adapter.itemCount == 0 && (state.endOfPaginationReached || states.append.endOfPaginationReached)) {
            hasPost = false
            if (isInLazyMode) stopLazyMode()
            info?.setOnClickListener(null)
            showErrorView(emptyMessage())
        }
    }

    protected open fun emptyMessage() = R.string.no_posts

    protected open fun showLoadError(error: Throwable) {
        when {
            error !is PostPagingSource.PostPagingSourceError -> showErrorView(R.string.load_posts_error)
            error.code == 403 && mActivity.accountName == Account.ANONYMOUS_ACCOUNT ->
                showErrorView(R.string.load_posts_error_anonymous_403)
            error.message != null -> showErrorView(getString(R.string.load_posts_error_with_reason, error.message))
            else -> showErrorView(R.string.load_posts_error)
        }
    }

    protected open fun showErrorView(message: Int) {
        if (isAdded) showErrorView(getString(message))
    }

    protected fun showErrorView(message: String, showImage: Boolean = true) {
        if (!isAdded) return
        swipeRefresh?.isRefreshing = false
        info?.visibility = View.VISIBLE
        infoText?.text = message
        if (showImage) infoImage?.let { Glide.with(this).load(R.drawable.error_image).into(it) }
    }

    override fun applyTheme() {
        val swipe = swipeRefresh ?: return
        swipe.setProgressBackgroundColorSchemeColor(mCustomThemeWrapper.circularProgressBarBackground)
        swipe.setColorSchemeColors(mCustomThemeWrapper.colorAccent)
        infoText?.setTextColor(mCustomThemeWrapper.secondaryTextColor)
        mActivity.typeface?.let { infoText?.typeface = it }
    }

    private fun observePreferences() = with(mSharedPreferences) {
        val owner = viewLifecycleOwner
        stringLiveData(Prefs.LONG_PRESS_POST_NON_MEDIA_AREA, Prefs.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)
            .observe(owner) { mAdapter?.setLongPressPostNonMediaAreaAction(it) }
        stringLiveData(Prefs.LONG_PRESS_POST_MEDIA, Prefs.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)
            .observe(owner) { mAdapter?.setLongPressPostMediaAction(it) }
        stringLiveData(Prefs.REDDIT_VIDEO_DEFAULT_RESOLUTION, "360")
            .observe(owner) { mAdapter?.setDataSavingModeDefaultResolution(it.toIntOrNull() ?: 360) }
        stringLiveData(Prefs.REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING, "0")
            .observe(owner) { mAdapter?.setNonDataSavingModeDefaultResolution(it.toIntOrNull() ?: 0) }
        booleanLiveData(Prefs.MEDIA_ONLY_POSTS_IN_GALLERY_LAYOUT, true).observe(owner) { applyMediaOnlyPosts() }
        stringLiveData(Prefs.SIMULTANEOUS_AUTOPLAY_LIMIT, "1")
            .observe(owner) { mAdapter?.setSimultaneousAutoplayLimit(it.toIntOrNull() ?: 1) }
        stringLiveData(Prefs.POST_COMPACT_THUMBNAIL_SIZE, Prefs.POST_COMPACT_THUMBNAIL_SIZE_DEFAULT_VALUE)
            .observe(owner) { size ->
                if (mAdapter?.setCompactThumbnailSizeDp(size.toIntOrNull() ?: return@observe) == true) refreshAdapter()
            }
        booleanLiveData(Prefs.POST_TYPE_TRIANGLE_INDICATOR, false).observe(owner) {
            if (mAdapter?.setPostTypeTriangleIndicator(it) == true) refreshAdapter()
        }
        booleanLiveData(Prefs.HIDE_POST_TYPE_INDICATOR, false).observe(owner) {
            if (mAdapter?.setHidePostTypeIndicator(it) == true) refreshAdapter()
        }
        booleanLiveData(Prefs.HIDE_IMAGE_COUNT_IN_GALLERY, false).observe(owner) {
            if (mAdapter?.setHideImageCountInGallery(it) == true) refreshAdapter()
        }
        booleanLiveData(Prefs.DISABLE_PROFILE_AVATAR_ANIMATION, false).observe(owner) {
            if (mAdapter?.setDisableProfileAvatarAnimation(it) == true) refreshAdapter()
        }
        stringLiveData(Prefs.POST_FEED_TOP_BUFFER, "0").observe(owner) {
            val list = recycler ?: return@observe
            if (list.layoutManager is LinearLayoutManager && topBufferPxFor(it.toIntOrNull() ?: 0) != postFeedTopBufferPx) {
                applyPostFeedTopBuffer(list)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        EventBus.getDefault().register(this)
        ViewCompat.requestApplyInsets(view)
        mRedditDataRoomDatabase.subscribedUserDao().getSubscribedUsersLiveData(mActivity.accountName)
            .observe(viewLifecycleOwner) { mAdapter?.setUserMarks(UserMarks.from(it)) }
    }

    override fun onResume() {
        super.onResume()
        scrollToPostSwipedToInPostDetail()
        mAdapter?.setCanStartActivity(true)
        if (isInLazyMode) resumeLazyMode(false)
        recycler?.onWindowVisibilityChanged(View.VISIBLE)
    }

    override fun onPause() {
        if (isInLazyMode) pauseLazyMode(false)
        recycler?.onWindowVisibilityChanged(View.GONE)
        super.onPause()
    }

    override fun onDestroyView() {
        EventBus.getDefault().unregister(this)
        cancelAnchorRestore()
        if (isInLazyMode && !lazyModePaused) pauseLazyMode(false)
        mainHandler.removeCallbacksAndMessages(null)
        touchHelper?.attachToRecyclerView(null, 1f)
        touchHelper = null
        painter = null
        swipeRefresh?.setOnRefreshListener(null)
        view?.let { ViewCompat.setOnApplyWindowInsetsListener(it, null) }
        recycler?.run {
            removeCallbacks(updateWidth)
            removeOnLayoutChangeListener(layoutListener)
            addOnWindowFocusChangedListener(null)
            setOnTouchListener(null)
            clearOnScrollListeners()
            cacheManager = null
            adapter = null
            layoutManager = null
        }
        compactThumbnailPreloader?.release()
        compactThumbnailPreloader = null
        mAdapter?.removeLoadStateListener(loadListener)
        mAdapter = null
        lazyModeItem = null
        hasPost = false
        recyclerViewWidth = 0
        super.onDestroyView()
    }

    fun handleKeyDown(keyCode: Int): Boolean {
        val manager = recycler?.layoutManager as? LinearLayoutManager ?: return false
        if (!mSharedPreferences.getBoolean(Prefs.VOLUME_KEYS_NAVIGATE_POSTS, false)) return false
        val count = when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> -1
            KeyEvent.KEYCODE_VOLUME_DOWN -> 1
            else -> return false
        }
        manager.scrollToPositionWithOffset(manager.findFirstVisibleItemPosition() + count, 0)
        return true
    }

    protected fun updateLazyModeTitle() {
        val item = lazyModeItem ?: return
        val title = if (isInLazyMode) R.string.action_stop_lazy_mode else R.string.action_start_lazy_mode
        Utils.setTitleWithCustomFontToMenuItem(mActivity.typeface, item, getString(title))
    }

    fun startLazyMode(): Boolean {
        val host = activity ?: return false
        if (!hasPost || recycler == null) {
            Toast.makeText(host, R.string.no_posts_no_lazy_mode, Toast.LENGTH_SHORT).show()
            return false
        }
        isInLazyMode = true
        updateLazyModeTitle()
        lazyInterval = Prefs.getFloat(mSharedPreferences, Prefs.LAZY_MODE_INTERVAL_KEY, "2.5")
        resumeLazyMode(false)
        Toast.makeText(host, getString(R.string.lazy_mode_start, lazyInterval), Toast.LENGTH_SHORT).show()
        return true
    }

    fun stopLazyMode() {
        pauseLazyMode(false)
        isInLazyMode = false
        lazyModePaused = false
        val host = activity ?: return
        updateLazyModeTitle()
        if (mAdapter != null && shouldAutoplay(mSharedPreferences.getString(Prefs.VIDEO_AUTOPLAY, null))) {
            mAdapter?.setAutoplay(true)
            refreshAdapter()
        }
        Toast.makeText(host, R.string.lazy_mode_stop, Toast.LENGTH_SHORT).show()
    }

    fun resumeLazyMode(resumeNow: Boolean) {
        if (!isInLazyMode || recycler == null) return
        if (mAdapter?.isAutoplay() == true) {
            mAdapter?.setAutoplay(false)
            refreshAdapter()
        }
        mainHandler.removeCallbacks(resumeTimer)
        mainHandler.removeCallbacks(lazyStep)
        lazyModePaused = false
        lazyPosition = RecyclerView.NO_POSITION
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        mainHandler.postDelayed(lazyStep, if (resumeNow) 0L else lazyDelay)
    }

    fun pauseLazyMode(startTimer: Boolean) {
        if (!isInLazyMode) return
        mainHandler.removeCallbacks(resumeTimer)
        mainHandler.removeCallbacks(lazyStep)
        lazyModePaused = true
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (startTimer) mainHandler.postDelayed(resumeTimer, lazyDelay)
    }

    protected fun firstPosition(): Int = when (val manager = recycler?.layoutManager) {
        is LinearLayoutManager -> manager.findFirstVisibleItemPosition()
        is StaggeredGridLayoutManager -> manager.findFirstVisibleItemPositions(null)[0]
        else -> RecyclerView.NO_POSITION
    }

    fun goBackToTop() {
        recycler?.let { ScrollAnchor.scrollTo(it, 0, 0) }
        lazyPosition = RecyclerView.NO_POSITION
    }

    protected fun refreshAdapter() {
        val list = recycler ?: return
        val current = list.adapter ?: return
        val manager = list.layoutManager ?: return
        val position = firstPosition()
        list.adapter = null
        list.layoutManager = null
        // Keep the load-state footer attached when settings force a full rebind.
        list.adapter = current
        list.layoutManager = manager
        compactThumbnailPreloader?.reset()
        if (position > 0) list.scrollToPosition(position)
    }

    private fun provideItemWidth(adapter: PostRecyclerViewAdapter) {
        if (recyclerViewWidth <= 0) return
        val columns = (recycler?.layoutManager as? StaggeredGridLayoutManager)?.spanCount ?: 1
        val width = recyclerViewWidth / columns
        val inset = if (columns > 1) StaggeredGridLayoutManagerItemOffsetDecoration.totalHorizontalOffset(
            resources.getDimensionPixelSize(R.dimen.staggeredLayoutManagerItemOffset), columns,
        ) else 0
        adapter.provideItemWidth(Utils.convertPxToDp(width, mActivity), width - inset, columns > 1)
    }

    protected fun usesUnfoldedPostLayout() = resources.getBoolean(R.bool.isTablet) &&
        mSharedPreferences.getBoolean(Prefs.ENABLE_FOLD_SUPPORT, false)

    protected fun defaultPostLayout(): Int {
        val key = if (usesUnfoldedPostLayout()) Prefs.DEFAULT_POST_LAYOUT_UNFOLDED_KEY else Prefs.DEFAULT_POST_LAYOUT_KEY
        return Prefs.getInt(mSharedPreferences, key, "0")
    }

    protected fun getNColumns(resources: Resources): Int {
        val portrait = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val key = if (portrait) {
            when (postLayout) {
                Prefs.POST_LAYOUT_CARD_2 -> Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_CARD_LAYOUT_2
                Prefs.POST_LAYOUT_COMPACT -> Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_COMPACT_LAYOUT
                Prefs.POST_LAYOUT_GALLERY -> Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_GALLERY_LAYOUT
                else -> if (usesUnfoldedPostLayout()) Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_UNFOLDED
                        else Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT
            }
        } else {
            when (postLayout) {
                Prefs.POST_LAYOUT_CARD_2 -> Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_CARD_LAYOUT_2
                Prefs.POST_LAYOUT_COMPACT -> Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_COMPACT_LAYOUT
                Prefs.POST_LAYOUT_GALLERY -> Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_GALLERY_LAYOUT
                else -> if (usesUnfoldedPostLayout()) Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_UNFOLDED
                        else Prefs.NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE
            }
        }
        val single = portrait && when (postLayout) {
            Prefs.POST_LAYOUT_CARD_2, Prefs.POST_LAYOUT_COMPACT -> true
            Prefs.POST_LAYOUT_GALLERY -> false
            else -> !resources.getBoolean(R.bool.isTablet)
        }
        return Prefs.getInt(mSharedPreferences, key, if (single) "1" else "2").coerceAtLeast(1)
    }

    protected abstract fun layoutPreferenceKey(): String?

    @JvmOverloads
    fun changePostLayout(postLayout: Int, temporary: Boolean = false) {
        this.postLayout = postLayout
        val list = recycler ?: return
        if (!temporary) layoutPreferenceKey()?.let { mPostLayoutSharedPreferences.edit().putInt(it, postLayout).apply() }
        val previous = firstPosition()
        configureLayout(list)
        mAdapter?.let {
            it.setPostLayout(postLayout)
            provideItemWidth(it)
            refreshAdapter()
        }
        if (previous > 0) list.scrollToPosition(previous)
        applyMediaOnlyPosts()
    }

    private fun configureLayout(list: CustomToroContainer) {
        val columns = getNColumns(resources)
        touchHelper?.attachToRecyclerView(null, 1f)
        for (i in list.itemDecorationCount - 1 downTo 0) {
            when (list.getItemDecorationAt(i)) {
                is TopBufferItemDecoration, is StaggeredGridLayoutManagerItemOffsetDecoration ->
                    list.removeItemDecorationAt(i)
            }
        }
        if (columns == 1) {
            list.layoutManager = LinearLayoutManagerBugFixed(mActivity)
            applyPostFeedTopBuffer(list)
        } else {
            list.layoutManager = StaggeredGridLayoutManager(columns, StaggeredGridLayoutManager.VERTICAL)
            list.addItemDecoration(StaggeredGridLayoutManagerItemOffsetDecoration(
                resources.getDimensionPixelSize(R.dimen.staggeredLayoutManagerItemOffset), columns,
            ))
        }
        swipeActionEnabled = columns == 1 && mSharedPreferences.getBoolean(Prefs.ENABLE_SWIPE_ACTION, false)
        if (swipeActionEnabled) touchHelper?.attachToRecyclerView(list, 1f)
    }

    protected fun shouldShowMediaOnlyPosts() = postLayout == Prefs.POST_LAYOUT_GALLERY &&
        mSharedPreferences.getBoolean(Prefs.MEDIA_ONLY_POSTS_IN_GALLERY_LAYOUT, true)

    protected abstract fun applyMediaOnlyPosts()

    fun getMasterMutingOption(): Boolean? = mVideoMuteManager.getMasterMutingOption()

    fun videoAutoplayChangeMutingOption(isMute: Boolean) {
        if (mVideoMuteManager.rememberMuteOption) mVideoMuteManager.isMuted = isMute
    }

    open fun getIsNsfwSubreddit() = false

    fun isRecyclerViewItemSwipeable(viewHolder: RecyclerView.ViewHolder) = swipeActionEnabled &&
        (viewHolder !is PostRecyclerViewAdapter.PostBaseGalleryTypeViewHolder || !viewHolder.isSwipeLocked())

    fun loadIcon(
        subredditOrUserName: String, isSubreddit: Boolean, loadIconListener: UserProfileImagesBatchLoader.LoadIconListener,
    ) {
        if (icons.containsKey(subredditOrUserName)) {
            loadIconListener.loadIconSuccess(subredditOrUserName, icons[subredditOrUserName])
            return
        }
        val host = activity as? BaseActivity ?: return
        viewLifecycleOwnerLiveData.value?.lifecycleScope?.launch {
            val icon = try {
                if (isSubreddit) {
                    LoadSubredditIcon.loadSubredditIcon(
                        mRedditDataRoomDatabase, subredditOrUserName, host.accessToken, host.accountName,
                        mOauthRetrofit, mRetrofit,
                    )
                } else {
                    LoadUserData.loadUserData(
                        mRedditDataRoomDatabase, host.accessToken, subredditOrUserName, mOauthRetrofit, mRetrofit,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // A transient database failure must not poison the icon cache.
                Log.w("PostFragmentBase", "Could not load feed icon", failure)
                loadIconListener.loadIconSuccess(subredditOrUserName, null)
                return@launch
            }
            icons[subredditOrUserName] = icon
            loadIconListener.loadIconSuccess(subredditOrUserName, icon)
        }
    }

    abstract fun loadUserIcon(posts: List<Post>, loadIconListener: UserProfileImagesBatchLoader.LoadIconListener)

    private fun applyPostFeedTopBuffer(list: RecyclerView) {
        for (i in list.itemDecorationCount - 1 downTo 0) {
            if (list.getItemDecorationAt(i) is TopBufferItemDecoration) list.removeItemDecorationAt(i)
        }
        postFeedTopBufferPx = topBufferPxFor(Prefs.getInt(mSharedPreferences, Prefs.POST_FEED_TOP_BUFFER, "0"))
        if (postFeedTopBufferPx > 0) list.addItemDecoration(TopBufferItemDecoration(postFeedTopBufferPx))
    }

    private fun topBufferPxFor(dp: Int) = if (dp > 0) Utils.convertDpToPixel(dp.toFloat(), mActivity).toInt() else 0

    private fun configureSwipeActionLevels(threshold: Float = SwipeActionPreferences.threshold(mSharedPreferences)) {
        painter?.levels?.configure(
            SwipeActionPreferences.postLeftLevels(mSharedPreferences),
            SwipeActionPreferences.postRightLevels(mSharedPreferences),
            threshold,
        )
    }

    protected fun captureAnchorInto(out: Bundle, feedKey: String?): Boolean {
        val adapter = mAdapter ?: return false
        val list = recycler ?: return false
        if (feedKey == null || view == null) return false
        val anchor = ScrollAnchor.captureTopmost(list)
        if (!anchor.isValid) return false
        // Inspect a single snapshot without hinting Paging to load more rows on backgrounding.
        val snapshot = adapter.snapshot()
        val pages = ArrayList<String>()
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i) ?: continue
            val visible = snapshot.getOrNull(list.getChildAdapterPosition(child)) ?: continue
            if (visible.galleryPageIndex > 0 && visible.fullName.isNotEmpty()) {
                pages.add(FeedResumeState.encodePage(visible.fullName, visible.galleryPageIndex))
            }
        }
        return FeedResumeState.capture(out, feedKey, anchor, snapshot.getOrNull(anchor.position)?.fullName, snapshot.size, pages)
    }

    protected fun restoreAnchorWhenLoaded(
        anchorFullName: String?, fallbackPosition: Int, offset: Int, revealTimeoutMs: Long,
        galleryPages: ArrayList<String>? = null,
    ) {
        val adapter = mAdapter ?: return
        val list = recycler ?: return
        ScrollAnchor.hideUntilRestored(list, revealTimeoutMs)
        compactThumbnailPreloader?.setAnchorHint(anchorFullName, fallbackPosition)
        val listener = object : (CombinedLoadStates) -> Unit {
            override fun invoke(states: CombinedLoadStates) {
                if (states.refresh !is LoadState.NotLoading || adapter.itemCount == 0) return
                adapter.removeLoadStateListener(this)
                pendingAnchorRestore = null
                compactThumbnailPreloader?.clearAnchorHint()
                val named = positionOfFullName(anchorFullName)
                val target = if (named != RecyclerView.NO_POSITION) named else fallbackPosition
                // The fallback row can be a different post. Restore pages by identity only.
                if (!galleryPages.isNullOrEmpty()) {
                    val wanted = galleryPages.mapNotNull(FeedResumeState::decodePage).toMap(HashMap())
                    for (post in adapter.snapshot().items) {
                        if (wanted.isEmpty()) break
                        val page = wanted.remove(post.fullName) ?: continue
                        if (post.gallery.isNotEmpty()) post.galleryPageIndex = minOf(page, post.gallery.lastIndex)
                    }
                }
                ScrollAnchor.applyHidden(list, if (target in 0 until adapter.itemCount) target else RecyclerView.NO_POSITION, offset)
            }
        }
        pendingAnchorRestore = listener
        adapter.addLoadStateListener(listener)
    }

    protected fun cancelAnchorRestore() {
        pendingAnchorRestore?.let { mAdapter?.removeLoadStateListener(it) }
        pendingAnchorRestore = null
        compactThumbnailPreloader?.clearAnchorHint()
        recycler?.visibility = View.VISIBLE
    }

    protected fun currentAnchorFullName(): String? {
        val list = recycler ?: return null
        val anchor = ScrollAnchor.captureTopmost(list)
        return if (anchor.isValid) mAdapter?.snapshot()?.getOrNull(anchor.position)?.fullName else null
    }

    protected fun positionOfFullName(fullName: String?): Int {
        if (fullName.isNullOrEmpty()) return RecyclerView.NO_POSITION
        return mAdapter?.snapshot()?.indexOfFirst { it?.fullName == fullName } ?: RecyclerView.NO_POSITION
    }

    @Subscribe
    fun onPostPositionUpdateEvent(event: PostPositionUpdateEventToPostList) {
        if (event.postFragmentId != postFragmentId) return
        pendingScrollToPostEvent = event
        if (isResumed) scrollToPostSwipedToInPostDetail()
    }

    private fun scrollToPostSwipedToInPostDetail() {
        val bus = EventBus.getDefault()
        val event = pendingScrollToPostEvent ?: bus.getStickyEvent(PostPositionUpdateEventToPostList::class.java) ?: return
        if (event.postFragmentId != postFragmentId) return
        val posts = mAdapter?.snapshot()
        if (posts.isNullOrEmpty()) {
            pendingScrollToPostEvent = event
            return
        }
        pendingScrollToPostEvent = null
        bus.removeStickyEvent(event)
        val position = event.positionInList
        val target = if (posts.getOrNull(position)?.fullName == event.postFullName) position
            else posts.indexOfFirst { it?.fullName == event.postFullName }
        if (target >= 0) {
            recycler?.let { ScrollAnchor.scrollTo(it, target, 0) }
            lazyPosition = RecyclerView.NO_POSITION
        }
    }

    @Subscribe
    fun onPostUpdateEvent(event: PostUpdateEventToPostList) {
        val adapter = mAdapter ?: return
        val post = adapter.snapshot().getOrNull(event.positionInList) ?: return
        val update = event.post
        if (post.fullName != update.fullName) return
        with(post) {
            title = update.title
            selfText = update.selfText
            selfTextPlain = update.selfTextPlain
            selfTextPlainTrimmed = update.selfTextPlainTrimmed
            selfTextPlainTrimmedBeforeInlineImage = update.selfTextPlainTrimmedBeforeInlineImage
            selfTextPlainTrimmedAfterInlineImage = update.selfTextPlainTrimmedAfterInlineImage
            url = update.url
            postType = update.postType
            // A vote or save may carry no media. Keep the row's preview in that case.
            if (update.previews.isNotEmpty()) {
                previews = update.previews
                isInlineBodyImagePreview = update.isInlineBodyImagePreview
            }
            update.thumbnailUrl?.let { thumbnailUrl = it }
            if (update.videoUrl != null) {
                videoUrl = update.videoUrl
                videoDownloadUrl = update.videoDownloadUrl
            }
            if (update.isRedgifs) {
                setIsRedgifs(true)
                redgifsId = update.redgifsId
            }
            mediaMetadataMap = update.mediaMetadataMap
            voteType = update.voteType
            score = update.score
            nComments = update.nComments
            isNSFW = update.isNSFW
            isHidden = update.isHidden
            isSpoiler = update.isSpoiler
            flair = update.flair
            author = update.author
            authorFlair = update.authorFlair
            authorFlairHTML = update.authorFlairHTML
            isSaved = update.isSaved
            setIsStickied(update.isStickied)
            isApproved = update.isApproved
            approvedAtUTC = update.approvedAtUTC
            approvedBy = update.approvedBy
            setIsLocked(update.isLocked)
            setRemoved(update.isRemoved, update.isSpam)
            setIsModerator(update.isModerator)
            if (update.isRead) markAsRead()
        }
        adapter.notifyItemChanged(event.positionInList)
    }

    private fun shouldAutoplay(setting: String?) = setting == Prefs.VIDEO_AUTOPLAY_VALUE_ALWAYS_ON ||
        (setting == Prefs.VIDEO_AUTOPLAY_VALUE_ON_WIFI && Utils.isConnectedToWifi(mActivity))

    private inline fun updateAdapter(update: PostRecyclerViewAdapter.() -> Unit) {
        val adapter = mAdapter ?: return
        adapter.update()
        refreshAdapter()
    }

    @Subscribe
    fun onChangeShowElapsedTimeEvent(event: ChangeShowElapsedTimeEvent) {
        updateAdapter { setShowElapsedTime(event.showElapsedTime) }
    }

    @Subscribe
    fun onChangeTimeFormatEvent(event: ChangeTimeFormatEvent) {
        updateAdapter { setTimeFormat(event.timeFormat) }
    }

    @Subscribe
    fun onChangeVoteButtonsPositionEvent(event: ChangeVoteButtonsPositionEvent) {
        updateAdapter { setVoteButtonsPosition(event.voteButtonsOnTheRight) }
    }

    @Subscribe
    fun onChangeNSFWBlurEvent(event: ChangeNSFWBlurEvent) {
        updateAdapter { setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(event.needBlurNSFW, event.doNotBlurNsfwInNsfwSubreddits) }
    }

    @Subscribe
    fun onChangeSpoilerBlurEvent(event: ChangeSpoilerBlurEvent) {
        updateAdapter { setBlurSpoiler(event.needBlurSpoiler) }
    }

    @Subscribe
    fun onChangePostLayoutEvent(event: ChangePostLayoutEvent) {
        changePostLayout(event.postLayout)
    }

    @Subscribe
    fun onShowDividerInCompactLayoutPreferenceEvent(event: ShowDividerInCompactLayoutPreferenceEvent) {
        updateAdapter { setShowDividerInCompactLayout(event.showDividerInCompactLayout) }
    }

    @Subscribe
    fun onChangeDefaultLinkPostLayoutEvent(event: ChangeDefaultLinkPostLayoutEvent) {
        updateAdapter { setDefaultLinkPostLayout(event.defaultLinkPostLayout) }
    }

    @Subscribe
    fun onChangeShowAbsoluteNumberOfVotesEvent(event: ChangeShowAbsoluteNumberOfVotesEvent) {
        updateAdapter { setShowAbsoluteNumberOfVotes(event.showAbsoluteNumberOfVotes) }
    }

    @Subscribe
    fun onChangeVideoAutoplayEvent(event: ChangeVideoAutoplayEvent) {
        updateAdapter { setAutoplay(shouldAutoplay(event.autoplay)) }
    }

    @Subscribe
    fun onChangeAutoplayNsfwVideosEvent(event: ChangeAutoplayNsfwVideosEvent) {
        updateAdapter { setAutoplayNsfwVideos(event.autoplayNsfwVideos) }
    }

    @Subscribe
    fun onChangeMuteAutoplayingVideosEvent(event: ChangeMuteAutoplayingVideosEvent) {
        mVideoMuteManager.isMuted = event.muteAutoplayingVideos
        updateAdapter { setMuteAutoplayingVideos(event.muteAutoplayingVideos) }
    }

    @Subscribe
    fun onChangeRememberMutingOptionInPostFeedEvent(event: ChangeRememberMutingOptionInPostFeedEvent) {
        mVideoMuteManager.rememberMuteOption = event.rememberMutingOptionInPostFeedEvent
    }

    @Subscribe
    fun onChangeSwipeActionLevelsEvent(event: ChangeSwipeActionLevelsEvent) {
        configureSwipeActionLevels()
    }

    @Subscribe
    fun onChangeSwipeActionThresholdEvent(event: ChangeSwipeActionThresholdEvent) {
        configureSwipeActionLevels(event.swipeActionThreshold)
    }

    @Subscribe
    fun onChangeVibrateWhenActionTriggeredEvent(event: ChangeVibrateWhenActionTriggeredEvent) {
        painter?.vibrateWhenActionTriggered = event.vibrateWhenActionTriggered
    }

    @Subscribe
    fun onChangeNetworkStatusEvent(event: ChangeNetworkStatusEvent) {
        val adapter = mAdapter ?: return
        val wifi = mSharedPreferences.getString(Prefs.VIDEO_AUTOPLAY, null) == Prefs.VIDEO_AUTOPLAY_VALUE_ON_WIFI
        val cellular = mSharedPreferences.getString(Prefs.DATA_SAVING_MODE, null) == Prefs.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA
        val autoplayChanged = wifi && adapter.setAutoplay(event.connectedNetwork == Utils.NETWORK_TYPE_WIFI)
        val savingChanged = cellular && adapter.setDataSavingMode(event.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR)
        if (autoplayChanged || savingChanged) refreshAdapter()
    }

    @Subscribe
    fun onShowThumbnailOnTheLeftInCompactLayoutEvent(event: ShowThumbnailOnTheLeftInCompactLayoutEvent) {
        updateAdapter { setShowThumbnailOnTheLeftInCompactLayout(event.showThumbnailOnTheLeftInCompactLayout) }
    }

    @Subscribe
    fun onChangeStartAutoplayVisibleAreaOffsetEvent(event: ChangeStartAutoplayVisibleAreaOffsetEvent) {
        updateAdapter { setStartAutoplayVisibleAreaOffset(event.startAutoplayVisibleAreaOffset) }
    }

    @Subscribe
    fun onChangeMuteNSFWVideoEvent(event: ChangeMuteNSFWVideoEvent) {
        updateAdapter { setMuteNSFWVideo(event.muteNSFWVideo) }
    }

    @Subscribe
    fun onChangeEnableSwipeActionSwitchEvent(event: ChangeEnableSwipeActionSwitchEvent) {
        if (recycler?.layoutManager !is LinearLayoutManager) return
        swipeActionEnabled = event.enableSwipeAction
        touchHelper?.attachToRecyclerView(if (swipeActionEnabled) recycler else null, 1f)
    }

    @Subscribe
    fun onChangePullToRefreshEvent(event: ChangePullToRefreshEvent) {
        swipeRefresh?.isEnabled = event.pullToRefresh
    }

    @Subscribe
    fun onChangeLongPressToHideToolbarInCompactLayoutEvent(event: ChangeLongPressToHideToolbarInCompactLayoutEvent) {
        updateAdapter { setLongPressToHideToolbarInCompactLayout(event.longPressToHideToolbarInCompactLayout) }
    }

    @Subscribe
    fun onChangeCompactLayoutToolbarHiddenByDefaultEvent(event: ChangeCompactLayoutToolbarHiddenByDefaultEvent) {
        updateAdapter { setCompactLayoutToolbarHiddenByDefault(event.compactLayoutToolbarHiddenByDefault) }
    }

    @Subscribe
    fun onChangeDataSavingModeEvent(event: ChangeDataSavingModeEvent) {
        val enabled = when (event.dataSavingMode) {
            Prefs.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA -> Utils.isConnectedToCellularData(mActivity)
            Prefs.DATA_SAVING_MODE_ALWAYS -> true
            else -> false
        }
        updateAdapter { setDataSavingMode(enabled) }
    }

    @Subscribe
    fun onChangeDisableImagePreviewEvent(event: ChangeDisableImagePreviewEvent) {
        updateAdapter { setDisableImagePreview(event.disableImagePreview) }
    }

    @Subscribe
    fun onChangeOnlyDisablePreviewInVideoAndGifPostsEvent(event: ChangeOnlyDisablePreviewInVideoAndGifPostsEvent) {
        updateAdapter { setOnlyDisablePreviewInVideoPosts(event.onlyDisablePreviewInVideoAndGifPosts) }
    }

    @Subscribe
    fun onChangeHidePostTypeEvent(event: ChangeHidePostTypeEvent) {
        updateAdapter { setHidePostType(event.hidePostType) }
    }

    @Subscribe
    fun onChangeHidePostFlairEvent(event: ChangeHidePostFlairEvent) {
        updateAdapter { setHidePostFlair(event.hidePostFlair) }
    }

    @Subscribe
    fun onChangeHideSubredditAndUserEvent(event: ChangeHideSubredditAndUserPrefixEvent) {
        updateAdapter { setHideSubredditAndUserPrefix(event.hideSubredditAndUserPrefix) }
    }

    @Subscribe
    fun onUserTagChangedEvent(event: UserTagChangedEvent) {
        mAdapter?.notifyUserTagChanged(event.username)
    }

    @Subscribe
    fun onChangeHideTheNumberOfVotesEvent(event: ChangeHideTheNumberOfVotesEvent) {
        updateAdapter { setHideTheNumberOfVotes(event.hideTheNumberOfVotes) }
    }

    @Subscribe
    fun onChangeHideTheNumberOfCommentsEvent(event: ChangeHideTheNumberOfCommentsEvent) {
        updateAdapter { setHideTheNumberOfComments(event.hideTheNumberOfComments) }
    }

    @Subscribe
    fun onChangeFixedHeightPreviewCardEvent(event: ChangeFixedHeightPreviewInCardEvent) {
        updateAdapter { setFixedHeightPreviewInCard(event.fixedHeightPreviewInCard) }
    }

    @Subscribe
    fun onChangeHideTextPostContentEvent(event: ChangeHideTextPostContent) {
        updateAdapter { setHideTextPostContent(event.hideTextPostContent) }
    }

    @Subscribe
    fun onChangePostFeedMaxResolutionEvent(event: ChangePostFeedMaxResolutionEvent) {
        updateAdapter { setPostFeedMaxResolution(event.postFeedMaxResolution) }
    }

    @Subscribe
    fun onChangeEasierToWatchInFullScreenEvent(event: ChangeEasierToWatchInFullScreenEvent) {
        mAdapter?.setEasierToWatchInFullScreen(event.easierToWatchInFullScreen)
    }

    protected class StaggeredGridLayoutManagerItemOffsetDecoration(
        private val itemOffset: Int, columns: Int,
    ) : RecyclerView.ItemDecoration() {
        private val count = columns.coerceAtLeast(1)
        private val total = totalHorizontalOffset(itemOffset, count)

        companion object {
            @JvmStatic
            fun totalHorizontalOffset(itemOffset: Int, nColumns: Int): Int {
                val count = nColumns.coerceAtLeast(1)
                return itemOffset / 2 * (count + 1) / count
            }
        }

        @androidx.annotation.OptIn(UnstableApi::class)
        override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            val params = view.layoutParams as? StaggeredGridLayoutManager.LayoutParams ?: return
            // All spans must lose exactly the same width, including rounding.
            val right = itemOffset / 2 * (params.spanIndex + 1) / count
            val left = total - right
            when (if (parent.adapter != null) parent.getChildViewHolder(view) else null) {
                is PostRecyclerViewAdapter.PostMaterial3CardVideoAutoplayViewHolder,
                is PostRecyclerViewAdapter.PostMaterial3CardVideoAutoplayLegacyControllerViewHolder,
                is PostRecyclerViewAdapter.PostMaterial3CardWithPreviewViewHolder,
                is PostRecyclerViewAdapter.PostMaterial3CardGalleryTypeViewHolder,
                is PostRecyclerViewAdapter.PostMaterial3CardTextTypeViewHolder -> {
                    // Card 3 already carries its own horizontal margins.
                    outRect.set(left - itemOffset, -itemOffset / 4, right - itemOffset, -itemOffset / 4)
                }
                else -> outRect.set(left, 0, right, 0)
            }
        }
    }
}
