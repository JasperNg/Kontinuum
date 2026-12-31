package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.DeleteMultiredditInDatabase
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.NavigationWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityViewMultiRedditDetailBinding
import ml.docilealligator.infinityforreddit.events.GoBackToMainPageEvent
import ml.docilealligator.infinityforreddit.events.RefreshMultiRedditsEvent
import ml.docilealligator.infinityforreddit.events.ShowThumbnailOnTheLeftInCompactLayoutEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.multireddit.ExpandedSubredditInMultiReddit
import ml.docilealligator.infinityforreddit.multireddit.FetchMultiRedditInfo
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit
import retrofit2.awaitResponse

class ViewMultiRedditDetailActivity : BaseActivity(),
    SortTypeSelectionCallback,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback, ActivityToolbarInterface, MarkPostAsReadInterface,
    PostTypeBottomSheetFragment.PostTypeSelectionCallback, FABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
    RecyclerViewContentScrollingInterface, Restorable, ResumeLaunchExtras {

    companion object {
        const val EXTRA_MULTIREDDIT_DATA = "EMD"
        const val EXTRA_MULTIREDDIT_PATH = "EMP"
        const val EXTRA_INITIAL_SORT_TYPE = "EIST"
        const val EXTRA_INITIAL_SORT_TIME = "EISTM"
        const val EXTRA_IS_ANONYMOUS_MULTIREDDIT = "EIAM"
        private const val FRAGMENT_OUT_STATE_KEY = "FOSK"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject @field:Named("bottom_app_bar") lateinit var mBottomAppBarSharedPreference: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityViewMultiRedditDetailBinding
    private lateinit var navigation: NavigationWrapper
    private val toolbar get() = binding.toolbarViewMultiRedditDetailActivity
    private val appBar get() = binding.appbarLayoutViewMultiRedditDetailActivity
    private val frame get() = binding.frameLayoutViewMultiRedditDetailActivity
    private val fab get() = navigation.floatingActionButton
    private val anonymous get() = accountName == Account.ANONYMOUS_ACCOUNT
    private val resumeFeed = FeedResumeState()
    private var fragment: PostFragment? = null
    private var multiReddit: MultiReddit? = null
    private var multiPath = ""
    private var hideFab = false
    private var showBottomAppBar = false
    private var lockBottomAppBar = false
    private var dialog: AlertDialog? = null

    @ExperimentalBadgeUtils
    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityViewMultiRedditDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        trackAppBarOffsetForResume(appBar)
        claimResumeState()
        EventBus.getDefault().register(this)
        hideFab = mSharedPreferences.getBoolean(Prefs.HIDE_FAB_IN_POST_FEED, false)
        showBottomAppBar = mSharedPreferences.getBoolean(Prefs.BOTTOM_APP_BAR_KEY, false)
        lockBottomAppBar = mSharedPreferences.getBoolean(Prefs.LOCK_BOTTOM_APP_BAR, false)
        navigation = NavigationWrapper(
            findViewById(R.id.bottom_app_bar_bottom_app_bar), findViewById(R.id.linear_layout_bottom_app_bar),
            findViewById(R.id.option_1_bottom_app_bar), findViewById(R.id.option_2_bottom_app_bar),
            findViewById(R.id.option_3_bottom_app_bar), findViewById(R.id.option_4_bottom_app_bar),
            binding.fabViewMultiRedditDetailActivity, findViewById(R.id.navigation_rail), mCustomThemeWrapper, showBottomAppBar
        )
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        configureInsets()

        multiReddit = launchedMulti()
        multiPath = multiReddit?.path ?: intent.getStringExtra(EXTRA_MULTIREDDIT_PATH).orEmpty()
        if (multiPath.isBlank()) {
            toast(R.string.error_getting_multi_reddit_data)
            finish()
            return
        }
        toolbar.title = multiReddit?.displayName ?: multiPath.substring(multiPath.lastIndexOf('/', multiPath.length - 2) + 1)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(toolbar)
        fragment = savedInstanceState?.let {
            supportFragmentManager.getFragment(it, FRAGMENT_OUT_STATE_KEY) as? PostFragment
        } ?: createFeed()
        configureNavigation()
        configureFab()
        InboxCount.liveData(mCurrentAccountSharedPreferences).observe(this) { navigation.setInboxCount(this, it) }
    }

    private fun createFeed(): PostFragment {
        val args = Bundle().apply {
            putString(PostFragment.EXTRA_NAME, multiPath)
            // A public deep link opened while logged out still uses Reddit's public listing.
            val local = anonymous && multiPath.startsWith("/user/-/m/")
            putInt(PostFragment.EXTRA_POST_TYPE, if (local) PostType.ANONYMOUS_MULTIREDDIT else PostType.MULTIREDDIT)
            intent.getStringExtra(EXTRA_INITIAL_SORT_TYPE)?.let { type ->
                putString(PostFragment.EXTRA_INITIAL_SORT_TYPE, type)
                intent.getStringExtra(EXTRA_INITIAL_SORT_TIME)?.let { putString(PostFragment.EXTRA_INITIAL_SORT_TIME, it) }
            }
            resumeFeed.applyTo(this)
        }
        val posts = PostFragment().apply { arguments = args }
        supportFragmentManager.beginTransaction().replace(R.id.frame_layout_view_multi_reddit_detail_activity, posts).commit()
        return posts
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
        val margin = Utils.convertDpToPixel(16f, this).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
            val rail = navigation.navigationRailView
            when {
                rail?.visibility == View.VISIBLE -> {
                    rail.fitsSystemWindows = false
                    rail.setPadding(0, 0, 0, bars.bottom)
                    setMargins(rail, bars.left, IGNORE_MARGIN, IGNORE_MARGIN, IGNORE_MARGIN)
                    frame.setPadding(0, 0, bars.right, 0)
                }
                navigation.bottomAppBar?.visibility == View.VISIBLE ->
                    setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, IGNORE_MARGIN, bars.bottom)
                else -> {
                    setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, margin + bars.right, margin + bars.bottom)
                    if (rail != null) frame.setPadding(bars.left, 0, bars.right, 0)
                }
            }
            navigation.linearLayoutBottomAppBar?.updatePadding(bottom = bars.bottom)
            setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
            insets
        }
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.collapsingToolbarLayoutViewMultiRedditDetailActivity
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbar)
        applyAppBarScrollFlagsIfApplicable(collapsing)
        navigation.applyCustomTheme(mCustomThemeWrapper.bottomAppBarIconColor, mCustomThemeWrapper.bottomAppBarBackgroundColor)
        applyFABTheme(fab)
    }

    private fun configureNavigation() {
        if (!showBottomAppBar) {
            fab.updateLayoutParams<CoordinatorLayout.LayoutParams> {
                anchorId = View.NO_ID
                gravity = Gravity.END or Gravity.BOTTOM
            }
            return
        }
        val prefs = mBottomAppBarSharedPreference
        val compact = prefs.getInt(Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_COUNT, 4) == 2
        val first = prefs.getInt(
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_1,
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME
        )
        val second = prefs.getInt(
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_2,
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS
        )
        val options = if (compact) intArrayOf(first, second) else intArrayOf(
            first, second,
            prefs.getInt(
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_3,
                if (anonymous) Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS
                else Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX
            ),
            prefs.getInt(
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_4,
                if (anonymous) Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH
                else Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE
            )
        )
        navigation.bindOptionDrawableResource(*IntArray(options.size) { iconFor(options[it]) })
        navigation.bindOptions(*options)
        val rail = navigation.navigationRailView
        if (rail != null) {
            val ids = intArrayOf(
                R.id.navigation_rail_option_1, R.id.navigation_rail_option_2,
                R.id.navigation_rail_option_3, R.id.navigation_rail_option_4
            )
            rail.setOnItemSelectedListener { item ->
                val option = options.getOrNull(ids.indexOf(item.itemId)) ?: return@setOnItemSelectedListener false
                performOption(option)
                true
            }
        } else {
            val buttons = with(navigation) {
                if (compact) listOf(option2BottomAppBar, option4BottomAppBar)
                else listOf(option1BottomAppBar, option2BottomAppBar, option3BottomAppBar, option4BottomAppBar)
            }
            buttons.forEachIndexed { index, button ->
                if (button != null) {
                    button.setOnClickListener { performOption(options[index]) }
                    navigation.setOtherActivitiesContentDescription(this, button, options[index])
                }
            }
        }
    }

    private fun configureFab() {
        fab.visibility = if (hideFab) View.GONE else View.VISIBLE
        val preference = mBottomAppBarSharedPreference.getInt(
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB,
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS
        )
        val requiresAccount = preference == Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS ||
            preference == Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS
        val option = if (anonymous && requiresAccount) Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_FILTER_POSTS else preference
        val action = when (option) {
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_REFRESH ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SEARCH ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_USER ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_FILTER_POSTS ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_TOP ->
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_TOP
            else -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS
        }
        fab.setImageResource(iconFor(action))
        setOtherActivitiesFabContentDescription(fab, option)
        fab.setOnClickListener { performOption(action) }
        fab.setOnLongClickListener {
            FABMoreOptionsBottomSheetFragment().apply {
                arguments = Bundle().apply { putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, anonymous) }
            }.show(supportFragmentManager, null)
            true
        }
    }

    override fun fabOptionSelected(option: Int) {
        val action = when (option) {
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SUBMIT_POST -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_REFRESH -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_SORT_TYPE -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_POST_LAYOUT -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SEARCH -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_SUBREDDIT -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_USER -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER
            FABMoreOptionsBottomSheetFragment.FAB_HIDE_READ_POSTS -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS
            FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS
            FABMoreOptionsBottomSheetFragment.FAB_GO_TO_TOP -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_TOP
            else -> return
        }
        performOption(action)
    }

    private fun iconFor(option: Int) = when (option) {
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME -> R.drawable.ic_home_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS -> R.drawable.ic_subscriptions_bottom_app_bar_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX -> R.drawable.ic_inbox_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE -> R.drawable.ic_account_circle_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS -> R.drawable.ic_multi_reddit_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS -> R.drawable.ic_add_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH -> R.drawable.ic_refresh_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> R.drawable.ic_sort_toolbar_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT -> R.drawable.ic_post_layout_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH -> R.drawable.ic_search_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> R.drawable.ic_subreddit_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> R.drawable.ic_user_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> R.drawable.ic_hide_read_posts_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> R.drawable.ic_filter_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_UPVOTED -> R.drawable.ic_arrow_upward_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> R.drawable.ic_arrow_downward_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDDEN -> R.drawable.ic_lock_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SAVED -> R.drawable.ic_bookmarks_day_night_24dp
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT -> R.drawable.ic_thumbnail_left_day_night_24dp
        else -> R.drawable.ic_keyboard_double_arrow_up_day_night_24dp
    }

    private fun performOption(option: Int) {
        when (option) {
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME -> EventBus.getDefault().post(GoBackToMainPageEvent())
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS ->
                startActivity(Intent(this, SubscribedThingListingActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX -> startActivity(Intent(this, InboxActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE -> openThing(accountName, true)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS ->
                startActivity(Intent(this, SubscribedThingListingActivity::class.java).apply {
                    putExtra(SubscribedThingListingActivity.EXTRA_SHOW_MULTIREDDITS, true)
                })
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS ->
                PostTypeBottomSheetFragment().show(supportFragmentManager, null)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH -> fragment?.refresh()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> showSort()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT ->
                PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH -> startActivity(Intent(this, SearchActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> promptForThing(false)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> promptForThing(true)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> fragment?.hideReadPosts()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> fragment?.filterPosts()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_UPVOTED -> accountPosts(PostPagingSource.USER_WHERE_UPVOTED)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> accountPosts(PostPagingSource.USER_WHERE_DOWNVOTED)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDDEN -> accountPosts(PostPagingSource.USER_WHERE_HIDDEN)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SAVED ->
                startActivity(Intent(this, AccountSavedThingActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT -> {
                val key = Prefs.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT
                val value = !mSharedPreferences.getBoolean(key, false)
                mSharedPreferences.edit().putBoolean(key, value).apply()
                EventBus.getDefault().post(ShowThumbnailOnTheLeftInCompactLayoutEvent(value))
            }
            else -> fragment?.goBackToTop()
        }
    }

    private fun accountPosts(where: String) {
        startActivity(Intent(this, AccountPostsActivity::class.java).putExtra(AccountPostsActivity.EXTRA_USER_WHERE, where))
    }

    private fun openThing(name: String, user: Boolean) {
        val target = if (user) {
            Intent(this, ViewUserDetailActivity::class.java).putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)
        } else {
            Intent(this, ViewSubredditDetailActivity::class.java).putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name)
        }
        startActivity(target)
    }

    private fun promptForThing(user: Boolean) {
        dialog = showThingLookup(
            binding.root, if (user) R.string.go_to_user else R.string.go_to_subreddit,
            when {
                user -> null
                anonymous -> mRetrofit
                else -> mOauthRetrofit
            }, mNsfwAndSpoilerSharedPreferences
        ) { openThing(it, user) }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_multi_reddit_detail_activity, menu)
        val followed = multiReddit?.isFollowed == true
        val segments = multiPath.trimEnd('/').split('/')
        if (followed || (multiReddit == null && segments.size > 2 && segments[1] != accountName)) {
            menu.findItem(R.id.action_edit_view_multi_reddit_detail_activity)?.isVisible = false
            menu.findItem(R.id.action_copy_view_multi_reddit_detail_activity)?.isVisible = true
            menu.findItem(R.id.action_delete_view_multi_reddit_detail_activity)?.isVisible = false
            menu.findItem(R.id.action_remove_followed_view_multi_reddit_detail_activity)?.isVisible = followed
            menu.findItem(R.id.action_save_locally_view_multi_reddit_detail_activity)?.isVisible = !followed
        }
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_sort_view_multi_reddit_detail_activity -> showSort()
            R.id.action_search_view_multi_reddit_detail_activity -> startActivity(Intent(this, SearchActivity::class.java).apply {
                putExtra(SearchActivity.EXTRA_SEARCH_IN_MULTIREDDIT, multiReddit ?: MultiReddit.getDummyMultiReddit(multiPath))
                putExtra(SearchActivity.EXTRA_SEARCH_IN_THING_TYPE, SelectThingReturnKey.THING_TYPE.MULTIREDDIT)
            })
            R.id.action_refresh_view_multi_reddit_detail_activity -> fragment?.refresh()
            R.id.action_change_post_layout_view_multi_reddit_detail_activity ->
                PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            R.id.action_list_subreddits_view_multi_reddit_detail_activity -> withMultiReddit(requireSubreddits = true) {
                val items = it.subreddits
                if (items.isNullOrEmpty()) {
                    toast(R.string.error_getting_multi_reddit_data)
                } else {
                    multiReddit?.subreddits = items
                    showSubreddits(items)
                }
            }
            R.id.action_edit_view_multi_reddit_detail_activity ->
                startActivity(Intent(this, EditMultiRedditActivity::class.java).putExtra(EditMultiRedditActivity.EXTRA_MULTI_PATH, multiPath))
            R.id.action_copy_view_multi_reddit_detail_activity -> CopyMultiRedditActivity.start(this, multiPath)
            R.id.action_save_locally_view_multi_reddit_detail_activity -> withMultiReddit(false, ::saveFollowedMultiReddit)
            R.id.action_delete_view_multi_reddit_detail_activity,
            R.id.action_remove_followed_view_multi_reddit_detail_activity -> {
                val followed = item.itemId == R.id.action_remove_followed_view_multi_reddit_detail_activity
                dialog = confirmMultiRemoval(multiPath, followed, mRedditDataRoomDatabase, mOauthRetrofit) {
                    if (!followed && !anonymous) EventBus.getDefault().post(RefreshMultiRedditsEvent())
                    finish()
                }
            }
            else -> return false
        }
        return true
    }

    private fun withMultiReddit(requireSubreddits: Boolean, action: (MultiReddit) -> Unit) {
        val existing = multiReddit
        if (existing != null && (!requireSubreddits || !existing.subreddits.isNullOrEmpty())) {
            action(existing)
            return
        }
        lifecycleScope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    if (requireSubreddits && anonymous && multiPath.startsWith("/user/-/m/")) {
                        val local = mRedditDataRoomDatabase.multiRedditDao().getMultiReddit(multiPath, accountName)
                        local?.subreddits = mRedditDataRoomDatabase.anonymousMultiredditSubredditDao()
                            .getAllAnonymousMultiRedditSubreddits(multiPath)
                            .mapTo(ArrayList()) { ExpandedSubredditInMultiReddit(it.subredditName, it.iconUrl) }
                        local
                    } else {
                        val call = if (anonymous) {
                            mRetrofit.create(RedditAPI::class.java).getPublicMultiRedditInfo(multiPath)
                        } else {
                            mOauthRetrofit.create(RedditAPI::class.java)
                                .getMultiRedditInfo(APIUtils.getOAuthHeader(accessToken), multiPath)
                        }
                        val response = call.awaitResponse()
                        if (response.isSuccessful) FetchMultiRedditInfo.parseMultiRedditInfo(response.body()) else null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (isFinishing) return@launch
            if (result == null) toast(R.string.error_getting_multi_reddit_data) else action(result)
        }
    }

    private fun saveFollowedMultiReddit(source: MultiReddit) {
        val followed = MultiReddit(
            source.path, source.displayName, source.name, source.description, source.copiedFrom,
            source.iconUrl, source.visibility, accountName, source.nSubscribers, source.createdUTC,
            source.isOver18, false, false
        ).apply { isFollowed = true }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { mRedditDataRoomDatabase.multiRedditDao().insert(followed) }
                toast(R.string.save_multi_reddit_locally_success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(R.string.error_getting_multi_reddit_data)
            }
        }
    }

    private fun showSubreddits(items: List<ExpandedSubredditInMultiReddit>) {
        val name = multiReddit?.displayName ?: multiPath.trimEnd('/').substringAfterLast('/')
        val names = Array(items.size) { items[it].name }
        dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle("$name's subreddits")
            .setItems(names) { _, index ->
                val target = names[index]
                openThing(target.removePrefix("u_"), target.startsWith("u_"))
            }.show()
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun showSort() {
        val sort = fragment?.getSortType() ?: return
        SortTypeBottomSheetFragment.getNewInstance(true, sort).show(supportFragmentManager, null)
    }

    override fun sortTypeSelected(sortType: SortType) {
        fragment?.changeSortType(sortType)
        displaySortType()
    }

    override fun sortTypeSelected(sortType: String) {
        SortTimeBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType) }
        }.show(supportFragmentManager, null)
    }

    override fun postLayoutSelected(postLayout: Int) {
        val posts = fragment ?: return
        mPostLayoutSharedPreferences.edit()
            .putInt(Prefs.POST_LAYOUT_MULTI_REDDIT_POST_BASE + multiPath, postLayout).apply()
        posts.changePostLayout(postLayout)
    }

    override fun onLongPress() {
        fragment?.goBackToTop()
    }

    override fun displaySortType() {
        fragment?.let { Utils.displaySortTypeInToolbar(it.getSortType(), toolbar) }
    }

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.id, ReadPostType.READ_POSTS, limit)
    }

    override fun postTypeSelected(postType: Int) {
        val target = when (postType) {
            PostTypeBottomSheetFragment.TYPE_TEXT -> PostTextActivity::class.java
            PostTypeBottomSheetFragment.TYPE_LINK -> PostLinkActivity::class.java
            PostTypeBottomSheetFragment.TYPE_IMAGE -> PostImageActivity::class.java
            PostTypeBottomSheetFragment.TYPE_VIDEO -> PostVideoActivity::class.java
            PostTypeBottomSheetFragment.TYPE_GALLERY -> PostGalleryActivity::class.java
            PostTypeBottomSheetFragment.TYPE_POLL -> PostPollActivity::class.java
            else -> return
        }
        startActivity(Intent(this, target))
    }

    override fun contentScrollUp() {
        if (showBottomAppBar && lockBottomAppBar) return
        if (showBottomAppBar) navigation.showNavigation()
        if (!hideFab) navigation.showFab()
    }

    override fun contentScrollDown() {
        if (showBottomAppBar && lockBottomAppBar) return
        if (!hideFab) navigation.hideFab()
        if (showBottomAppBar) navigation.hideNavigation()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent) =
        fragment?.handleKeyDown(keyCode) == true || super.onKeyDown(keyCode, event)

    private fun launchedMulti() = IntentCompat.getParcelableExtra(intent, EXTRA_MULTIREDDIT_DATA, MultiReddit::class.java)

    override fun resumeLaunchExtras(): Bundle? {
        val extras = intent.extras ?: return null
        launchedMulti()?.let {
            extras.remove(EXTRA_MULTIREDDIT_DATA)
            extras.putString(EXTRA_MULTIREDDIT_PATH, it.path)
        }
        return extras
    }

    override fun resumeIdentity() = launchedMulti()?.path ?: intent.getStringExtra(EXTRA_MULTIREDDIT_PATH)

    override fun saveResumeState(out: Bundle) {
        if (fragment?.captureResumeState(out) == true) saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeFeed.read(state)
        restoreResumeAppBarOffset(state, appBar, frame)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        fragment?.takeIf { it.isAdded }?.let { supportFragmentManager.putFragment(outState, FRAGMENT_OUT_STATE_KEY, it) }
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (javaClass.name != event.excludeActivityClassName) finish()
    }

    @Subscribe
    fun goBackToMainPageEvent(event: GoBackToMainPageEvent) {
        finish()
    }

    @ExperimentalBadgeUtils
    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        dialog?.dismiss()
        navigation.navigationRailView?.setOnItemSelectedListener(null)
        navigation.setInboxCount(this, 0)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        mSliderPanel?.setOnPanelSlideListener(null)
        mSliderPanel = null
        super.onDestroy()
    }
}

