package ml.docilealligator.infinityforreddit.fragments

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.ActivityToolbarInterface
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.adapters.CommentsListingRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.comment.AnonymousSavedComments
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.comment.CommentViewModel
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.AdjustableTouchSlopItemTouchHelper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.customviews.SwipeActionPainter
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.FragmentCommentsListingBinding
import ml.docilealligator.infinityforreddit.events.ChangeAutoplayCommentGifEvent
import ml.docilealligator.infinityforreddit.events.ChangeEnableCommentSwipeActionSwitchEvent
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionLevelsEvent
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionThresholdEvent
import ml.docilealligator.infinityforreddit.events.ChangeVibrateWhenActionTriggeredEvent
import ml.docilealligator.infinityforreddit.moderation.CommentModerationActionHandler
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.resume.ScrollAnchor
import ml.docilealligator.infinityforreddit.state.NetworkState
import ml.docilealligator.infinityforreddit.thing.ReplyNotificationsToggle
import ml.docilealligator.infinityforreddit.thing.SaveThing
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.SwipeActionPreferences
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.booleanLiveData
import ml.docilealligator.infinityforreddit.utils.stringLiveData
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

internal fun parseFeedSort(type: String?, time: String?): SortType? {
    if (type == null) return null
    return try {
        SortType(SortType.Type.valueOf(type), time?.let(SortType.Time::valueOf))
    } catch (_: IllegalArgumentException) {
        null
    }
}

