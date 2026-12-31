package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FilteredThingFABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SearchPostSortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UserThingSortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityFilteredThingBinding
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.subreddit.SubredditViewModel
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class FilteredPostsActivity : BaseActivity(), SortTypeSelectionCallback, Restorable, ResumeLaunchExtras,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback, ActivityToolbarInterface,
    MarkPostAsReadInterface, FilteredThingFABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
    RecyclerViewContentScrollingInterface {

    companion object {
        const val EXTRA_NAME = "ESN"
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_TRENDING_SOURCE = "ETS"
        const val EXTRA_POST_TYPE_FILTER = "EPTF"
        const val EXTRA_CONSTRUCTED_POST_FILTER = "ECPF"
        const val EXTRA_CONSTRUCTED_POST_FILTER_JSON = "ECPFJ"
        const val EXTRA_CONTAIN_FLAIR = "ECF"
        const val EXTRA_POST_TYPE = "EPT"
        const val EXTRA_USER_WHERE = "EUW"
        private const val FRAGMENT_OUT_STATE = "FOS"
        private const val NO_TYPE_FILTER = -1000
        private val gson by lazy { Gson() }
    }

    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    @JvmField var mSubredditViewModel: SubredditViewModel? = null
    var isNsfwSubreddit = false
        private set
    private var name: String? = null
    private var userWhere: String? = null
    @PostType private var postType = PostType.FRONT_PAGE
    private var feed: PostFragment? = null
    private val resumeFeed = FeedResumeState()
    private lateinit var binding: ActivityFilteredThingBinding

    private val filterEditor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            IntentCompat.getParcelableExtra(data, CustomizePostFilterActivity.RETURN_EXTRA_POST_FILTER, PostFilter::class.java)
                ?.let { feed?.changePostFilter(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityFilteredThingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        configureInsets()
        setSupportActionBar(binding.toolbarFilteredPostsActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(binding.toolbarFilteredPostsActivity)

        name = intent.getStringExtra(EXTRA_NAME)
        postType = intent.getIntExtra(EXTRA_POST_TYPE, PostType.FRONT_PAGE)
        if (postType == PostType.USER) userWhere = intent.getStringExtra(EXTRA_USER_WHERE)
        trackAppBarOffsetForResume(binding.appbarLayoutFilteredPostsActivity)
        claimResumeState()
        if (!configureTitle()) return finish()

        val manager = supportFragmentManager
        val restored = savedInstanceState?.let { manager.getFragment(it, FRAGMENT_OUT_STATE) } as? PostFragment
        feed = restored ?: manager.findFragmentById(R.id.frame_layout_filtered_posts_activity) as? PostFragment
            ?: createFeed().also {
                manager.beginTransaction().replace(R.id.frame_layout_filtered_posts_activity, it).commit()
            }
        binding.fabFilteredThingActivity.setOnClickListener { editFilter() }
        if (accountName != Account.ANONYMOUS_ACCOUNT) {
            binding.fabFilteredThingActivity.setOnLongClickListener {
                FilteredThingFABMoreOptionsBottomSheetFragment().show(supportFragmentManager, null)
                true
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun configureInsets() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutFilteredPostsActivity)
        if (!isImmersiveInterfaceRespectForcedEdgeToEdge()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            val noLimits = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            window.setFlags(noLimits, noLimits)
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
            val margin = Utils.convertDpToPixel(16f, this).toInt()
            setMargins(binding.toolbarFilteredPostsActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
            setMargins(binding.frameLayoutFilteredPostsActivity, bars.left, IGNORE_MARGIN, bars.right, IGNORE_MARGIN)
            setMargins(binding.fabFilteredThingActivity, IGNORE_MARGIN, IGNORE_MARGIN, margin + bars.right, margin + bars.bottom)
            insets
        }
    }

    private fun configureTitle(): Boolean {
        supportActionBar?.title = when (postType) {
            PostType.FRONT_PAGE, PostType.ANONYMOUS_FRONT_PAGE -> getString(R.string.home)
            PostType.SEARCH -> getString(R.string.search)
            PostType.SUBREDDIT -> {
                val subreddit = name ?: return false
                if (Constants.isFirehoseSubreddit(subreddit)) {
                    subreddit.replaceFirstChar { it.uppercase(Locale.getDefault()) }
                } else {
                    val factory = SubredditViewModel.Factory(mRedditDataRoomDatabase, subreddit)
                    val model = ViewModelProvider(this, factory)[SubredditViewModel::class.java]
                    mSubredditViewModel = model
                    model.subredditLiveData.observe(this) { data ->
                        if (data != null) isNsfwSubreddit = data.isNSFW
                    }
                    "r/$subreddit"
                }
            }
            PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT ->
                name?.removeSuffix("/")?.substringAfterLast('/') ?: return false
            PostType.USER -> "u/$name"
            PostType.DUPLICATES -> getString(R.string.other_discussions)
            else -> return true
        }
        return true
    }

    private fun typeFilter(type: Int, flair: String?) = PostFilter().apply {
        when (type) {
            Post.NSFW_TYPE -> onlyNSFW = true
            Post.TEXT_TYPE, Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE, Post.IMAGE_TYPE,
            Post.GIF_TYPE, Post.VIDEO_TYPE, Post.GALLERY_TYPE -> {
                containTextType = type == Post.TEXT_TYPE
                containLinkType = type == Post.LINK_TYPE || type == Post.NO_PREVIEW_LINK_TYPE
                containImageType = type == Post.IMAGE_TYPE
                containGifType = type == Post.GIF_TYPE
                containVideoType = type == Post.VIDEO_TYPE
                containGalleryType = type == Post.GALLERY_TYPE
            }
        }
        containFlairs = flair
    }

    private fun launchFilter() =
        IntentCompat.getParcelableExtra(intent, EXTRA_CONSTRUCTED_POST_FILTER, PostFilter::class.java)

    private fun createFeed(): PostFragment {
        val type = intent.getIntExtra(EXTRA_POST_TYPE_FILTER, NO_TYPE_FILTER)
        val flair = intent.getStringExtra(EXTRA_CONTAIN_FLAIR)
        val constructed = launchFilter() ?: intent.getStringExtra(EXTRA_CONSTRUCTED_POST_FILTER_JSON)?.let {
            try {
                gson.fromJson(it, PostFilter::class.java)
            } catch (_: JsonSyntaxException) {
                null
            }
        }
        val filter = constructed ?: typeFilter(type, flair)
        filter.allowNSFW = mNsfwAndSpoilerSharedPreferences.getBoolean(
            AccountScope.key(accountName, SharedPreferencesUtils.NSFW_BASE), false,
        )
        val args = Bundle()
        args.putInt(PostFragment.EXTRA_POST_TYPE, postType)
        args.putParcelable(PostFragment.EXTRA_FILTER, filter)
        when (postType) {
            PostType.USER -> {
                args.putString(PostFragment.EXTRA_USER_NAME, name)
                args.putString(PostFragment.EXTRA_USER_WHERE, userWhere)
            }
            PostType.SEARCH -> {
                args.putString(PostFragment.EXTRA_NAME, name)
                args.putString(PostFragment.EXTRA_QUERY, intent.getStringExtra(EXTRA_QUERY))
                args.putString(PostFragment.EXTRA_TRENDING_SOURCE, intent.getStringExtra(EXTRA_TRENDING_SOURCE))
            }
            PostType.SUBREDDIT, PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT, PostType.DUPLICATES ->
                args.putString(PostFragment.EXTRA_NAME, name)
        }
        // Only launch inputs identify the cache. The account's NSFW preference may change between runs.
        args.putString(PostFragment.EXTRA_RESUME_FEED_SCOPE, "filtered|$type|${flair.orEmpty()}|${constructed?.name.orEmpty()}")
        resumeFeed.applyTo(args)
        return PostFragment().apply { arguments = args }
    }

    private fun editFilter() {
        val editor = Intent(this, CustomizePostFilterActivity::class.java)
        feed?.getPostFilter()?.let { editor.putExtra(CustomizePostFilterActivity.EXTRA_POST_FILTER, it) }
        filterEditor.launch(editor)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        feed?.handleKeyDown(keyCode) == true || super.onKeyDown(keyCode, event)

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutFilteredPostsActivity, binding.collapsingToolbarLayoutFilteredPostsActivity,
            binding.toolbarFilteredPostsActivity,
        )
        applyAppBarScrollFlagsIfApplicable(binding.collapsingToolbarLayoutFilteredPostsActivity)
        applyFABTheme(binding.fabFilteredThingActivity)
    }

    override fun saveResumeState(out: Bundle) {
        if (feed?.captureResumeState(out) == true) saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeFeed.read(state)
        restoreResumeAppBarOffset(state, binding.appbarLayoutFilteredPostsActivity, binding.frameLayoutFilteredPostsActivity)
    }

    override fun resumeIdentity() = launchFilter()?.name

    // The snapshot format must remain independent of Android's parcel layout.
    override fun resumeLaunchExtras(): Bundle? {
        val out = Bundle(intent.extras ?: return null)
        launchFilter()?.let {
            out.remove(EXTRA_CONSTRUCTED_POST_FILTER)
            out.putString(EXTRA_CONSTRUCTED_POST_FILTER_JSON, gson.toJson(it))
        }
        return out
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.filtered_posts_activity, menu)
        applyMenuItemTheme(menu)
        if ((userWhere != null && userWhere != PostPagingSource.USER_WHERE_SUBMITTED) || postType == PostType.DUPLICATES) {
            menu.findItem(R.id.action_sort_filtered_thing_activity)?.isVisible = false
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_sort_filtered_thing_activity -> showSortOptions()
            R.id.action_refresh_filtered_thing_activity -> feed?.refresh()
            R.id.action_change_post_layout_filtered_post_activity ->
                PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            else -> return false
        }
        return true
    }

    private fun showSortOptions() {
        val sort = feed?.getSortType()
        val sheet = when (postType) {
            PostType.FRONT_PAGE -> SortTypeBottomSheetFragment.getNewInstance(false, sort)
            PostType.SEARCH -> SearchPostSortTypeBottomSheetFragment.getNewInstance(sort)
            PostType.USER -> UserThingSortTypeBottomSheetFragment.getNewInstance(sort)
            PostType.SUBREDDIT, PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT, PostType.ANONYMOUS_FRONT_PAGE ->
                SortTypeBottomSheetFragment.getNewInstance(true, sort)
            else -> return
        }
        sheet.show(supportFragmentManager, null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        feed?.takeIf { it.isAdded }?.let { supportFragmentManager.putFragment(outState, FRAGMENT_OUT_STATE, it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
    }

    override fun sortTypeSelected(sortType: SortType) {
        feed?.changeSortType(sortType)
    }

    override fun postLayoutSelected(postLayout: Int) {
        val fragment = feed ?: return
        val key = when (postType) {
            PostType.FRONT_PAGE -> SharedPreferencesUtils.POST_LAYOUT_FRONT_PAGE_POST
            PostType.SUBREDDIT -> SharedPreferencesUtils.POST_LAYOUT_SUBREDDIT_POST_BASE + name
            PostType.USER -> SharedPreferencesUtils.POST_LAYOUT_USER_POST_BASE + name
            PostType.SEARCH -> SharedPreferencesUtils.POST_LAYOUT_SEARCH_POST
            else -> null
        }
        if (key != null) mPostLayoutSharedPreferences.edit().putInt(key, postLayout).apply()
        fragment.changePostLayout(postLayout)
    }

    override fun sortTypeSelected(sortType: String) {
        SortTimeBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType) }
        }.show(supportFragmentManager, null)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    override fun onLongPress() {
        feed?.goBackToTop()
    }

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.id, ReadPostType.READ_POSTS, limit)
    }

    override fun fabOptionSelected(option: Int) {
        when (option) {
            FilteredThingFABMoreOptionsBottomSheetFragment.FAB_OPTION_FILTER -> editFilter()
            FilteredThingFABMoreOptionsBottomSheetFragment.FAB_OPTION_HIDE_READ_POSTS -> feed?.hideReadPosts()
        }
    }

    override fun contentScrollUp() = binding.fabFilteredThingActivity.show()
    override fun contentScrollDown() = binding.fabFilteredThingActivity.hide()
}
