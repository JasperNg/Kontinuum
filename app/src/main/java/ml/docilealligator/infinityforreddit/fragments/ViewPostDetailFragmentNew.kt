package ml.docilealligator.infinityforreddit.fragments

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.os.Bundle
import android.os.Parcel
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.core.view.MenuItemCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Provider
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.CommentActivity
import ml.docilealligator.infinityforreddit.activities.EditPostActivity
import ml.docilealligator.infinityforreddit.activities.PostFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.activities.ReportActivity
import ml.docilealligator.infinityforreddit.activities.SubmitCrosspostActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.adapters.CommentsFooterRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.adapters.CommentsRecyclerViewAdapterNew
import ml.docilealligator.infinityforreddit.adapters.CommentsStatusRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.adapters.PostDetailRecyclerViewAdapterNew
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostCommentSortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.comment.FetchRemovedComment
import ml.docilealligator.infinityforreddit.comment.PostDetailCommentsCache
import ml.docilealligator.infinityforreddit.comment.PostDetailCommentsCacheManager
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.AdjustableTouchSlopItemTouchHelper
import ml.docilealligator.infinityforreddit.customviews.CommentsItemAnimator
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator
import ml.docilealligator.infinityforreddit.customviews.SwipeActionPainter
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.FragmentViewPostDetailBinding
import ml.docilealligator.infinityforreddit.events.ChangeAutoplayCommentGifEvent
import ml.docilealligator.infinityforreddit.events.ChangeEnableCommentSwipeActionSwitchEvent
import ml.docilealligator.infinityforreddit.events.ChangeNSFWBlurEvent
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.ChangeSpoilerBlurEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionLevelsEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionThresholdEvent
import ml.docilealligator.infinityforreddit.events.ChangeVibrateWhenActionTriggeredEvent
import ml.docilealligator.infinityforreddit.events.FlairSelectedEvent
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostDetailFragment
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostList
import ml.docilealligator.infinityforreddit.events.UserTagChangedEvent
import ml.docilealligator.infinityforreddit.extensions.getAbsolutePosition
import ml.docilealligator.infinityforreddit.extensions.getLocalPosition
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.moderation.CommentModerationActionHandler
import ml.docilealligator.infinityforreddit.moderation.PostModerationActionHandler
import ml.docilealligator.infinityforreddit.moderation.PostModerationEvent
import ml.docilealligator.infinityforreddit.post.FetchRemovedPost
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.resume.PostDetailResumeAnchor
import ml.docilealligator.infinityforreddit.resume.ResumeGalleryPage
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.resume.ScrollAnchor
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.SwipeActionLevels
import ml.docilealligator.infinityforreddit.utils.SwipeActionPreferences
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoCreator
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container
import ml.docilealligator.infinityforreddit.viewmodels.ViewPostDetailActivityViewModel
import ml.docilealligator.infinityforreddit.viewmodels.ViewPostDetailFragmentViewModelNew
import okhttp3.OkHttpClient
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class ViewPostDetailFragmentNew : Fragment(), FragmentCommunicator, PostModerationActionHandler,
    CommentModerationActionHandler {
    companion object {
        const val EXTRA_POST_ID = "EPI"
        const val EXTRA_SINGLE_COMMENT_ID = "ESCI"
        const val EXTRA_CONTEXT_NUMBER = "ECN"
        const val EXTRA_MESSAGE_FULLNAME = "EMF"
        const val EXTRA_POST_LIST_POSITION = "EPLP"
        const val EXTRA_RESUME_COMMENT_FULLNAME = "ERCF"
        const val EXTRA_RESUME_COMMENT_POSITION = "ERCP"
        const val EXTRA_RESUME_COMMENT_OFFSET = "ERCO"
        const val EXTRA_RESUME_COLLAPSED = "ERCC"
        const val EXTRA_RESUME_GALLERY_PAGE = ResumeGalleryPage.KEY_POST_DETAIL
        const val EXTRA_RESUME_ABOVE_COMMENTS = "ERAC"
        private const val EDIT_POST_REQUEST_CODE = 2
        private const val SCROLL_POSITION_STATE = "SPS"
        private const val FRAGMENT_ID_STATE = "detail.id"
        private const val SORT_STATE = "detail.sort"
        private const val THREAD_STATE = "detail.thread"
        private const val COMMENTS_STATE = "comments"
        private const val CHILDREN_STATE = "children"
        private const val MAX_THREAD_BYTES = 32 * 1024
        private const val MAX_COMMENT_NODES = 48
        private const val MAX_CHILD_IDS = 256
        private const val MAX_RESUME_COLLAPSE_PASSES = 200
        private const val RESUME_COMMENT_REVEAL_TIMEOUT_MS = 1500L
        private const val RESUME_CAPTURE_THROTTLE_MS = 5000L
    }

    @field:Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @field:Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @field:Inject @field:Named("redgifs") lateinit var mRedgifsRetrofit: Retrofit
    @field:Inject @field:Named("arctic_shift") lateinit var mArcticShiftRetrofit: Retrofit
    @field:Inject lateinit var mStreamableApiProvider: Provider<StreamableAPI>
    @field:Inject @field:Named("short_clip") lateinit var mShortClipOkHttpClient: OkHttpClient
    @field:Inject @field:Named("image_host") lateinit var mImageHostOkHttpClient: OkHttpClient
    @field:Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @field:Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @field:Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @field:Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @field:Inject @field:Named("post_details") lateinit var mPostDetailsSharedPreferences: SharedPreferences
    @field:Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @field:Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var mExoCreator: ExoCreator
    @field:Inject lateinit var mExecutor: Executor
    @field:Inject lateinit var postDetailCommentsCacheManager: PostDetailCommentsCacheManager
    @field:Inject lateinit var mVideoMuteManager: VideoMuteManager

    @JvmField var comments: ArrayList<Comment>? = null
    @JvmField var children: ArrayList<String>? = null
    @JvmField var mMessageFullname: String? = null
    @JvmField var sortType: SortType.Type? = null
    @JvmField var viewPostDetailFragmentId = 0L

    lateinit var viewPostDetailFragmentViewModel: ViewPostDetailFragmentViewModelNew
    lateinit var viewPostDetailActivityViewModel: ViewPostDetailActivityViewModel
    private val vm get() = viewPostDetailFragmentViewModel
    private val host get() = activity as? ViewPostDetailActivity
    private var binding: FragmentViewPostDetailBinding? = null
    private var commentsPane: RecyclerView? = null
    private val commentsList: RecyclerView?
        get() = commentsPane ?: binding?.postDetailRecyclerViewViewPostDetailFragment
    private var mPostAdapter: PostDetailRecyclerViewAdapterNew? = null
    private var mCommentsAdapter: CommentsRecyclerViewAdapterNew? = null
    private var concat: ConcatAdapter? = null
    private var painter: SwipeActionPainter? = null
    private var touchHelper: AdjustableTouchSlopItemTouchHelper? = null
    private var shouldSwipeBack = false
    private var options: Menu? = null
    private var warning: AlertDialog? = null
    private var deleteDialog: AlertDialog? = null
    private var showToast = false
    private var awaitingRecovery = false
    private var postId: String? = null
    private var commentScrollPosition = -1
    var postListPosition = -1
        private set
    var post: Post? = null
        private set
    val commentSortType get() = sortType

    private var resumeCommentFullname: String? = null
    private var resumeCommentPosition = -1
    private var resumeCommentOffset = 0
    private var resumeAboveComments = false
    private var resumeGalleryPage = -1
    // Votes and refreshes can replace the entire Post with one whose page is zero.
    var currentGalleryPage = 0
        private set
    private var galleryPageAdopted = false
    private var resumeRevealed = false
    private var resumeCollapsed: Set<String>? = null
    private var resumeScrollPending = false
    private var resumeCollapsePasses = 0
    private var lastResumeCaptureAt = 0L
    private val resumeCaptureRunnable = Runnable { captureResumeSnapshot() }
    private var searchPosition = RecyclerView.NO_POSITION
    private var searchPan = 0
    private val location = IntArray(2)
    // IME pan can move the window without a layout or inset callback.
    private val searchPreDraw = ViewTreeObserver.OnPreDrawListener {
        if (searchPosition != RecyclerView.NO_POSITION && binding != null && windowPanMarker() != searchPan) {
            scrollToSearchResult()
        }
        true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val state = savedInstanceState ?: Bundle.EMPTY
        viewPostDetailFragmentId = state.getLong(FRAGMENT_ID_STATE, System.currentTimeMillis())
        // A saved null means the message was already marked read.
        mMessageFullname = if (state.containsKey(EXTRA_MESSAGE_FULLNAME)) {
            state.getString(EXTRA_MESSAGE_FULLNAME)
        } else arguments?.getString(EXTRA_MESSAGE_FULLNAME)
        val sort = state.getString(SORT_STATE)
        sortType = SortType.Type.entries.firstOrNull { it.name == sort }
        commentScrollPosition = state.getInt(SCROLL_POSITION_STATE, -1)
        restoreThread(state)
    }

    private fun restoreThread(state: Bundle) {
        try {
            val snapshot = BundleCompat.getParcelable(state, THREAD_STATE, Bundle::class.java) ?: return
            snapshot.classLoader = Comment::class.java.classLoader
            val rows = BundleCompat.getParcelableArrayList(snapshot, COMMENTS_STATE, Comment::class.java) ?: return
            val ids = snapshot.getStringArrayList(CHILDREN_STATE)
            // Pre-34 Bundle getters do not check individual list elements.
            if (rows.size !in 1..MAX_COMMENT_NODES || (rows as List<*>).any { it !is Comment }) return
            if (ids != null && (ids.size > MAX_CHILD_IDS || (ids as List<*>).any { it !is String })) return
            comments = rows
            children = ids
        } catch (_: RuntimeException) {
            // An unreadable snapshot is a cache miss. bindContent will request the thread.
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val activity = host ?: return null
        val args = arguments ?: Bundle.EMPTY
        val views = FragmentViewPostDetailBinding.inflate(inflater, container, false)
        binding = views
        (activity.application as Infinity).appComponent.inject(this)
        setHasOptionsMenu(true)
        applyTheme()
        configureLayout(activity, views)
        if (savedInstanceState == null) readResumeArguments(args)

        postListPosition = args.getInt(EXTRA_POST_LIST_POSITION, -1)
        postId = args.getString(EXTRA_POST_ID)
        val singleCommentId = args.getString(EXTRA_SINGLE_COMMENT_ID)
        viewPostDetailActivityViewModel = ViewModelProvider(activity)[ViewPostDetailActivityViewModel::class.java]
        if (post == null) {
            post = viewPostDetailActivityViewModel.getPost(postListPosition) ?: viewPostDetailActivityViewModel.post
        }
        val sortName = mSharedPreferences.getString(Prefs.COMMENT_DEFAULT_SORT_TYPE, null)
        val defaultSort = SortType.Type.entries.firstOrNull { it.name == sortName } ?: SortType.Type.CONFIDENCE
        val factory = ViewPostDetailFragmentViewModelNew.provideFactory(
            mRetrofit, mOauthRetrofit, mArcticShiftRetrofit, mRedditDataRoomDatabase, activity.accessToken,
            activity.accountName, post, postId, singleCommentId, comments, children, sortType,
            mSortTypeSharedPreferences, mPostHistorySharedPreferences,
            mSharedPreferences.getBoolean(Prefs.RESPECT_SUBREDDIT_RECOMMENDED_COMMENT_SORT_TYPE, false),
            mSharedPreferences.getBoolean(Prefs.SAVE_COMMENT_SORT, true), defaultSort,
            mPostHistorySharedPreferences.getBoolean(AccountScope.key(activity.accountName, Prefs.MARK_POSTS_AS_READ_BASE), false),
            !mSharedPreferences.getBoolean(Prefs.SHOW_TOP_LEVEL_COMMENTS_FIRST, false),
            args.getString(EXTRA_CONTEXT_NUMBER) ?: "8", APIUtils.useOldApiInfo()
        )
        viewPostDetailFragmentViewModel = ViewModelProvider(this, factory)[ViewPostDetailFragmentViewModelNew::class.java]
        // Retained data wins over the bounded process-death snapshot on rotation.
        vm.dataState.value?.let { retained ->
            post = retained.post ?: post
            comments = retained.comments
            children = retained.children
        }
        setupAdapters(activity, views, singleCommentId)
        val list = commentsPane ?: views.postDetailRecyclerViewViewPostDetailFragment
        setupScroll(activity, list)
        setupSwipe(activity, list)
        setupWidthListener(views, list)
        views.swipeRefreshLayoutViewPostDetailFragment.setOnRefreshListener { vm.refresh(true, true) }
        views.fetchPostInfoLinearLayoutViewPostDetailFragment.setOnClickListener { vm.fetchPostAndCommentsById(postId) }
        EventBus.getDefault().register(this)
        observeModeration(activity)
        bindContent(activity, savedInstanceState)
        return views.root
    }

    private fun configureLayout(activity: ViewPostDetailActivity, views: FragmentViewPostDetailBinding) {
        val list = views.postDetailRecyclerViewViewPostDetailFragment
        list.addOnWindowFocusChangedListener { mPostAdapter?.setCanPlayVideo(it) }
        val separate = when (resources.configuration.orientation) {
            Configuration.ORIENTATION_LANDSCAPE ->
                mPostDetailsSharedPreferences.getBoolean(Prefs.SEPARATE_POST_AND_COMMENTS_IN_LANDSCAPE_MODE, true)
            Configuration.ORIENTATION_PORTRAIT ->
                mPostDetailsSharedPreferences.getBoolean(Prefs.SEPARATE_POST_AND_COMMENTS_IN_PORTRAIT_MODE, false)
            else -> false
        }
        val pane = views.commentsRecyclerViewViewPostDetailFragment
        commentsPane = pane?.takeIf { separate }
        if (!separate) {
            pane?.visibility = View.GONE
        } else if (mPostDetailsSharedPreferences.getBoolean(Prefs.SWAP_POST_AND_COMMENTS_IN_SPLIT_MODE, false)) {
            (pane?.parent as? LinearLayout)?.let {
                it.removeView(list)
                it.addView(list)
            }
        }
        showToast = activity.isImmersiveInterfaceRespectForcedEdgeToEdge
        if (showToast) {
            ViewCompat.setOnApplyWindowInsetsListener(views.root) { _, insets ->
                val bottom = Utils.getInsets(insets, false, activity.isForcedImmersiveInterface).bottom
                val padding = Utils.convertDpToPixel(144f, activity).toInt() + bottom
                list.setPadding(0, 0, 0, padding)
                commentsPane?.setPadding(0, 0, 0, padding)
                WindowInsetsCompat.CONSUMED
            }
        }
    }

    private fun setupAdapters(activity: ViewPostDetailActivity, views: FragmentViewPostDetailBinding, singleId: String?) {
        val locale = resources.configuration.locale
        val glide = Glide.with(this)
        val header = PostDetailRecyclerViewAdapterNew(
            activity, this, mExecutor, mCustomThemeWrapper, mOauthRetrofit, mRetrofit,
            mRedgifsRetrofit, mStreamableApiProvider, mShortClipOkHttpClient, mImageHostOkHttpClient,
            mRedditDataRoomDatabase, glide, mVideoMuteManager, commentsPane != null, activity.accessToken,
            activity.accountName, post, locale, mSharedPreferences, mCurrentAccountSharedPreferences,
            mNsfwAndSpoilerSharedPreferences, mPostDetailsSharedPreferences, mPostHistorySharedPreferences, mExoCreator
        ) { updated ->
            if (binding === views && isAdded) {
                EventBus.getDefault().post(PostUpdateEventToPostList(updated, postListPosition))
                setupMenu()
            }
        }
        mPostAdapter = header
        val status = CommentsStatusRecyclerViewAdapter(
            activity, ::changeToNormalThreadMode, { vm.fetchCommentsRespectRecommendedSort(false) }
        )
        val rows = CommentsRecyclerViewAdapterNew(
            activity, this, mCustomThemeWrapper, mOauthRetrofit, activity.accessToken, activity.accountName,
            post, locale, singleId, mSharedPreferences, mNsfwAndSpoilerSharedPreferences,
            object : CommentsRecyclerViewAdapterNew.CommentRecyclerViewAdapterCallback {
                override fun toggleExpandComment(position: Int) = vm.toggleExpandComment(position)
                override fun collapseComment(position: Int) {
                    vm.collapseComment(position)
                }
                override fun fetchMoreChildComments(position: Int) = vm.fetchMoreChildComments(position)
                override fun beforeBind(comment: Comment) {
                    if (binding === views) vm.applyLateRecovery(comment)
                }
            }
        )
        mCommentsAdapter = rows
        header.setCommentsSupplier { rows.visibleComments }
        val footer = CommentsFooterRecyclerViewAdapter(activity) { vm.fetchMoreComments() }
        val primary = views.postDetailRecyclerViewViewPostDetailFragment
        val list = commentsPane ?: primary
        concat = if (commentsPane != null) {
            primary.itemAnimator = RebindInPlaceItemAnimator()
            ConcatAdapter(status, rows, footer)
        } else ConcatAdapter(header, status, rows, footer)
        list.itemAnimator = CommentsItemAnimator()
        primary.cacheManager = header
        primary.playerInitializer = Container.Initializer {
            PlaybackInfo(PlaybackInfo.INDEX_UNSET, PlaybackInfo.TIME_UNSET, VolumeInfo(true, 0f))
        }

        mRedditDataRoomDatabase.subscribedUserDao().getSubscribedUsersLiveData(activity.accountName)
            .observe(viewLifecycleOwner) { users ->
                val marks = UserMarks.from(users)
                header.setUserMarks(marks)
                rows.setUserMarks(marks)
            }
        vm.uiState.observe(viewLifecycleOwner) { state ->
            status.isSingleCommentThreadMode = !state.singleCommentId.isNullOrEmpty()
            status.isInitiallyLoading = state.isInitialLoading
            status.isInitiallyLoadingFailed = state.isInitialLoadingFailed
            footer.isLoadingMoreChildren = state.isLoadingMoreChildren
            footer.loadMoreChildrenSuccess = state.loadMoreChildrenSuccess
            list.post {
                if (binding === views && isAdded) {
                    status.notifyIfStateChanged()
                    footer.notifyIfStateChanged()
                }
            }
            views.swipeRefreshLayoutViewPostDetailFragment.isRefreshing =
                (post == null && state.isInitialLoading) || state.isRefreshing
            val error = state.errorViewError
            when {
                state.isInitialLoading -> {
                    views.fetchPostInfoLinearLayoutViewPostDetailFragment.visibility = View.GONE
                    glide.clear(views.fetchPostInfoImageViewViewPostDetailFragment)
                    rows.initiallyLoading()
                }
                error != null -> {
                    val reason = error.getErrorReason(activity)
                    views.swipeRefreshLayoutViewPostDetailFragment.isRefreshing = false
                    views.fetchPostInfoLinearLayoutViewPostDetailFragment.visibility = View.VISIBLE
                    views.fetchPostInfoTextViewViewPostDetailFragment.text =
                        if (reason.isBlank()) getString(R.string.load_post_error)
                        else getString(R.string.load_post_error_with_reason, reason)
                    glide.load(R.drawable.error_image).into(views.fetchPostInfoImageViewViewPostDetailFragment)
                }
                !state.isInitialLoadingFailed -> {
                    if (!renderContent()) return@observe
                    vm.tryMarkingPostAsRead()
                }
            }
            if (state.fetchPostFailed) showMessage(R.string.refresh_post_failed)
            state.sortType?.let {
                sortType = it
                activity.displayToolbarSortAndTitle(this)
                views.fetchPostInfoLinearLayoutViewPostDetailFragment.visibility = View.GONE
                glide.clear(views.fetchPostInfoImageViewViewPostDetailFragment)
            }
        }
        vm.dataState.observe(viewLifecycleOwner) { state ->
            state.post?.let {
                post = it
                adoptGalleryPage(it)
                activity.displayToolbarSortAndTitle(this)
                header.updatePost(it)
                rows.updatePost(it)
                EventBus.getDefault().post(PostUpdateEventToPostList(it, postListPosition))
                setupMenu()
            }
            comments = state.comments
            children = state.children
            rows.submitList(comments) {
                if (binding === views && rows.itemCount > 0) restoreCommentScrollPosition()
            }
            status.emptyComments = comments.isNullOrEmpty()
            status.notifyIfStateChanged()
            footer.hasMoreChildren = state.hasMoreChildren
            footer.notifyIfStateChanged()
            applyResume()
            releaseOffScreenRecoveries()
        }
        vm.lateRecoveryLiveData.observe(viewLifecycleOwner) {
            releaseOffScreenRecoveries()
            setupMenu()
        }
    }

    private fun setupScroll(activity: ViewPostDetailActivity, list: RecyclerView) {
        val lockFab = mSharedPreferences.getBoolean(Prefs.LOCK_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON, false)
        val swipeUpToHide = mSharedPreferences.getBoolean(Prefs.SWIPE_UP_TO_HIDE_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON, false)
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (!isAdded || commentsList !== recyclerView) return
                if (!lockFab) {
                    if (recyclerView.canScrollVertically(1) && (dy > 0) == swipeUpToHide) activity.showFab()
                    else activity.hideFab()
                }
                val state = vm.uiState.value ?: return
                if (vm.dataState.value?.comments.isNullOrEmpty() || state.isLoadingMoreChildren ||
                    !state.loadMoreChildrenSuccess
                ) return
                val manager = recyclerView.layoutManager as? LinearLayoutManager ?: return
                val first = manager.findFirstVisibleItemPosition()
                if (first >= 0 && manager.childCount + first >= manager.itemCount) vm.fetchMoreComments()
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE || commentsList !== recyclerView || !isAdded) return
                releaseOffScreenRecoveries()
                recyclerView.removeCallbacks(resumeCaptureRunnable)
                val since = SystemClock.uptimeMillis() - lastResumeCaptureAt
                if (since >= RESUME_CAPTURE_THROTTLE_MS) captureResumeSnapshot()
                else recyclerView.postDelayed(resumeCaptureRunnable, RESUME_CAPTURE_THROTTLE_MS - since)
            }
        })
        if (commentsPane != null) {
            binding?.postDetailRecyclerViewViewPostDetailFragment?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) releaseOffScreenPostRecovery()
                }
            })
        }
    }

    private fun setupSwipe(activity: ViewPostDetailActivity, list: RecyclerView) {
        val actions = SwipeActionPainter(activity, mCustomThemeWrapper, true)
        painter = actions
        actions.vibrateWhenActionTriggered = mSharedPreferences.getBoolean(Prefs.VIBRATE_WHEN_ACTION_TRIGGERED, true)
        configureSwipeActionLevels()
        touchHelper = AdjustableTouchSlopItemTouchHelper(object : AdjustableTouchSlopItemTouchHelper.Callback() {
            override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
                val flags = if (viewHolder is CommentsRecyclerViewAdapterNew.CommentBaseViewHolder) {
                    ItemTouchHelper.START or ItemTouchHelper.END
                } else 0
                return makeMovementFlags(0, flags)
            }

            override fun onMove(
                recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

            override fun convertToAbsoluteDirection(flags: Int, layoutDirection: Int): Int {
                if (!shouldSwipeBack) return super.convertToAbsoluteDirection(flags, layoutDirection)
                shouldSwipeBack = false
                return 0
            }

            override fun onChildDraw(
                c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
                dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
            ) {
                if (isCurrentlyActive) actions.onDrag(viewHolder.itemView, dX)
                val travel = actions.draw(c, viewHolder.itemView, dX)
                if (!isCurrentlyActive) {
                    val action = actions.consumeAction()
                    if (action != SwipeActionLevels.NONE) mCommentsAdapter?.onItemSwipe(viewHolder, action)
                }
                super.onChildDraw(c, recyclerView, viewHolder, travel, dY, actionState, isCurrentlyActive)
            }

            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = 1f
        })
        list.setOnTouchListener { _, event ->
            shouldSwipeBack = event.action == MotionEvent.ACTION_CANCEL || event.action == MotionEvent.ACTION_UP
            false
        }
        if (SwipeActionPreferences.commentSwipeEnabled(mSharedPreferences)) attachSwipe(list)
    }

    private fun attachSwipe(list: RecyclerView?) {
        touchHelper?.attachToRecyclerView(list, Prefs.getFloat(mSharedPreferences, Prefs.SWIPE_ACTION_SENSITIVITY_IN_COMMENTS, "5"))
    }

    private fun configureSwipeActionLevels(threshold: Float = SwipeActionPreferences.threshold(mSharedPreferences)) {
        painter?.levels?.configure(
            SwipeActionPreferences.commentLeftLevels(mSharedPreferences),
            SwipeActionPreferences.commentRightLevels(mSharedPreferences), threshold
        )
    }

    private var widthListener: View.OnLayoutChangeListener? = null

    private fun setupWidthListener(views: FragmentViewPostDetailBinding, list: RecyclerView) {
        var previousWidth = 0
        val listener = View.OnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
            val width = right - left
            if (width != previousWidth) {
                previousWidth = width
                v.post {
                    val activity = host ?: return@post
                    if (binding !== views || width != previousWidth) return@post
                    mPostAdapter?.provideItemWidth(Utils.convertPxToDp(width, activity))
                    refreshAdapters()
                }
            }
        }
        widthListener = listener
        list.addOnLayoutChangeListener(listener)
    }

    private fun observeModeration(activity: ViewPostDetailActivity) {
        vm.postModerationEventLiveData.observe(viewLifecycleOwner) { event ->
            showMessage(event.toastMessageResId)
            when (event) {
                is PostModerationEvent.Saved, is PostModerationEvent.Unsaved,
                is PostModerationEvent.Hid, is PostModerationEvent.Unhid -> setupMenu()
                is PostModerationEvent.Deleted -> activity.finish()
                else -> Unit
            }
        }
        vm.commentModerationEventLiveData.observe(viewLifecycleOwner) { showMessage(it.toastMessageResId) }
        vm.commentRecoveryEventLiveData.observe(viewLifecycleOwner) { result ->
            val message = when {
                result.recovered > 0 -> getString(R.string.recovered_deleted_comments, result.recovered, result.attempted)
                !result.completed -> getString(R.string.recover_deleted_comments_interrupted)
                else -> getString(R.string.no_deleted_comments_to_recover)
            }
            Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun bindContent(activity: ViewPostDetailActivity, savedState: Bundle?) {
        val owner = viewLifecycleOwner
        val message = mMessageFullname
        if (activity.accountName != Account.ANONYMOUS_ACCOUNT && message != null) {
            ReadMessage.readMessage(mOauthRetrofit, activity.accessToken, message, object : ReadMessage.ReadMessageListener {
                override fun readSuccess() {
                    if (!isAdded || binding == null || viewLifecycleOwner !== owner || mMessageFullname != message) return
                    mMessageFullname = null
                    InboxCount.decrement(mCurrentAccountSharedPreferences)
                }

                override fun readFailed() = Unit
            })
        }
        val initial = post
        val cache = when {
            savedState != null || vm.getSingleCommentId() != null -> null
            initial != null -> postDetailCommentsCacheManager.getCache(initial)
            else -> postDetailCommentsCacheManager.getCache(postId)
        }
        if (initial == null) {
            if (cache != null) {
                restoreCache(cache)
                postDetailCommentsCacheManager.removeCache(postId)
                if (renderContent()) restoreCommentScrollPosition()
            } else {
                vm.fetchPostAndCommentsById(postId)
            }
            return
        }

        // Recovery may answer synchronously. Fetch comments concurrently only if it is still pending.
        var fetchingComments = false
        awaitingRecovery = true
        vm.recoverPostBeforeFirstRender(initial) { recovered ->
            if (!isAdded || binding == null || viewLifecycleOwner !== owner) return@recoverPostBeforeFirstRender
            awaitingRecovery = false
            post = recovered
            adoptGalleryPage(recovered)
            mPostAdapter?.updatePost(recovered)
            if (!renderContent()) return@recoverPostBeforeFirstRender
            when {
                cache != null -> {
                    restoreCache(cache)
                    postDetailCommentsCacheManager.removeCache(recovered)
                    restoreCommentScrollPosition()
                }
                comments != null -> restoreCommentScrollPosition()
                !fetchingComments -> vm.fetchCommentsRespectRecommendedSort(false)
            }
        }
        if (awaitingRecovery && cache == null && comments == null && !needsSensitiveWarning(activity)) {
            fetchingComments = true
            vm.fetchCommentsRespectRecommendedSort(false)
        }
    }

    private fun restoreCache(cache: PostDetailCommentsCache) {
        vm.restoreCache(cache)
        if (vm.getPost() == null) {
            vm.setPost(cache.post)
            viewPostDetailActivityViewModel.post = cache.post
        }
        commentScrollPosition = cache.scrollPosition
    }

    private fun needsSensitiveWarning(activity: ViewPostDetailActivity) =
        post?.isNSFW == true && !mNsfwAndSpoilerSharedPreferences.getBoolean(
            AccountScope.key(activity.accountName, Prefs.NSFW_BASE), false
        )

    private fun renderContent(): Boolean {
        val activity = host ?: return false
        val list = binding?.postDetailRecyclerViewViewPostDetailFragment ?: return false
        if (awaitingRecovery || activity.isFinishing || activity.isDestroyed) return false
        if (needsSensitiveWarning(activity)) {
            if (warning?.isShowing != true) {
                warning = MaterialAlertDialogBuilder(activity, R.style.MaterialAlertDialogTheme)
                    .setTitle(R.string.warning)
                    .setMessage(R.string.this_post_contains_sensitive_content)
                    .setPositiveButton(R.string.leave) { _, _ -> host?.finish() }
                    .setCancelable(false)
                    .show()
            }
            return false
        }
        setupMenu()
        val pane = commentsPane
        if (list.adapter == null) list.adapter = if (pane != null) mPostAdapter else concat
        if (pane != null && pane.adapter == null) pane.adapter = concat
        return true
    }

    private fun releaseOffScreenRecoveries() {
        releaseOffScreenPostRecovery()
        releaseOffScreenCommentRecoveries()
    }

    private fun releaseOffScreenPostRecovery() {
        val list = binding?.postDetailRecyclerViewViewPostDetailFragment ?: return
        val mPostAdapter = mPostAdapter ?: return
        if (!isAdded || !vm.hasLatePostRecovery()) return
        if (list.isComputingLayout) {
            list.post { if (binding?.postDetailRecyclerViewViewPostDetailFragment === list) releaseOffScreenPostRecovery() }
            return
        }
        for (index in 0 until list.childCount) {
            if (list.getChildViewHolder(list.getChildAt(index)).bindingAdapter === mPostAdapter) return
        }
        vm.applyLatePostRecovery()?.let {
            post = it
            mPostAdapter.updatePost(it)
        }
    }

    private fun releaseOffScreenCommentRecoveries() {
        val list = commentsList ?: return
        val mCommentsAdapter = mCommentsAdapter ?: return
        if (!isAdded) return
        val released = vm.getHeldLateRecoveryIds()
        if (released.isEmpty()) return
        if (list.isComputingLayout) {
            list.post { if (commentsList === list) releaseOffScreenCommentRecoveries() }
            return
        }
        val current = mCommentsAdapter.currentList
        for (index in 0 until list.childCount) {
            val holder = list.getChildViewHolder(list.getChildAt(index))
            if (holder.bindingAdapter !== mCommentsAdapter) continue
            val comment = current.getOrNull(holder.bindingAdapterPosition) ?: return
            comment.id?.let { released.remove(it) }
        }
        if (released.isEmpty()) return
        vm.releaseLateRecoveries(released)
        current.forEachIndexed { index, comment ->
            if (comment?.id in released) mCommentsAdapter.notifyItemChanged(index)
        }
    }

    private fun readResumeArguments(args: Bundle) {
        if (!args.containsKey(EXTRA_RESUME_COMMENT_FULLNAME) && !args.containsKey(EXTRA_RESUME_ABOVE_COMMENTS) &&
            !args.containsKey(EXTRA_RESUME_GALLERY_PAGE)
        ) return
        resumeCommentFullname = args.getString(EXTRA_RESUME_COMMENT_FULLNAME)
        resumeCommentPosition = args.getInt(EXTRA_RESUME_COMMENT_POSITION, -1)
        resumeCommentOffset = args.getInt(EXTRA_RESUME_COMMENT_OFFSET)
        resumeAboveComments = args.getBoolean(EXTRA_RESUME_ABOVE_COMMENTS)
        resumeGalleryPage = args.getInt(EXTRA_RESUME_GALLERY_PAGE, -1)
        if (resumeGalleryPage >= 0) {
            // The header can bind before the data observer sees the first post.
            currentGalleryPage = resumeGalleryPage
            galleryPageAdopted = true
        }
        resumeCollapsed = args.getStringArrayList(EXTRA_RESUME_COLLAPSED)?.toHashSet()
        resumeScrollPending = true
        resumeRevealed = resumeCommentFullname == null && !resumeAboveComments
        val list = commentsList ?: return
        if (!resumeRevealed) {
            ScrollAnchor.hideUntilRestored(list, RESUME_COMMENT_REVEAL_TIMEOUT_MS) { revealResumedThread(list) }
        }
    }

    private fun adoptGalleryPage(item: Post) {
        when {
            resumeGalleryPage >= 0 -> {
                item.galleryPageIndex = resumeGalleryPage
                currentGalleryPage = resumeGalleryPage
                resumeGalleryPage = -1
            }
            !galleryPageAdopted -> currentGalleryPage = item.galleryPageIndex.coerceAtLeast(0)
        }
        galleryPageAdopted = true
    }

    fun onGalleryPageSettled(page: Int) {
        if (page < 0 || binding == null) return
        currentGalleryPage = page
        galleryPageAdopted = true
        post?.galleryPageIndex = page
    }

    private fun revealResumedThread(list: RecyclerView) {
        if (commentsList !== list || !isAdded) return
        resumeRevealed = true
        list.visibility = View.VISIBLE
    }

    private fun applyResume() {
        val current: List<Comment?> = comments ?: return
        if (current.isEmpty()) return
        val collapsed = resumeCollapsed
        if (!collapsed.isNullOrEmpty() && ++resumeCollapsePasses <= MAX_RESUME_COLLAPSE_PASSES) {
            // Each collapse changes all later indices. Resume from the next data emission.
            val index = current.indexOfFirst { it != null && it.hasReply() && it.isExpanded && it.fullName in collapsed }
            if (index >= 0) {
                vm.collapseComment(index)
                return
            }
        }
        resumeCollapsed = null
        if (!resumeScrollPending) return
        val list = commentsList ?: return
        val rows = mCommentsAdapter ?: return
        val adapter = concat ?: return
        resumeScrollPending = false
        val position = if (resumeAboveComments) {
            resumeCommentPosition
        } else {
            val name = resumeCommentFullname
            val found = if (name.isNullOrEmpty()) -1 else current.indexOfFirst { it?.fullName == name }
            val target = if (found >= 0) found else resumeCommentPosition
            if (target in current.indices) adapter.getAbsolutePosition(rows, target) else ScrollAnchor.NO_POSITION
        }
        when {
            position == ScrollAnchor.NO_POSITION -> revealResumedThread(list)
            resumeRevealed -> ScrollAnchor.scrollTo(list, position, resumeCommentOffset)
            else -> ScrollAnchor.applyHiddenAwaitingCaller(list, position, resumeCommentOffset, { revealResumedThread(list) })
        }
    }

    private fun captureResumeSnapshot() {
        val activity = host ?: return
        val list = commentsList ?: return
        list.removeCallbacks(resumeCaptureRunnable)
        lastResumeCaptureAt = SystemClock.uptimeMillis()
        ResumeState.capture(activity)
    }

    fun captureResumeState(out: Bundle): Boolean {
        val list = commentsList ?: return false
        if (currentGalleryPage > 0) out.putInt(EXTRA_RESUME_GALLERY_PAGE, currentGalleryPage)
        val current: List<Comment?>? = comments
        val rows = mCommentsAdapter ?: return !out.isEmpty
        val adapter = concat ?: return !out.isEmpty
        if (current.isNullOrEmpty()) return !out.isEmpty
        val anchor = ScrollAnchor.captureTopmost(list)
        if (!anchor.isValid) return !out.isEmpty
        val local = adapter.getLocalPosition(rows, anchor.position)
        val recorded = PostDetailResumeAnchor.forTopRow(local, current.size, anchor.position, anchor.offset)
        if (recorded.aboveComments) {
            out.putBoolean(EXTRA_RESUME_ABOVE_COMMENTS, true)
            out.putInt(EXTRA_RESUME_COMMENT_POSITION, recorded.position)
        } else {
            val comment = current.getOrNull(recorded.commentIndex) ?: return !out.isEmpty
            out.putString(EXTRA_RESUME_COMMENT_FULLNAME, comment.fullName)
            out.putInt(EXTRA_RESUME_COMMENT_POSITION, recorded.commentIndex)
        }
        out.putInt(EXTRA_RESUME_COMMENT_OFFSET, recorded.offset)
        val collapsed = ArrayList<String>()
        for (comment in current) {
            if (comment != null && comment.hasReply() && !comment.isExpanded) collapsed.add(comment.fullName)
        }
        if (collapsed.isNotEmpty()) out.putStringArrayList(EXTRA_RESUME_COLLAPSED, collapsed)
        return true
    }

    private fun restoreCommentScrollPosition() {
        if (commentScrollPosition < 0) return
        val rows = mCommentsAdapter ?: return
        if (rows.itemCount == 0 || commentsList?.adapter == null) return
        val absolute = concat?.getAbsolutePosition(rows, commentScrollPosition.coerceAtMost(rows.itemCount - 1)) ?: return
        if (absolute >= 0) commentsList?.scrollToPosition(absolute)
        commentScrollPosition = -1
    }

    fun goToTop() {
        fun scroll(list: RecyclerView?) {
            (list?.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(0, 0)
        }
        scroll(binding?.postDetailRecyclerViewViewPostDetailFragment)
        scroll(commentsPane)
    }

    fun searchComment(query: String, searchNextComment: Boolean) {
        val rows = mCommentsAdapter ?: return
        val previous = rows.searchedPosition
        val position = vm.getNextSearchedPosition(query, previous, searchNextComment)
        if (position < 0) return
        val absolute = concat?.getAbsolutePosition(rows, position) ?: return
        if (absolute < 0) return
        if (previous >= 0) rows.notifyItemChanged(previous)
        rows.highlightSearchResult(position)
        searchPosition = absolute
        scrollToSearchResult()
    }

    private fun scrollToSearchResult() {
        val list = commentsList ?: return
        if (searchPosition == RecyclerView.NO_POSITION) return
        searchPan = windowPanMarker()
        list.getLocationOnScreen(location)
        val top = ViewCompat.getRootWindowInsets(list)
            ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())?.top ?: 0
        jumpToPosition(list, searchPosition, (top - location[1]).coerceAtLeast(0))
    }

    private fun windowPanMarker(): Int {
        host?.window?.decorView?.getLocationOnScreen(location)
        return location[1]
    }

    fun resetSearchedPosition() {
        searchPosition = RecyclerView.NO_POSITION
        searchPan = 0
        val rows = mCommentsAdapter ?: return
        rows.resetSearchedPosition(vm.checkIfNotifyOldSearchedPositionNeeded(rows.searchedPosition))
    }

    fun scrollToNextParentComment() = scrollToTopLevel(true)

    fun scrollToPreviousParentComment() = scrollToTopLevel(false)

    private fun scrollToTopLevel(next: Boolean) {
        val manager = commentsList?.layoutManager as? LinearLayoutManager ?: return
        val rows = mCommentsAdapter ?: return
        val adapter = concat ?: return
        val first = manager.findFirstVisibleItemPosition()
        val top = if (first < adapter.getAbsolutePosition(rows, 0)) -1 else {
            adapter.getLocalPosition(rows, first).takeIf { it >= 0 } ?: rows.itemCount
        }
        scrollToComment(if (next) vm.getNextParentCommentPosition(top) else vm.getPreviousParentCommentPosition(top))
    }

    fun scrollToParentComment(position: Int, currentDepth: Int) {
        if (binding != null) scrollToComment(vm.getParentCommentPosition(position, currentDepth))
    }

    private fun scrollToComment(position: Int) {
        if (position < 0) return
        val list = commentsList ?: return
        val rows = mCommentsAdapter ?: return
        val absolute = concat?.getAbsolutePosition(rows, position) ?: return
        if (absolute >= 0) jumpToPosition(list, absolute, 0)
    }

    private fun jumpToPosition(list: RecyclerView, position: Int, offset: Int) {
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        list.stopScroll()
        manager.scrollToPositionWithOffset(position, offset)
    }

    fun delayTransition() {
        commentsList?.let { TransitionManager.beginDelayedTransition(it, AutoTransition()) }
    }

    fun getIsNsfwSubreddit() = host?.isNsfwSubreddit ?: false

    fun loadIcon(comments: List<Comment>, loadIconListener: UserProfileImagesBatchLoader.LoadIconListener) {
        val owner = viewLifecycleOwnerLiveData.value ?: return
        host?.loadAuthorIcons(comments) { name, url ->
            if (isAdded && viewLifecycleOwnerLiveData.value === owner) loadIconListener.loadIconSuccess(name, url)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.view_post_detail_fragment, menu)
        applyMenuItemTheme(menu)
        options = menu
        setupMenu()
    }

    @SuppressLint("RestrictedApi")
    protected fun applyMenuItemTheme(menu: Menu): Boolean {
        val activity = host ?: return false
        val tint = ColorStateList.valueOf(mCustomThemeWrapper.toolbarPrimaryTextAndIconColor)
        for (index in 0 until menu.size()) {
            val item = menu.getItem(index)
            if ((item as? MenuItemImpl)?.requestsActionButton() == true) MenuItemCompat.setIconTintList(item, tint)
            Utils.setTitleWithCustomFontToMenuItem(activity.typeface, item, null)
        }
        return true
    }

    private fun setupMenu() {
        val menu = options ?: return
        val item = post ?: return
        val activity = host ?: return
        fun update(id: Int, visible: Boolean = true, title: Int? = null) {
            val action = menu.findItem(id) ?: return
            action.isVisible = visible
            if (title != null) Utils.setTitleWithCustomFontToMenuItem(activity.typeface, action, getString(title))
        }
        update(R.id.action_comment_view_post_detail_fragment)
        update(R.id.action_sort_view_post_detail_fragment)
        update(R.id.action_report_view_post_detail_fragment)
        update(R.id.action_add_to_post_filter_view_post_detail_fragment)
        update(R.id.action_more_post_options_view_post_detail_fragment)
        update(R.id.action_crosspost_view_post_detail_fragment, activity.accountName != Account.ANONYMOUS_ACCOUNT)
        update(R.id.action_hide_view_post_detail_fragment,
            title = if (item.isHidden) R.string.action_unhide_post else R.string.action_hide_post)
        update(R.id.action_save_view_post_detail_fragment,
            title = if (item.isSaved) R.string.action_unsave_post else R.string.action_save_post)
        val author = item.author == activity.accountName
        update(R.id.action_edit_view_post_detail_fragment, author && item.postType == Post.TEXT_TYPE)
        update(R.id.action_delete_view_post_detail_fragment, author)
        update(R.id.action_nsfw_view_post_detail_fragment, author,
            if (item.isNSFW) R.string.action_unmark_nsfw else R.string.action_mark_nsfw)
        update(R.id.action_spoiler_view_post_detail_fragment, author,
            if (item.isSpoiler) R.string.action_unmark_spoiler else R.string.action_mark_spoiler)
        update(R.id.action_edit_flair_view_post_detail_fragment, author)
        update(R.id.action_view_crosspost_parent_view_post_detail_fragment, item.crosspostParentId != null)
        update(R.id.action_read_aloud_view_post_detail_fragment, title = readAloudTitle(activity))
        update(R.id.action_translate_view_post_detail_fragment, title = R.string.translate)
        val canRecover = item.isRemoved || item.isAuthorDeleted || FetchRemovedPost.isRemovalPlaceholder(item.selfText) ||
            FetchRemovedPost.isRemovalPlaceholder(item.title)
        update(R.id.action_recover_post_view_post_detail_fragment, canRecover, R.string.recover_post)
        update(R.id.action_recover_comments_view_post_detail_fragment, vm.hasUnrecoveredComments(), R.string.recover_deleted_comments)
    }

    private fun readAloudTitle(activity: ViewPostDetailActivity) =
        if (activity.textToSpeechHelper.isSpeaking()) R.string.stop_reading else R.string.read_aloud

    override fun onPrepareOptionsMenu(menu: Menu) {
        super.onPrepareOptionsMenu(menu)
        val activity = host ?: return
        val item = menu.findItem(R.id.action_read_aloud_view_post_detail_fragment) ?: return
        if (item.isVisible) Utils.setTitleWithCustomFontToMenuItem(activity.typeface, item, getString(readAloudTitle(activity)))
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val activity = host ?: return false
        if (binding == null) return false
        when (item.itemId) {
            R.id.action_search_view_post_detail_fragment -> {
                if (activity.toggleSearchPanelVisibility()) resetSearchedPosition()
                return false
            }
            R.id.action_refresh_view_post_detail_fragment -> {
                vm.refresh(true, true)
                return true
            }
        }
        val post = post ?: return false
        val manager = activity.supportFragmentManager
        when (item.itemId) {
            R.id.action_comment_view_post_detail_fragment -> writeComment(activity, post)
            R.id.action_save_view_post_detail_fragment -> vm.toggleSavePost(postListPosition)
            R.id.action_sort_view_post_detail_fragment -> if (!manager.isStateSaved) {
                PostCommentSortTypeBottomSheetFragment.getNewInstance(vm.uiState.value?.sortType).show(manager, null)
            }
            R.id.action_view_crosspost_parent_view_post_detail_fragment -> post.crosspostParentId?.let {
                startActivity(Intent(activity, ViewPostDetailActivity::class.java).putExtra(ViewPostDetailActivity.EXTRA_POST_ID, it))
            }
            R.id.action_hide_view_post_detail_fragment -> vm.toggleHidePost(postListPosition)
            R.id.action_edit_view_post_detail_fragment -> {
                if (post.mediaMetadataMap == null) {
                    val edit = Intent(activity, EditPostActivity::class.java).apply {
                        putExtra(EditPostActivity.EXTRA_FULLNAME, post.fullName)
                        putExtra(EditPostActivity.EXTRA_TITLE, post.title)
                        putExtra(EditPostActivity.EXTRA_CONTENT, post.selfText)
                        putExtra(EditPostActivity.EXTRA_SUBREDDIT_NAME, post.subredditName)
                    }
                    startActivityForResult(edit, EDIT_POST_REQUEST_CODE)
                } else Toast.makeText(activity, R.string.cannot_edit_post_with_images, Toast.LENGTH_LONG).show()
            }
            R.id.action_delete_view_post_detail_fragment -> confirmDelete(R.string.delete_this_post) {
                vm.deletePost(postListPosition)
            }
            R.id.action_nsfw_view_post_detail_fragment -> vm.toggleNSFW(postListPosition)
            R.id.action_spoiler_view_post_detail_fragment -> vm.toggleSpoiler(postListPosition)
            R.id.action_edit_flair_view_post_detail_fragment -> showFlair(post, false)
            R.id.action_report_view_post_detail_fragment -> {
                if (activity.accountName == Account.ANONYMOUS_ACCOUNT) toast(R.string.login_first)
                else startActivity(Intent(activity, ReportActivity::class.java).apply {
                    putExtra(ReportActivity.EXTRA_SUBREDDIT_NAME, post.subredditName)
                    putExtra(ReportActivity.EXTRA_THING_FULLNAME, post.fullName)
                })
            }
            R.id.action_crosspost_view_post_detail_fragment ->
                startActivity(Intent(activity, SubmitCrosspostActivity::class.java).putExtra(SubmitCrosspostActivity.EXTRA_POST, post))
            R.id.action_add_to_post_filter_view_post_detail_fragment ->
                startActivity(Intent(activity, PostFilterPreferenceActivity::class.java).putExtra(PostFilterPreferenceActivity.EXTRA_POST, post))
            R.id.action_read_aloud_view_post_detail_fragment -> {
                val speech = activity.textToSpeechHelper
                if (speech.isSpeaking()) speech.stop() else speech.speak(post.readableText())
            }
            R.id.action_translate_view_post_detail_fragment -> Utils.translateText(activity, post.readableText())
            R.id.action_recover_comments_view_post_detail_fragment -> {
                toast(R.string.recovering_deleted_comments)
                vm.recoverRemovedComments()
            }
            R.id.action_recover_post_view_post_detail_fragment -> recoverPost(post)
            R.id.action_more_post_options_view_post_detail_fragment -> if (!childFragmentManager.isStateSaved) {
                PostOptionsBottomSheetFragment.newInstance(post, postListPosition, false).show(childFragmentManager, null)
            }
            else -> return false
        }
        return true
    }

    private fun Post.readableText() = listOfNotNull(title, selfTextPlain).filter { it.isNotEmpty() }.joinToString("\n\n")

    private fun writeComment(activity: ViewPostDetailActivity, post: Post) {
        when {
            post.isArchived -> showMessage(R.string.archived_post_reply_unavailable)
            post.isLocked -> showMessage(R.string.locked_post_comment_unavailable)
            activity.accountName == Account.ANONYMOUS_ACCOUNT -> showMessage(R.string.login_first)
            else -> {
                val intent = Intent(activity, CommentActivity::class.java).apply {
                    putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, post.author)
                    putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, post.title)
                    putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, post.selfText)
                    putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, post.selfTextPlain)
                    putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, post.fullName)
                    putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, 0)
                    putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, post.subredditName)
                    putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, false)
                }
                startActivityForResult(intent, CommentActivity.WRITE_COMMENT_REQUEST_CODE)
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || !::viewPostDetailFragmentViewModel.isInitialized) return
        when (requestCode) {
            CommentActivity.WRITE_COMMENT_REQUEST_CODE -> {
                if (data == null) return
                val comment = data.getParcelableExtra<Comment>(CommentActivity.RETURN_EXTRA_COMMENT_DATA_KEY)
                if (comment == null) {
                    toast(R.string.send_comment_failed)
                } else if (comment.depth == 0) {
                    addComment(comment)
                } else {
                    val parent = data.getStringExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY) ?: return
                    val position = data.getIntExtra(CommentActivity.EXTRA_PARENT_POSITION_KEY, -1)
                    if (position >= 0) addChildComment(comment, parent, position)
                }
            }
            EDIT_POST_REQUEST_CODE -> vm.refresh(true, false)
        }
    }

    private fun recoverPost(original: Post) {
        val owner = viewLifecycleOwnerLiveData.value ?: return
        toast(R.string.fetching_removed_post)
        FetchRemovedPost.fetchRemovedPost(mArcticShiftRetrofit, original, object : FetchRemovedPost.FetchRemovedPostListener {
            override fun fetchSuccess(post: Post) {
                if (!isAdded || viewLifecycleOwnerLiveData.value !== owner) return
                this@ViewPostDetailFragmentNew.post = post
                mPostAdapter?.updatePost(post)
                setupMenu()
                EventBus.getDefault().post(PostUpdateEventToPostList(post, postListPosition))
            }

            override fun fetchFailed() {
                if (isAdded && viewLifecycleOwnerLiveData.value === owner) toast(R.string.show_removed_post_failed)
            }
        })
    }

    fun recoverComment(comment: Comment?, position: Int) {
        val owner = viewLifecycleOwnerLiveData.value ?: return
        if (comment == null) return
        toast(R.string.fetching_removed_comment)
        FetchRemovedComment.fetchRemovedComment(mArcticShiftRetrofit, comment, object : FetchRemovedComment.FetchRemovedCommentListener {
            override fun fetchSuccess(
                recoveredMarkdown: String, recoveredAuthor: String?, recoveredAuthorFlair: String?, recoveredAuthorFlairHTML: String?
            ) {
                if (!isAdded || viewLifecycleOwnerLiveData.value !== owner) return
                vm.recoverComment(comment, recoveredMarkdown, recoveredAuthor, recoveredAuthorFlair, recoveredAuthorFlairHTML, position)
            }

            override fun fetchFailed() {
                if (isAdded && viewLifecycleOwnerLiveData.value === owner) toast(R.string.show_removed_comment_failed)
            }
        })
    }

    private fun showFlair(post: Post, allowRemoval: Boolean) {
        val manager = host?.supportFragmentManager ?: return
        if (manager.isStateSaved || binding == null) return
        val sheet = FlairBottomSheetFragment().apply {
            arguments = bundleOf(
                FlairBottomSheetFragment.EXTRA_SUBREDDIT_NAME to post.subredditName,
                FlairBottomSheetFragment.EXTRA_CALLING_FRAGMENT_ID to viewPostDetailFragmentId,
                FlairBottomSheetFragment.EXTRA_SHOW_REMOVE_FLAIR_OPTION to allowRemoval
            )
        }
        sheet.show(manager, null)
    }

    private fun confirmDelete(title: Int, onDelete: () -> Unit) {
        val activity = host ?: return
        if (binding == null || activity.isFinishing || activity.isDestroyed) return
        deleteDialog?.dismiss()
        deleteDialog = MaterialAlertDialogBuilder(activity, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(R.string.are_you_sure)
            .setPositiveButton(R.string.delete) { _, _ -> if (isAdded && binding != null) onDelete() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun toast(resId: Int) {
        val activity = host ?: return
        if (binding != null) Toast.makeText(activity, resId, Toast.LENGTH_SHORT).show()
    }

    private fun showMessage(resId: Int) {
        if (showToast) toast(resId) else host?.showSnackBar(resId)
    }

    override fun applyTheme() {
        val views = binding ?: return
        val activity = host ?: return
        views.swipeRefreshLayoutViewPostDetailFragment.apply {
            setProgressBackgroundColorSchemeColor(mCustomThemeWrapper.circularProgressBarBackground)
            setColorSchemeColors(mCustomThemeWrapper.colorAccent)
        }
        views.fetchPostInfoTextViewViewPostDetailFragment.apply {
            setTextColor(mCustomThemeWrapper.secondaryTextColor)
            if (activity.typeface != null) typeface = activity.contentTypeface
        }
    }

    fun addComment(comment: Comment?) {
        if (comment != null && ::viewPostDetailFragmentViewModel.isInitialized) vm.addComment(comment)
    }

    fun addChildComment(comment: Comment?, parentFullname: String?, parentPosition: Int) {
        if (comment != null && ::viewPostDetailFragmentViewModel.isInitialized) {
            vm.addChildComment(comment, parentFullname, parentPosition)
        }
    }

    fun editComment(comment: Comment?, position: Int) {
        if (comment != null && ::viewPostDetailFragmentViewModel.isInitialized) vm.editComment(comment, position)
    }

    fun editComment(commentContentMarkdown: String?, position: Int) {
        if (::viewPostDetailFragmentViewModel.isInitialized) vm.editComment(commentContentMarkdown, position)
    }

    fun deleteComment(fullName: String, position: Int) {
        confirmDelete(R.string.delete_this_comment) { vm.deleteComment(fullName, position) }
    }

    fun changeSortType(sortType: SortType) {
        if (binding != null) vm.fetchCommentsWithSortType(sortType.type, false)
    }

    fun changeToNormalThreadMode() {
        if (binding == null) return
        vm.clearSingleCommentId(mSharedPreferences.getBoolean(Prefs.RESPECT_SUBREDDIT_RECOMMENDED_COMMENT_SORT_TYPE, false))
    }

    fun toggleSaveComment(comment: Comment, position: Int) = vm.toggleSaveComment(comment, position)
    fun toggleReplyNotifications(comment: Comment, position: Int) = vm.toggleNotification(comment, position)

    override fun approvePost(post: Post, position: Int) = vm.approvePost(post, position)
    override fun removePost(post: Post, position: Int, isSpam: Boolean) = vm.removePost(post, position, isSpam)
    override fun toggleSticky(post: Post, position: Int) = vm.toggleSticky(post, position)
    override fun toggleLock(post: Post, position: Int) = vm.toggleLock(post, position)
    override fun toggleNSFW(post: Post, position: Int) = vm.toggleNSFW(position)
    override fun toggleSpoiler(post: Post, position: Int) = vm.toggleSpoiler(position)
    override fun changeFlair(post: Post, position: Int) = showFlair(post, true)
    override fun toggleMod(post: Post, position: Int) = vm.toggleMod(post, position)
    override fun toggleNotification(post: Post, position: Int) = vm.toggleNotification(post, position)
    override fun approveComment(comment: Comment, position: Int) = vm.approveComment(comment, position)
    override fun removeComment(comment: Comment, position: Int, isSpam: Boolean) = vm.removeComment(comment, position, isSpam)
    override fun toggleLock(comment: Comment, position: Int) = vm.toggleLock(comment, position)
    override fun toggleMod(comment: Comment, position: Int) = vm.toggleMod(comment, position)

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeSwipeActionLevelsEvent(event: ChangeSwipeActionLevelsEvent) {
        configureSwipeActionLevels()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeSwipeActionThresholdEvent(event: ChangeSwipeActionThresholdEvent) {
        configureSwipeActionLevels(event.swipeActionThreshold)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeVibrateWhenActionTriggeredEvent(event: ChangeVibrateWhenActionTriggeredEvent) {
        painter?.vibrateWhenActionTriggered = event.vibrateWhenActionTriggered
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeEnableCommentSwipeActionSwitchEvent(event: ChangeEnableCommentSwipeActionSwitchEvent) {
        attachSwipe(if (event.enableSwipeAction) commentsList else null)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onPostUpdateEvent(event: PostUpdateEventToPostDetailFragment) {
        if (binding != null && post?.id == event.post.id) vm.setPost(Post(event.post))
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onPostUpdateEvent(event: PostUpdateEventToPostList) {
        if (binding != null && vm.updatePostFromEvent(event.post)) host?.updatePostFromEvent(event.post, postListPosition)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUserTagChangedEvent(event: UserTagChangedEvent) {
        mPostAdapter?.notifyUserTagChanged(event.username)
        mCommentsAdapter?.notifyUserTagChanged(event.username)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeNSFWBlurEvent(event: ChangeNSFWBlurEvent) {
        mPostAdapter?.setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(event.needBlurNSFW, event.doNotBlurNsfwInNsfwSubreddits)
        mCommentsAdapter?.setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(event.needBlurNSFW, event.doNotBlurNsfwInNsfwSubreddits)
        refreshAdapters()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeSpoilerBlurEvent(event: ChangeSpoilerBlurEvent) {
        mPostAdapter?.setBlurSpoiler(event.needBlurSpoiler)
        mCommentsAdapter?.setBlurSpoiler(event.needBlurSpoiler)
        refreshAdapters()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeAutoplayCommentGifEvent(event: ChangeAutoplayCommentGifEvent) {
        mPostAdapter?.setAutoplayCommentGif(event.autoplayCommentGif)
        mCommentsAdapter?.setAutoplayCommentGif(event.autoplayCommentGif)
        refreshAdapters()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeNetworkStatusEvent(event: ChangeNetworkStatusEvent) {
        val autoplay = mSharedPreferences.getString(Prefs.VIDEO_AUTOPLAY, Prefs.VIDEO_AUTOPLAY_VALUE_NEVER)
        val saving = mSharedPreferences.getString(Prefs.DATA_SAVING_MODE, Prefs.DATA_SAVING_MODE_OFF)
        var changed = autoplay == Prefs.VIDEO_AUTOPLAY_VALUE_ON_WIFI &&
            mPostAdapter?.setAutoplay(event.connectedNetwork == Utils.NETWORK_TYPE_WIFI) == true
        if (saving == Prefs.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA) {
            val cellular = event.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR
            if (mPostAdapter?.setDataSavingMode(cellular) == true) changed = true
            if (mCommentsAdapter?.setDataSavingMode(cellular) == true) changed = true
        }
        if (changed) refreshAdapters()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onFlairSelectedEvent(event: FlairSelectedEvent) {
        if (binding != null && event.viewPostDetailFragmentId == viewPostDetailFragmentId) {
            vm.changeFlair(event.flair, postListPosition)
        }
    }

    private fun refreshAdapters() {
        val views = binding ?: return
        val primary = views.postDetailRecyclerViewViewPostDetailFragment
        if (primary.isComputingLayout || commentsPane?.isComputingLayout == true) {
            primary.post { if (isAdded && binding === views) refreshAdapters() }
            return
        }
        fun refreshList(list: RecyclerView) {
            val manager = list.layoutManager as? LinearLayoutManager ?: return
            val adapter = list.adapter ?: return
            val position = manager.findFirstVisibleItemPosition()
            list.adapter = null
            list.layoutManager = null
            list.adapter = adapter
            list.layoutManager = manager
            if (position > 0) list.scrollToPosition(position)
        }
        refreshList(primary)
        commentsPane?.let(::refreshList)
    }

    override fun onResume() {
        super.onResume()
        val views = binding ?: return
        mPostAdapter?.setCanStartActivity(true)
        mCommentsAdapter?.setCanStartActivity(true)
        views.postDetailRecyclerViewViewPostDetailFragment.onWindowVisibilityChanged(View.VISIBLE)
        views.root.viewTreeObserver.addOnPreDrawListener(searchPreDraw)
        vm.tryMarkingPostAsRead()
    }

    override fun onPause() {
        binding?.let {
            it.postDetailRecyclerViewViewPostDetailFragment.onWindowVisibilityChanged(View.GONE)
            it.root.viewTreeObserver.removeOnPreDrawListener(searchPreDraw)
        }
        host?.let { if (!it.isChangingConfigurations) it.stopTextToSpeech() }
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        val post = post ?: return
        val rows = mCommentsAdapter ?: return
        if (vm.getSingleCommentId() != null) return
        val visible = rows.visibleComments
        comments = visible
        postDetailCommentsCacheManager.saveCache(
            post, visible, children, vm.getSortType(), currentCommentPosition(), vm.getRecoveryAttemptedIds(), vm.getLateRecoveries()
        )
    }

    private fun currentCommentPosition(): Int {
        val rows = mCommentsAdapter ?: return commentScrollPosition
        val manager = commentsList?.layoutManager as? LinearLayoutManager ?: return commentScrollPosition
        val first = manager.findFirstVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION) return commentScrollPosition
        return concat?.getLocalPosition(rows, first) ?: commentScrollPosition
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::viewPostDetailFragmentViewModel.isInitialized) sortType = vm.getSortType()
        outState.putLong(FRAGMENT_ID_STATE, viewPostDetailFragmentId)
        outState.putString(EXTRA_MESSAGE_FULLNAME, mMessageFullname?.takeIf { it.length <= 256 })
        outState.putString(SORT_STATE, sortType?.name)
        outState.putInt(SCROLL_POSITION_STATE, currentCommentPosition())

        // ViewPager2 retains state for evicted pages. Only snapshot the selected page.
        val pager = host?.mViewPager2
        if (pager != null && (pager.adapter?.itemCount ?: 0) > 1 && pager.currentItem != postListPosition) return
        boundedThreadSnapshot()?.let { outState.putBundle(THREAD_STATE, it) }
    }

    private fun boundedThreadSnapshot(): Bundle? {
        val rows = comments ?: return null
        val ids = children
        if (rows.size !in 1..MAX_COMMENT_NODES || (ids?.size ?: 0) > MAX_CHILD_IDS) return null
        // Comment parcels its descendants recursively, including replies also present as flat rows.
        var remaining = MAX_COMMENT_NODES
        var textBudget = MAX_THREAD_BYTES / 2
        fun fits(row: Comment): Boolean {
            if (--remaining < 0 || row.children.size > remaining || row.isLoadingMoreChildren) return false
            textBudget -= row.commentMarkdown.orEmpty().length + row.commentRawText.orEmpty().length
            if (textBudget < 0) return false
            if ((row.moreChildrenIds?.size ?: 0) > MAX_CHILD_IDS || !row.mediaMetadataMap.isNullOrEmpty()) return false
            return row.children.all { fits(it) }
        }
        val parcel = Parcel.obtain()
        return try {
            if (!rows.all { fits(it) }) return null
            val snapshot = Bundle().apply {
                putParcelableArrayList(COMMENTS_STATE, rows)
                putStringArrayList(CHILDREN_STATE, ids)
            }
            parcel.writeBundle(snapshot)
            if (parcel.dataSize() > MAX_THREAD_BYTES) return null
            // Keep a frozen copy so edits after onSaveInstanceState cannot grow the payload.
            parcel.setDataPosition(0)
            parcel.readBundle(Comment::class.java.classLoader)
        } catch (_: RuntimeException) {
            null
        } finally {
            parcel.recycle()
        }
    }

    override fun onDestroyView() {
        val views = binding
        val list = commentsList
        binding = null
        EventBus.getDefault().let { if (it.isRegistered(this)) it.unregister(this) }
        warning?.dismiss()
        warning = null
        deleteDialog?.dismiss()
        deleteDialog = null
        list?.removeCallbacks(resumeCaptureRunnable)
        widthListener?.let { list?.removeOnLayoutChangeListener(it) }
        widthListener = null
        list?.setOnTouchListener(null)
        touchHelper?.attachToRecyclerView(null, 1f)
        touchHelper = null
        painter = null
        shouldSwipeBack = false
        searchPosition = RecyclerView.NO_POSITION
        views?.let {
            it.root.viewTreeObserver.removeOnPreDrawListener(searchPreDraw)
            ViewCompat.setOnApplyWindowInsetsListener(it.root, null)
            it.swipeRefreshLayoutViewPostDetailFragment.setOnRefreshListener(null)
            Glide.with(it.root.context.applicationContext).clear(it.fetchPostInfoImageViewViewPostDetailFragment)
            it.postDetailRecyclerViewViewPostDetailFragment.apply {
                addOnWindowFocusChangedListener(null)
                clearOnScrollListeners()
                adapter = null
                cacheManager = null
            }
        }
        commentsPane?.apply {
            clearOnScrollListeners()
            adapter = null
        }
        commentsPane = null
        mPostAdapter = null
        mCommentsAdapter = null
        concat = null
        options = null
        awaitingRecovery = false
        super.onDestroyView()
    }
}