@Suppress("DEPRECATION")
class CommentsListingFragment : Fragment(), FragmentCommunicator, CommentModerationActionHandler {
    companion object {
        const val EXTRA_USERNAME = "EN"
        const val EXTRA_ARE_SAVED_COMMENTS = "EISC"
        const val EXTRA_ARE_LOCAL_SAVED_COMMENTS = "EIALSC"
        const val EXTRA_INITIAL_SORT_TYPE = "EIST"
        const val EXTRA_INITIAL_SORT_TIME = "EISTM"
        private const val RESUME_REVEAL_TIMEOUT_MS = 5000L
        private const val SORT_TYPE_STATE = "STS"
        private const val SORT_TIME_STATE = "STMS"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var customThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private var binding: FragmentCommentsListingBinding? = null
    private val recycler get() = binding?.recyclerViewCommentsListingFragment
    private val swipe get() = binding?.swipeRefreshLayoutViewCommentsListingFragment
    private val info get() = binding?.fetchCommentsInfoLinearLayoutCommentsListingFragment
    private var model: CommentViewModel? = null
    private var adapter: CommentsListingRecyclerViewAdapter? = null
    private var settings: List<Any?>? = null
    private var painter: SwipeActionPainter? = null
    private var touchHelper: AdjustableTouchSlopItemTouchHelper? = null
    private var sensitivity = 5f
    private var resumeFeedKey: String? = null
    private var pendingRestore: RecyclerView.AdapterDataObserver? = null
    private var sortType = SortType(SortType.Type.NEW)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ui = FragmentCommentsListingBinding.inflate(inflater, container, false)
        binding = ui
        return ui.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = activity as? BaseActivity ?: return
        val list = recycler ?: return
        (host.application as Infinity).appComponent.inject(this)
        applyTheme()
        if (host.isImmersiveInterfaceRespectForcedEdgeToEdge) {
            ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
                list.setPadding(0, 0, 0, Utils.getInsets(insets, false, host.isForcedImmersiveInterface).bottom)
                WindowInsetsCompat.CONSUMED
            }
        }
        setupSwipes(host, list)
        EventBus.getDefault().register(this)
        val args = arguments ?: return
        val username = args.getString(EXTRA_USERNAME) ?: return
        list.layoutManager = LinearLayoutManagerBugFixed(host)
        val initialSort = if (savedInstanceState == null) {
            parseFeedSort(args.getString(EXTRA_INITIAL_SORT_TYPE), args.getString(EXTRA_INITIAL_SORT_TIME))
        } else {
            parseFeedSort(savedInstanceState.getString(SORT_TYPE_STATE), savedInstanceState.getString(SORT_TIME_STATE))
        }
        sortType = initialSort ?: savedSort()
        (host as? ActivityToolbarInterface)?.displaySortType()
        val current = createAdapter(host, username)
        adapter = current
        list.adapter = current
        resumeFeedKey = if (ResumeState.isEnabled(host)) buildResumeFeedKey(host, username, args) else null
        if (savedInstanceState == null && resumeFeedKey != null) {
            val resume = FeedResumeState()
            resume.read(args)
            if (resume.feedKey == resumeFeedKey) restoreAnchorWhenLoaded(list, current, resume)
        }
        FeedResumeState.clearFrom(args)
        if (host is RecyclerViewContentScrollingInterface) {
            list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dy > 0) host.contentScrollDown() else if (dy < 0) host.contentScrollUp()
                }
            })
        }
        val anonymous = host.accountName == Account.ANONYMOUS_ACCOUNT
        val factory = CommentViewModel.Factory(
            mExecutor, host.mHandler, if (anonymous) mRetrofit else mOauthRetrofit,
            if (anonymous) null else host.accessToken, host.accountName, username, sortType,
            args.getBoolean(EXTRA_ARE_SAVED_COMMENTS), args.getBoolean(EXTRA_ARE_LOCAL_SAVED_COMMENTS),
            mRedditDataRoomDatabase,
        )
        val vm = ViewModelProvider(this, factory)[CommentViewModel::class.java]
        model = vm
        vm.comments.observe(viewLifecycleOwner) { adapter?.submitList(it) }
        vm.hasComment().observe(viewLifecycleOwner) {
            swipe?.isRefreshing = false
            if (it) info?.visibility = View.GONE else {
                info?.setOnClickListener(null)
                showErrorView(R.string.no_comments)
            }
        }
        vm.initialLoadingState.observe(viewLifecycleOwner) {
            when (it.status) {
                NetworkState.Status.SUCCESS -> swipe?.isRefreshing = false
                NetworkState.Status.FAILED -> {
                    info?.setOnClickListener { refresh() }
                    showErrorView(R.string.load_comments_failed)
                }
                else -> swipe?.isRefreshing = true
            }
        }
        vm.paginationNetworkState.observe(viewLifecycleOwner) { adapter?.setNetworkState(it) }
        vm.commentModerationEventLiveData.observe(viewLifecycleOwner) {
            adapter?.updateModdedStatus(it.position)
            toast(it.toastMessageResId)
        }
        swipe?.setOnRefreshListener(vm::refresh)
        observeAdapterSettings()
    }

    private fun setupSwipes(host: BaseActivity, list: RecyclerView) {
        val actions = SwipeActionPainter(host, customThemeWrapper, true)
        painter = actions
        actions.vibrateWhenActionTriggered = mSharedPreferences.getBoolean(Prefs.VIBRATE_WHEN_ACTION_TRIGGERED, true)
        configureSwipeActionLevels()
        val callback = FeedSwipeCallback(actions, { it is CommentsListingRecyclerViewAdapter.CommentBaseViewHolder }) {
            holder, action -> adapter?.onItemSwipe(holder, action)
        }
        list.setOnTouchListener { _, event ->
            callback.shouldSwipeBack = event.action == MotionEvent.ACTION_CANCEL || event.action == MotionEvent.ACTION_UP
            false
        }
        val helper = AdjustableTouchSlopItemTouchHelper(callback)
        touchHelper = helper
        sensitivity = Prefs.getFloat(mSharedPreferences, Prefs.SWIPE_ACTION_SENSITIVITY_IN_COMMENTS, "5")
        if (SwipeActionPreferences.commentSwipeEnabled(mSharedPreferences)) helper.attachToRecyclerView(list, sensitivity)
        mSharedPreferences.stringLiveData(Prefs.SWIPE_ACTION_SENSITIVITY_IN_COMMENTS, "5")
            .observe(viewLifecycleOwner) {
                val next = it.toFloatOrNull() ?: return@observe
                if (next == sensitivity) return@observe
                sensitivity = next
                if (SwipeActionPreferences.commentSwipeEnabled(mSharedPreferences)) {
                    helper.attachToRecyclerView(null, sensitivity)
                    helper.attachToRecyclerView(list, sensitivity)
                }
            }
    }

    private fun observeAdapterSettings() {
        for (key in arrayOf(
            Prefs.SHOW_ELAPSED_TIME_KEY, Prefs.SHOW_COMMENT_DIVIDER, Prefs.SHOW_COMMENT_TOP_PADDING,
            Prefs.SHOW_ABSOLUTE_NUMBER_OF_VOTES, Prefs.VOTE_BUTTONS_ON_THE_RIGHT_KEY, Prefs.DISABLE_IMAGE_PREVIEW,
        )) {
            mSharedPreferences.booleanLiveData(key, false).observe(viewLifecycleOwner) { rebuildAdapterIfSettingsChanged() }
        }
        for (key in arrayOf(Prefs.TIME_FORMAT_KEY, Prefs.EMBEDDED_MEDIA_TYPE, Prefs.DATA_SAVING_MODE, Prefs.POST_FEED_MAX_RESOLUTION)) {
            mSharedPreferences.stringLiveData(key, "").observe(viewLifecycleOwner) { rebuildAdapterIfSettingsChanged() }
        }
    }

    private fun createAdapter(host: BaseActivity, username: String): CommentsListingRecyclerViewAdapter {
        settings = adapterSettings()
        return CommentsListingRecyclerViewAdapter(
            host, this, mOauthRetrofit, customThemeWrapper, resources.configuration.locale, mSharedPreferences,
            host.accessToken, host.accountName, username,
        ) { model?.retryLoadingMore() }
    }

    private fun adapterSettings() = with(mSharedPreferences) {
        listOf(
            getBoolean(Prefs.SHOW_ELAPSED_TIME_KEY, false),
            getBoolean(Prefs.SHOW_COMMENT_DIVIDER, false),
            getBoolean(Prefs.SHOW_COMMENT_TOP_PADDING, false),
            getBoolean(Prefs.SHOW_ABSOLUTE_NUMBER_OF_VOTES, true),
            getBoolean(Prefs.VOTE_BUTTONS_ON_THE_RIGHT_KEY, false),
            getBoolean(Prefs.DISABLE_IMAGE_PREVIEW, false),
            getString(Prefs.TIME_FORMAT_KEY, Prefs.TIME_FORMAT_DEFAULT_VALUE),
            Prefs.getInt(this, Prefs.EMBEDDED_MEDIA_TYPE, "15"),
            getString(Prefs.DATA_SAVING_MODE, Prefs.DATA_SAVING_MODE_OFF),
            Prefs.getInt(this, Prefs.POST_FEED_MAX_RESOLUTION, "5000000"),
        )
    }

    private fun rebuildAdapterIfSettingsChanged() {
        val old = adapter ?: return
        if (adapterSettings() == settings) return
        val host = activity as? BaseActivity ?: return
        val username = arguments?.getString(EXTRA_USERNAME) ?: return
        cancelRestore()
        val next = createAdapter(host, username)
        adapter = next
        next.setNetworkState(model?.paginationNetworkState?.value)
        next.submitList(old.currentList)
        refreshAdapter()
    }

    override fun onResume() {
        super.onResume()
        adapter?.setCanStartActivity(true)
    }

    override fun onDestroyView() {
        val bus = EventBus.getDefault()
        if (bus.isRegistered(this)) bus.unregister(this)
        cancelRestore()
        touchHelper?.attachToRecyclerView(null, sensitivity)
        touchHelper = null
        painter = null
        swipe?.setOnRefreshListener(null)
        view?.let { ViewCompat.setOnApplyWindowInsetsListener(it, null) }
        recycler?.run {
            clearOnScrollListeners()
            setOnTouchListener(null)
            adapter = null
            layoutManager = null
        }
        adapter = null
        binding = null
        super.onDestroyView()
    }

    private fun savedSort(): SortType {
        val type = mSortTypeSharedPreferences.getString(Prefs.SORT_TYPE_USER_COMMENT, null)?.uppercase(Locale.US)
        val time = if (type == SortType.Type.TOP.name || type == SortType.Type.CONTROVERSIAL.name) {
            mSortTypeSharedPreferences.getString(Prefs.SORT_TIME_USER_COMMENT, SortType.Time.ALL.name)?.uppercase(Locale.US)
        } else null
        return parseFeedSort(type, time) ?: SortType(SortType.Type.NEW)
    }

    fun getSortType() = sortType

    fun changeSortType(sortType: SortType) {
        model?.changeSortType(sortType)
        this.sortType = sortType
        cancelRestore()
        val host = activity as? BaseActivity ?: return
        val args = arguments ?: return
        val username = args.getString(EXTRA_USERNAME) ?: return
        if (resumeFeedKey != null) resumeFeedKey = buildResumeFeedKey(host, username, args)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SORT_TYPE_STATE, sortType.type.name)
        sortType.time?.let { outState.putString(SORT_TIME_STATE, it.name) }
    }

    private fun configureSwipeActionLevels(threshold: Float = SwipeActionPreferences.threshold(mSharedPreferences)) {
        painter?.levels?.configure(
            SwipeActionPreferences.commentLeftLevels(mSharedPreferences),
            SwipeActionPreferences.commentRightLevels(mSharedPreferences), threshold,
        )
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
    fun onChangeEnableCommentSwipeActionSwitchEvent(event: ChangeEnableCommentSwipeActionSwitchEvent) {
        touchHelper?.attachToRecyclerView(if (event.enableSwipeAction) recycler else null, sensitivity)
    }

    override fun refresh() {
        cancelRestore()
        info?.visibility = View.GONE
        model?.refresh()
        adapter?.setNetworkState(null)
    }

    fun filterSaved(query: String?) {
        model?.search(query)
    }

    fun onSavedThingChanged() {
        model?.invalidateInMemorySavedSearchCache()
    }

    override fun applyTheme() {
        val ui = binding ?: return
        swipe?.setProgressBackgroundColorSchemeColor(customThemeWrapper.circularProgressBarBackground)
        swipe?.setColorSchemeColors(customThemeWrapper.colorAccent)
        val label = ui.fetchCommentsInfoTextViewCommentsListingFragment
        label.setTextColor(customThemeWrapper.secondaryTextColor)
        (activity as? BaseActivity)?.typeface?.let { label.typeface = it }
    }

    private fun showErrorView(message: Int) {
        swipe?.isRefreshing = false
        info?.visibility = View.VISIBLE
        binding?.fetchCommentsInfoTextViewCommentsListingFragment?.setText(message)
    }

    fun goBackToTop() {
        (recycler?.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(0, 0)
    }

    private fun buildResumeFeedKey(host: BaseActivity, username: String, args: Bundle) = buildString {
        append(host.accountName).append(".comments.").append(username)
        if (args.getBoolean(EXTRA_ARE_SAVED_COMMENTS)) {
            append(if (args.getBoolean(EXTRA_ARE_LOCAL_SAVED_COMMENTS)) ".localsaved" else ".saved")
        }
        append('.').append(sortType.type.name)
        sortType.time?.let { append('.').append(it.name) }
    }

    private fun cancelRestore() {
        val observer = pendingRestore ?: return
        pendingRestore = null
        adapter?.unregisterAdapterDataObserver(observer)
        recycler?.visibility = View.VISIBLE
    }

    private fun restoreAnchorWhenLoaded(list: RecyclerView, current: CommentsListingRecyclerViewAdapter, resume: FeedResumeState) {
        val position = resume.anchorPosition
        if (position < 0) return
        if (current.itemCount > position) {
            ScrollAnchor.applyHidden(list, position, resume.anchorOffset)
            return
        }
        ScrollAnchor.hideUntilRestored(list, RESUME_REVEAL_TIMEOUT_MS) {
            if (adapter === current) cancelRestore()
        }
        val observer = object : RecyclerView.AdapterDataObserver() {
            private var lastCount = -1
            override fun onChanged() = onListGrew()
            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = onListGrew()

            private fun onListGrew() {
                val count = current.itemCount
                when {
                    count > position -> {
                        pendingRestore = null
                        current.unregisterAdapterDataObserver(this)
                        ScrollAnchor.applyHidden(list, position, resume.anchorOffset)
                    }
                    count == 0 || count <= lastCount || count >= resume.expectedCount -> cancelRestore()
                    else -> {
                        // Binding the last loaded row asks Paging for the next page.
                        lastCount = count
                        list.scrollToPosition(count - 1)
                    }
                }
            }
        }
        pendingRestore = observer
        current.registerAdapterDataObserver(observer)
    }

    fun captureResumeState(out: Bundle): Boolean {
        val key = resumeFeedKey ?: return false
        val list = recycler ?: return false
        val count = adapter?.itemCount ?: return false
        return FeedResumeState.capture(out, key, ScrollAnchor.captureTopmost(list), null, count)
    }

    fun editComment(comment: Comment, position: Int) {
        adapter?.editComment(comment, position)
    }

    fun editComment(commentMarkdown: String, position: Int) {
        adapter?.editComment(commentMarkdown, position)
    }

    private fun toast(message: Int) {
        context?.let { Toast.makeText(it, message, Toast.LENGTH_SHORT).show() }
    }

    fun toggleReplyNotifications(comment: Comment, position: Int) {
        val host = activity as? BaseActivity ?: return
        val current = adapter ?: return
        ReplyNotificationsToggle.toggleEnableNotification(
            host.mHandler, mOauthRetrofit, host.accessToken, comment, object : ReplyNotificationsToggle.SendNotificationListener {
                override fun onSuccess() {
                    if (adapter !== current) return
                    toast(if (comment.isSendReplies) R.string.reply_notifications_disabled else R.string.reply_notifications_enabled)
                    if (current.currentList?.getOrNull(position)?.fullName == comment.fullName) {
                        current.toggleReplyNotifications(position)
                    }
                }

                override fun onError() {
                    if (adapter === current) toast(R.string.toggle_reply_notifications_failed)
                }
            },
        )
    }

    fun toggleSaveComment(comment: Comment, position: Int) {
        val host = activity as? BaseActivity ?: return
        val current = adapter ?: return
        val saving = !comment.isSaved
        fun complete(success: Boolean) {
            if (adapter !== current) return
            toast(when {
                saving && success -> R.string.comment_saved_success
                saving -> R.string.comment_saved_failed
                success -> R.string.comment_unsaved_success
                else -> R.string.comment_unsaved_failed
            })
            if (current.currentList?.getOrNull(position)?.fullName == comment.fullName) {
                current.toggleSaveComment(comment, position)
            }
        }
        if (host.accountName == Account.ANONYMOUS_ACCOUNT) {
            AnonymousSavedComments.toggle(mRedditDataRoomDatabase, host.accountName, comment)
            complete(true)
            return
        }
        val listener = object : SaveThing.SaveThingListener {
            override fun success() {
                comment.isSaved = saving
                complete(true)
            }

            override fun failed() = complete(false)
        }
        if (saving) SaveThing.saveThing(mOauthRetrofit, host.accessToken, comment.fullName, listener)
        else SaveThing.unsaveThing(mOauthRetrofit, host.accessToken, comment.fullName, listener)
    }

    @Subscribe
    fun onChangeNetworkStatusEvent(event: ChangeNetworkStatusEvent) {
        if (mSharedPreferences.getString(Prefs.DATA_SAVING_MODE, null) == Prefs.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA &&
            adapter?.setDataSavingMode(event.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR) == true
        ) refreshAdapter()
    }

    @Subscribe
    fun onChangeAutoplayCommentGifEvent(event: ChangeAutoplayCommentGifEvent) {
        adapter?.setAutoplayCommentGif(event.autoplayCommentGif)
        refreshAdapter()
    }

    private fun refreshAdapter() {
        val list = recycler ?: return
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        val position = manager.findFirstVisibleItemPosition()
        list.adapter = null
        list.layoutManager = null
        list.adapter = adapter
        list.layoutManager = manager
        if (position > 0) list.scrollToPosition(position)
    }

    override fun approveComment(comment: Comment, position: Int) {
        model?.approveComment(comment, position)
    }

    override fun removeComment(comment: Comment, position: Int, isSpam: Boolean) {
        model?.removeComment(comment, position, isSpam)
    }

    override fun toggleLock(comment: Comment, position: Int) {
        model?.toggleLock(comment, position)
    }

    override fun toggleMod(comment: Comment, position: Int) {
        model?.toggleMod(comment, position)
    }
}
