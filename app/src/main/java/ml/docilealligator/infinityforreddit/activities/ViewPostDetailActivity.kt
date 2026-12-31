package ml.docilealligator.infinityforreddit.activities

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.ImageButton
import android.widget.Toast
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.github.piasy.biv.BigImageViewer
import com.github.piasy.biv.loader.glide.GlideImageLoader
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.snackbar.Snackbar
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executor
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import javax.inject.Inject
import javax.inject.Named
import kotlinx.parcelize.Parcelize
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountManagement
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityViewPostDetailBinding
import ml.docilealligator.infinityforreddit.events.NeedForPostListFromPostFragmentEvent
import ml.docilealligator.infinityforreddit.events.PostPositionUpdateEventToPostList
import ml.docilealligator.infinityforreddit.events.ProvidePostListToViewPostDetailActivityEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.MorePostsInfoFragment
import ml.docilealligator.infinityforreddit.fragments.ViewPostDetailFragmentNew
import ml.docilealligator.infinityforreddit.network.ImageOkHttpClient
import ml.docilealligator.infinityforreddit.post.LoadingMorePostsStatus
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.ViewPostDetailActivityViewModel
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class ViewPostDetailActivity : BaseActivity(),
    SortTypeSelectionCallback, ActivityToolbarInterface, ResumeLaunchExtras {

    companion object {
        const val EXTRA_POST_DATA = "EPD"
        const val EXTRA_POST_ID = "EPI"
        const val EXTRA_POST_LIST_POSITION = "EPLP"
        private const val STATE_APP_BAR_COLLAPSED = "ABCS"
        const val EXTRA_SINGLE_COMMENT_ID = "ESCI"
        const val EXTRA_CONTEXT_NUMBER = "ECN"
        const val EXTRA_MESSAGE_FULLNAME = "ENI"
        const val EXTRA_NEW_ACCOUNT_NAME = "ENAN"
        const val EXTRA_POST_FRAGMENT_ID = "EPFI"
        const val EXTRA_IS_NSFW_SUBREDDIT = "EINS"
        const val EDIT_COMMENT_REQUEST_CODE = 3
        private const val MORE_PAGE_ID = Long.MAX_VALUE
        private const val COMPRESS_POSTS_AT = 128 * 1024
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("post_details") lateinit var mPostDetailsSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor
    @Inject lateinit var mLoader: UserProfileImagesBatchLoader

    lateinit var viewPostDetailActivityViewModel: ViewPostDetailActivityViewModel
    var isNsfwSubreddit = false
        private set

    private lateinit var binding: ActivityViewPostDetailBinding
    private val pager get() = binding.viewPager2ViewPostDetailActivity
    private val toolbar get() = binding.toolbarViewPostDetailActivity
    private val appBar get() = binding.appbarLayoutViewPostDetailActivity
    private val fab get() = binding.fabViewPostDetailActivity
    private val searchPanel get() = binding.searchPanelMaterialCardViewViewPostDetailActivity
    private val searchInput get() = binding.searchTextInputEditTextViewPostDetailActivity
    private val currentFragment: ViewPostDetailFragmentNew?
        get() = if (::binding.isInitialized) {
            supportFragmentManager.findFragmentByTag("f${pager.currentItem}") as? ViewPostDetailFragmentNew
        } else null

    // The feed supplies this once. Keep its filters and sort together for subsequent pages.
    @Parcelize
    internal data class Feed(
        val postType: Int,
        val subredditName: String?,
        val concatenatedSubredditNames: String?,
        val username: String?,
        val userWhere: String?,
        val multiPath: String?,
        val query: String?,
        val trendingSource: String?,
        val readPostType: Int,
        val postFilter: PostFilter?,
        val mediaOnly: Boolean,
        val sortType: SortType.Type?,
        val sortTime: SortType.Time?,
    ) : Parcelable

    private var feed: Feed? = null
    private var readPostsList: ReadPostsListInterface? = null
    private var newAccountName: String? = null
    private var loadingStatus = LoadingMorePostsStatus.NOT_LOADING
    private var resumeLoading = false
    private var changePageAfterLoad = false
    private var postFragmentId = -1L
    private var postListPosition = -1
    private var resumeCommentState: Bundle? = null
    private var appBarCollapsed = false
    private var swipedToAnotherPost = false
    private var pagerScrollState = ViewPager2.SCROLL_STATE_IDLE
    private var volumeKeysNavigateComments = false
    private var hideFab = false

    private val offsetListener = object : AppBarStateChangeListener() {
        override fun onStateChanged(appBarLayout: AppBarLayout, state: State) {
            when (state) {
                State.EXPANDED -> appBarCollapsed = false
                State.COLLAPSED -> appBarCollapsed = true
                State.IDLE -> Unit
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)

        // A standalone task needs an opaque background so Recents can snapshot the task below.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isTaskRoot) {
            setTranslucent(false)
            window.setBackgroundDrawable(ColorDrawable(mCustomThemeWrapper.backgroundColor or Color.BLACK))
        }
        BigImageViewer.initialize(GlideImageLoader.with(applicationContext, ImageOkHttpClient.get(applicationContext)))
        binding = ActivityViewPostDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        appBar.addOnOffsetChangedListener(offsetListener)
        trackAppBarOffsetForResume(appBar)
        claimResumeState()
        applyCustomTheme()
        configureInsets()

        val swipe = mSharedPreferences.getBoolean(SharedPreferencesUtils.SWIPE_BETWEEN_POSTS, false)
        if (swipe) {
            mViewPager2 = pager
        } else {
            attachSliderPanelIfApplicable()
            pager.isUserInputEnabled = false
        }
        postFragmentId = intent.getLongExtra(EXTRA_POST_FRAGMENT_ID, -1L)
        postListPosition = intent.getIntExtra(EXTRA_POST_LIST_POSITION, -1)
        isNsfwSubreddit = intent.getBooleanExtra(EXTRA_IS_NSFW_SUBREDDIT, false)
        volumeKeysNavigateComments = mSharedPreferences.getBoolean(SharedPreferencesUtils.VOLUME_KEYS_NAVIGATE_COMMENTS, false)
        configureControls()

        viewPostDetailActivityViewModel = ViewModelProvider(
            this, ViewPostDetailActivityViewModel.provideFactory(
                mRetrofit, mOauthRetrofit, mRedditDataRoomDatabase, accessToken, mLoader
            )
        )[ViewPostDetailActivityViewModel::class.java]
        restoreDetailState(savedInstanceState)
        EventBus.getDefault().register(this)
        if (swipe && viewPostDetailActivityViewModel.posts == null && postFragmentId > 0) {
            EventBus.getDefault().post(NeedForPostListFromPostFragmentEvent(postFragmentId))
        }
        val adapter = SectionsPagerAdapter()
        pager.adapter = adapter
        var displayedCount = viewPostDetailActivityViewModel.posts?.size ?: 0
        viewPostDetailActivityViewModel.loadMorePostsState.observe(this) { state ->
            val posts = viewPostDetailActivityViewModel.posts ?: return@observe
            // A fresh ViewModel starts idle after process death. Keep the restored terminal status.
            if (state.status != LoadingMorePostsStatus.NOT_LOADING) loadingStatus = state.status
            val more = supportFragmentManager.findFragmentByTag("f$MORE_PAGE_ID") as? MorePostsInfoFragment
            more?.setStatus(loadingStatus)
            // LiveData can replay an already displayed page after rotation.
            if (posts.size > displayedCount) {
                adapter.notifyItemRangeInserted(displayedCount, posts.size - displayedCount)
                displayedCount = posts.size
                if (state.changePage) pager.setCurrentItem(posts.lastIndex, false)
            }
        }
        checkAccountAndBind(savedInstanceState == null)
    }

    private fun restoreDetailState(state: Bundle?) {
        val model = viewPostDetailActivityViewModel
        if (state == null) {
            model.post = IntentCompat.getParcelableExtra(intent, EXTRA_POST_DATA, Post::class.java)
            newAccountName = intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME)
            return
        }
        if (model.post == null) model.post = BundleCompat.getParcelable(state, "post", Post::class.java)
        val restoringPosts = model.posts == null
        if (restoringPosts) model.posts = restorePosts(state)
        feed = BundleCompat.getParcelable(state, "feed", Feed::class.java)
        newAccountName = state.getString(EXTRA_NEW_ACCOUNT_NAME)
        loadingStatus = state.getInt("loadingStatus", LoadingMorePostsStatus.NOT_LOADING)
        // Rotation keeps the ViewModel and its request. A new process needs to restart it.
        resumeLoading = restoringPosts && loadingStatus == LoadingMorePostsStatus.LOADING
        changePageAfterLoad = state.getBoolean("changePageAfterLoad")
        swipedToAnotherPost = state.getBoolean("swiped")
        appBarCollapsed = state.getBoolean(STATE_APP_BAR_COLLAPSED)
        if (appBarCollapsed) appBar.setExpanded(false, false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_APP_BAR_COLLAPSED, appBarCollapsed)
        outState.putBoolean("swiped", swipedToAnotherPost)
        outState.putString(EXTRA_NEW_ACCOUNT_NAME, newAccountName)
        outState.putParcelable("feed", feed)
        outState.putInt("loadingStatus", loadingStatus)
        outState.putBoolean("changePageAfterLoad", changePageAfterLoad)
        outState.putParcelable("post", viewPostDetailActivityViewModel.post)
        viewPostDetailActivityViewModel.posts?.let { savePosts(outState, it) }
    }

    // Long feeds contain repeated image URLs and several copies of post text. Compress large
    // snapshots to reduce Binder pressure without dropping pages. These bytes are only valid
    // within Android's transient instance state, never in the persistent resume record.
    private fun savePosts(state: Bundle, posts: ArrayList<Post>) {
        val parcel = Parcel.obtain()
        try {
            parcel.writeTypedList(posts)
            if (parcel.dataSize() < COMPRESS_POSTS_AT) {
                state.putParcelableArrayList("posts", posts)
                return
            }
            val compressed = ByteArrayOutputStream()
            val deflater = Deflater(Deflater.BEST_SPEED)
            try {
                DeflaterOutputStream(compressed, deflater).use { it.write(parcel.marshall()) }
            } finally {
                deflater.end()
            }
            state.putByteArray("compressedPosts", compressed.toByteArray())
        } finally {
            parcel.recycle()
        }
    }

    private fun restorePosts(state: Bundle): ArrayList<Post>? {
        val compressed = state.getByteArray("compressedPosts")
            ?: return BundleCompat.getParcelableArrayList(state, "posts", Post::class.java)
        val parcel = Parcel.obtain()
        return try {
            val bytes = InflaterInputStream(compressed.inputStream()).use { it.readBytes() }
            parcel.unmarshall(bytes, 0, bytes.size)
            parcel.setDataPosition(0)
            parcel.createTypedArrayList(Post.CREATOR)
        } finally {
            parcel.recycle()
        }
    }

    private fun configureInsets() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(appBar)
        if (!isImmersiveInterfaceRespectForcedEdgeToEdge()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        }
        ViewGroupCompat.installCompatInsetsDispatch(binding.root)
        val margin = Utils.convertDpToPixel(16f, this).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
            setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
            pager.setPadding(bars.left, 0, bars.right, 0)
            searchPanel.setContentPadding(0, 0, 0, bars.bottom)
            setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, margin + bars.right, margin + bars.bottom)
            insets
        }
    }

    private fun configureControls() {
        toolbar.title = ""
        setSupportActionBar(toolbar)
        setToolbarGoToTop(toolbar)
        toolbar.doOnLayout {
            toolbar.children.filterIsInstance<ImageButton>().firstOrNull()?.setOnLongClickListener {
                startActivity(Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_GO_HOME, true)
                })
                true
            }
        }
        hideFab = mPostDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_FAB_IN_POST_DETAILS, false)
        if (hideFab) fab.visibility = View.GONE
        fab.setOnClickListener { scrollToNextParentComment() }
        fab.setOnLongClickListener { scrollToPreviousParentComment() }
        if (accountName == Account.ANONYMOUS_ACCOUNT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            searchInput.imeOptions = searchInput.imeOptions or EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        fab.bindRequiredData(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else null,
            mPostDetailsSharedPreferences, resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        )
        fab.doOnLayout { fab.setCoordinates() }
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (javaClass.name != event.excludeActivityClassName) finish()
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.collapsingToolbarLayoutViewPostDetailActivity
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbar)
        applyAppBarScrollFlagsIfApplicable(collapsing)
        applyFABTheme(fab)
        searchPanel.backgroundTintList = ColorStateList.valueOf(mCustomThemeWrapper.colorPrimary)
        val color = mCustomThemeWrapper.toolbarPrimaryTextAndIconColor
        val layout = binding.searchTextInputLayoutViewPostDetailActivity
        layout.boxStrokeColor = color
        layout.defaultHintTextColor = ColorStateList.valueOf(color)
        searchInput.setTextColor(color)
        binding.previousResultImageViewViewPostDetailActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        binding.nextResultImageViewViewPostDetailActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        binding.closeSearchPanelImageViewViewPostDetailActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        typeface?.let {
            layout.typeface = it
            searchInput.typeface = it
        }
    }

    private fun checkAccountAndBind(firstLaunch: Boolean) {
        val name = newAccountName
        if (name == null || (accountName != Account.ANONYMOUS_ACCOUNT && name == accountName)) {
            bindView(firstLaunch)
            return
        }
        AccountManagement.switchAccount(mRedditDataRoomDatabase, mCurrentAccountSharedPreferences, mExecutor, mHandler, name) {
            if (isFinishing || isDestroyed) return@switchAccount
            EventBus.getDefault().post(SwitchAccountEvent(javaClass.name))
            Toast.makeText(this, R.string.account_switched, Toast.LENGTH_SHORT).show()
            newAccountName = null
            accessToken = it.accessToken
            accountName = it.accountName
            bindView(firstLaunch)
        }
    }

    private fun bindView(firstLaunch: Boolean) {
        if (firstLaunch) pager.setCurrentItem(postListPosition.coerceAtLeast(0), false)
        pager.registerOnPageChangeCallback(pageCallback)
        if (resumeLoading) fetchMorePosts(changePageAfterLoad)
        searchPanel.setOnClickListener(null)
        binding.nextResultImageViewViewPostDetailActivity.setOnClickListener { currentFragment?.let { searchComment(it, true) } }
        binding.previousResultImageViewViewPostDetailActivity.setOnClickListener { currentFragment?.let { searchComment(it, false) } }
        searchInput.setOnEditorActionListener { _, actionId, event ->
            // Consume both halves of a hardware Enter but search only on key down.
            when {
                event == null && actionId != EditorInfo.IME_ACTION_SEARCH -> false
                event != null && event.keyCode != KeyEvent.KEYCODE_ENTER && event.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER -> false
                else -> {
                    if (event == null || event.action == KeyEvent.ACTION_DOWN) currentFragment?.let { searchComment(it, true) }
                    true
                }
            }
        }
        binding.closeSearchPanelImageViewViewPostDetailActivity.setOnClickListener {
            currentFragment?.resetSearchedPosition()
            searchPanel.visibility = View.GONE
        }
    }

    private val pageCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageScrollStateChanged(state: Int) {
            pagerScrollState = state
        }

        override fun onPageSelected(position: Int) {
            ResumeState.noteStateChanged(this@ViewPostDetailActivity)
            val posts = viewPostDetailActivityViewModel.posts
            if (posts != null && position > posts.size - 5) fetchMorePosts(false)
            val fragment = currentFragment
            if (fragment != null) {
                updateToolbar(fragment)
            } else if (position == posts?.size) {
                toolbar.title = ""
                toolbar.subtitle = null
            }

            // Ignore idle layout changes and NO_POSITION. The trailing page represents the last post.
            if (postFragmentId <= 0 || posts.isNullOrEmpty() || position < 0 ||
                pagerScrollState == ViewPager2.SCROLL_STATE_IDLE
            ) return
            val index = position.coerceAtMost(posts.lastIndex)
            if (index != postListPosition.coerceAtLeast(0)) swipedToAnotherPost = true
            if (swipedToAnotherPost) {
                EventBus.getDefault().postSticky(PostPositionUpdateEventToPostList(postFragmentId, index, posts[index].fullName))
            }
        }
    }

    fun displayToolbarSortAndTitle(fragment: ViewPostDetailFragmentNew) {
        if (fragment === currentFragment) updateToolbar(fragment)
    }

    private fun updateToolbar(fragment: ViewPostDetailFragmentNew) {
        toolbar.title = fragment.post?.subredditNamePrefixed ?: getString(R.string.comments)
        toolbar.subtitle = fragment.commentSortType?.fullName
    }

    fun showFab() {
        if (!hideFab) fab.show()
    }

    fun hideFab() {
        if (!hideFab) fab.hide()
    }

    fun showSnackBar(resId: Int) {
        Snackbar.make(binding.root, resId, Snackbar.LENGTH_SHORT).show()
    }

    fun scrollToNextParentComment() {
        currentFragment?.scrollToNextParentComment()
    }

    fun scrollToPreviousParentComment(): Boolean {
        val fragment = currentFragment ?: return false
        fragment.scrollToPreviousParentComment()
        return true
    }

    fun scrollToParentComment(position: Int, currentDepth: Int) {
        currentFragment?.scrollToParentComment(position, currentDepth)
    }

    fun recoverComment(comment: Comment?, position: Int) {
        currentFragment?.recoverComment(comment, position)
    }

    fun deleteComment(fullName: String, position: Int) {
        currentFragment?.deleteComment(fullName, position)
    }

    fun toggleReplyNotifications(comment: Comment, position: Int) {
        currentFragment?.toggleReplyNotifications(comment, position)
    }

    fun toggleSaveComment(comment: Comment, position: Int) {
        currentFragment?.toggleSaveComment(comment, position)
    }

    fun toggleSearchPanelVisibility(): Boolean {
        val closing = searchPanel.visibility != View.GONE
        searchPanel.visibility = if (closing) View.GONE else View.VISIBLE
        if (closing) searchInput.setText("")
        return closing
    }

    fun searchComment(fragment: ViewPostDetailFragmentNew, searchNextComment: Boolean) {
        val text = searchInput.text?.toString().orEmpty()
        if (text.isNotEmpty()) fragment.searchComment(text, searchNextComment)
    }

    fun fetchMorePosts(changePage: Boolean) {
        val source = feed ?: return
        if (loadingStatus == LoadingMorePostsStatus.NO_MORE_POSTS) return
        if (loadingStatus != LoadingMorePostsStatus.LOADING || resumeLoading) changePageAfterLoad = changePage
        resumeLoading = false
        viewPostDetailActivityViewModel.fetchMorePosts(
            accessToken, accountName, changePage, source.postType, source.subredditName,
            source.concatenatedSubredditNames, source.username, source.userWhere, source.multiPath,
            source.query, source.sortType, source.sortTime, source.postFilter, source.readPostType,
            readPostsList, source.mediaOnly
        )
    }

    fun updatePostFromEvent(post: Post, postListPosition: Int) = Unit

    @Subscribe
    fun onProvidePostListToViewPostDetailActivityEvent(event: ProvidePostListToViewPostDetailActivityEvent) {
        if (event.postFragmentId != postFragmentId || viewPostDetailActivityViewModel.posts != null) return
        viewPostDetailActivityViewModel.posts = event.posts
        feed = Feed(
            event.postType, event.subredditName, event.concatenatedSubredditNames, event.username,
            event.userWhere, event.multiPath, event.query, event.trendingSource, event.readPostType,
            event.postFilter, event.mediaOnly, event.sortType?.type, event.sortType?.time
        )
        readPostsList = event.readPostsList
        pager.adapter?.notifyDataSetChanged()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_post_detail_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_reset_fab_position_view_post_detail_activity -> fab.resetCoordinates()
            R.id.action_next_parent_comment_view_post_detail_activity -> scrollToNextParentComment()
            R.id.action_previous_parent_comment_view_post_detail_activity -> scrollToPreviousParentComment()
            R.id.action_other_discussions_view_post_detail_activity -> openOtherDiscussions()
            else -> return false
        }
        return true
    }

    private fun openOtherDiscussions() {
        val post = currentFragment?.post ?: viewPostDetailActivityViewModel.post
        when {
            post == null -> Toast.makeText(this, R.string.load_post_error, Toast.LENGTH_SHORT).show()
            post.postType == Post.TEXT_TYPE -> Toast.makeText(this, R.string.other_discussions_self_post, Toast.LENGTH_SHORT).show()
            else -> startActivity(Intent(this, FilteredPostsActivity::class.java).apply {
                putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.DUPLICATES)
                putExtra(FilteredPostsActivity.EXTRA_NAME, post.id)
            })
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (data == null || resultCode != Activity.RESULT_OK) return
        when (requestCode) {
            EDIT_COMMENT_REQUEST_CODE -> {
                val position = data.getIntExtra(EditCommentActivity.RETURN_EXTRA_EDITED_COMMENT_POSITION, -1)
                val edited = IntentCompat.getParcelableExtra(data, EditCommentActivity.RETURN_EXTRA_EDITED_COMMENT, Comment::class.java)
                if (edited != null) {
                    currentFragment?.editComment(edited, position)
                } else {
                    data.getStringExtra(EditCommentActivity.RETURN_EXTRA_EDITED_COMMENT_CONTENT)?.let {
                        currentFragment?.editComment(it, position)
                    }
                }
            }
            CommentActivity.WRITE_COMMENT_REQUEST_CODE -> {
                val comment = IntentCompat.getParcelableExtra(data, CommentActivity.RETURN_EXTRA_COMMENT_DATA_KEY, Comment::class.java)
                when {
                    comment == null -> Toast.makeText(this, R.string.send_comment_failed, Toast.LENGTH_SHORT).show()
                    comment.depth == 0 -> currentFragment?.addComment(comment)
                    else -> {
                        val parent = data.getStringExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY) ?: return
                        val index = data.getIntExtra(CommentActivity.EXTRA_PARENT_POSITION_KEY, -1)
                        if (index >= 0) currentFragment?.addChildComment(comment, parent, index)
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (volumeKeysNavigateComments) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    scrollToPreviousParentComment()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    scrollToNextParentComment()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun sortTypeSelected(sortType: SortType) {
        val fragment = currentFragment ?: return
        fragment.changeSortType(sortType)
        toolbar.subtitle = sortType.type.fullName
    }

    override fun onLongPress() {
        currentFragment?.goToTop()
    }

    override fun lockSwipeRightToGoBack() {
        mSliderPanel?.lock()
    }

    override fun unlockSwipeRightToGoBack() {
        mSliderPanel?.unlock()
    }

    fun loadAuthorIcons(comments: List<Comment>, loadIconListener: UserProfileImagesBatchLoader.LoadIconListener) {
        viewPostDetailActivityViewModel.loadAuthorImages(comments, loadIconListener)
    }

    override fun saveResumeState(out: Bundle) {
        if (currentFragment?.captureResumeState(out) == true) saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        if (!state.containsKey(ViewPostDetailFragmentNew.EXTRA_RESUME_COMMENT_FULLNAME) &&
            !state.containsKey(ViewPostDetailFragmentNew.EXTRA_RESUME_ABOVE_COMMENTS) &&
            !state.containsKey(ViewPostDetailFragmentNew.EXTRA_RESUME_GALLERY_PAGE)
        ) return
        resumeCommentState = state
        restoreResumeAppBarOffset(state, appBar, pager)
    }

    override fun resumeLaunchExtras(): Bundle? {
        val extras = intent.extras ?: return null
        val post = IntentCompat.getParcelableExtra(intent, EXTRA_POST_DATA, Post::class.java)
        // A replay can refetch the post by ID, but has no originating feed to index.
        extras.remove(EXTRA_POST_DATA)
        if (!extras.containsKey(EXTRA_POST_ID) && post != null) extras.putString(EXTRA_POST_ID, post.id)
        extras.remove(EXTRA_POST_LIST_POSITION)
        return extras.takeIf { it.containsKey(EXTRA_POST_ID) }
    }

    private inner class SectionsPagerAdapter : FragmentStateAdapter(this@ViewPostDetailActivity) {
        // The loading page moves when a batch arrives. Its old position becomes a real post.
        override fun getItemId(position: Int): Long =
            if (position == viewPostDetailActivityViewModel.posts?.size) MORE_PAGE_ID else position.toLong()

        override fun containsItem(itemId: Long): Boolean {
            val posts = viewPostDetailActivityViewModel.posts ?: return itemId == 0L
            return itemId == MORE_PAGE_ID || itemId in 0L until posts.size.toLong()
        }

        override fun createFragment(position: Int): Fragment {
            val model = viewPostDetailActivityViewModel
            val posts = model.posts
            val initial = posts == null || (postListPosition == position && model.post != null)
            if (posts != null && position >= posts.size) {
                return MorePostsInfoFragment().apply {
                    arguments = Bundle().apply { putInt(MorePostsInfoFragment.EXTRA_STATUS, loadingStatus) }
                }
            }
            val args = Bundle()
            if (posts == null && model.post == null) {
                args.putString(ViewPostDetailFragmentNew.EXTRA_POST_ID, intent.getStringExtra(EXTRA_POST_ID))
            } else {
                args.putInt(ViewPostDetailFragmentNew.EXTRA_POST_LIST_POSITION, if (posts == null) postListPosition else position)
            }
            if (initial) {
                args.putString(ViewPostDetailFragmentNew.EXTRA_SINGLE_COMMENT_ID, intent.getStringExtra(EXTRA_SINGLE_COMMENT_ID))
                args.putString(ViewPostDetailFragmentNew.EXTRA_CONTEXT_NUMBER, intent.getStringExtra(EXTRA_CONTEXT_NUMBER))
                args.putString(ViewPostDetailFragmentNew.EXTRA_MESSAGE_FULLNAME, intent.getStringExtra(EXTRA_MESSAGE_FULLNAME))
                resumeCommentState?.let(args::putAll)
                resumeCommentState = null
            }
            return ViewPostDetailFragmentNew().apply { arguments = args }
        }

        override fun getItemCount() = (viewPostDetailActivityViewModel.posts?.size ?: 0) + 1
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        pager.unregisterOnPageChangeCallback(pageCallback)
        appBar.removeOnOffsetChangedListener(offsetListener)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        mSliderPanel?.setOnPanelSlideListener(null)
        mSliderPanel = null
        mViewPager2 = null
        super.onDestroy()
        BigImageViewer.imageLoader().cancelAll()
    }
}