internal fun BaseActivity.confirmMultiRemoval(
    path: String,
    followed: Boolean,
    database: RedditDataRoomDatabase,
    oauth: Retrofit,
    onRemoved: () -> Unit,
): AlertDialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
    .setTitle(if (followed) R.string.remove_followed_multi_reddit else R.string.delete)
    .setMessage(if (followed) R.string.remove_followed_multi_reddit_dialog_message else R.string.delete_multi_reddit_dialog_message)
    .setPositiveButton(if (followed) R.string.remove else R.string.delete) { _, _ ->
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (followed) {
                        database.multiRedditDao().deleteFollowedMultiReddit(path, accountName)
                    } else {
                        if (accountName != Account.ANONYMOUS_ACCOUNT) {
                            val response = oauth.create(RedditAPI::class.java)
                                .deleteMultiReddit(APIUtils.getOAuthHeader(accessToken), path).awaitResponse()
                            check(response.isSuccessful)
                        }
                        DeleteMultiredditInDatabase.deleteMultiredditInDatabase(database, accountName, path)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@confirmMultiRemoval, R.string.delete_multi_reddit_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val message = if (followed) R.string.remove_followed_multi_reddit_success else R.string.delete_multi_reddit_success
            Toast.makeText(this@confirmMultiRemoval, message, Toast.LENGTH_SHORT).show()
            onRemoved()
        }
    }
    .setNegativeButton(R.string.cancel, null)
    .show()
