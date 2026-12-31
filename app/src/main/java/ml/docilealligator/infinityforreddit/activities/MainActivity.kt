package ml.docilealligator.infinityforreddit.activities

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.SQLException
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.OneShotPreDrawListener
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.widget.doAfterTextChanged
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_ENTER_ALWAYS
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.textfield.TextInputEditText
import java.io.IOException
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountManagement
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.account.AccountViewModel
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.NavigationDrawerRecyclerViewMergedAdapter
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit
import ml.docilealligator.infinityforreddit.asynctasks.InsertSubscribedThings
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.customviews.NavigationWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityMainBinding
import ml.docilealligator.infinityforreddit.events.ChangeBottomAppBarEvent
import ml.docilealligator.infinityforreddit.events.ChangeDisableSwipingBetweenTabsEvent
import ml.docilealligator.infinityforreddit.events.ChangeHideFabInPostFeedEvent
import ml.docilealligator.infinityforreddit.events.ChangeHideKarmaEvent
import ml.docilealligator.infinityforreddit.events.ChangeLockBottomAppBarEvent
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.ChangeNavigationDrawerSectionsEvent
import ml.docilealligator.infinityforreddit.events.ChangeRequireAuthToAccountSectionEvent
import ml.docilealligator.infinityforreddit.events.ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent
import ml.docilealligator.infinityforreddit.events.NewUserLoggedInEvent
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.events.ShowThumbnailOnTheLeftInCompactLayoutEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.message.FetchMessage
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.multireddit.FetchMyMultiReddits
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditViewModel
import ml.docilealligator.infinityforreddit.network.RedditWebTokens
import ml.docilealligator.infinityforreddit.network.WebLogin
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.recentlyvisited.RecordRecentlyVisited
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.settings.MainPageTabInput
import ml.docilealligator.infinityforreddit.settings.MainPageTabsUtils
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditViewModel
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.thing.FetchSubscribedThing
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.update.UpdateViewModel
import ml.docilealligator.infinityforreddit.user.FetchUserData
import ml.docilealligator.infinityforreddit.user.UserData
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.booleanLiveData
import ml.docilealligator.infinityforreddit.utils.stringLiveData
import ml.docilealligator.infinityforreddit.worker.PullNotificationWorker
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit
import retrofit2.awaitResponse

class MainActivity : BaseActivity(), SortTypeSelectionCallback,
    PostTypeBottomSheetFragment.PostTypeSelectionCallback,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback,
    ActivityToolbarInterface, FABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
    MarkPostAsReadInterface, RecyclerViewContentScrollingInterface {

    companion object {
        const val EXTRA_MESSAGE_FULLNAME = "ENF"
        const val EXTRA_NEW_ACCOUNT_NAME = "ENAN"
        const val EXTRA_GO_HOME = "EGH"
        private const val FETCH_USER_INFO_STATE = "FUIS"
        private const val FETCH_SUBSCRIPTIONS_STATE = "FSS"
        private const val FETCH_MULTIREDDITS_STATE = "FMS"
        private const val DRAWER_ON_ACCOUNT_SWITCH_STATE = "DOASS"
        private const val MESSAGE_FULLNAME_STATE = "MFS"
        private const val NEW_ACCOUNT_NAME_STATE = "NANS"
        private const val APP_BAR_COLLAPSED_STATE = "ABCS"
        private const val BOTTOM_APP_BAR_HIDDEN_STATE = "BABH"
        private const val STATE_RESUME_TAB_KEY = "RTK"
        private const val STATE_RESUME_BOTTOM_BAR_HIDDEN = "RBBH"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth_without_authenticator") lateinit var mOauthWithoutAuthenticatorRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mRedditWebTokens: RedditWebTokens
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @field:Named("recently_visited") lateinit var mRecentlyVisitedSharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("main_activity_tabs") lateinit var mMainActivityTabsSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject @field:Named("bottom_app_bar") lateinit var mBottomAppBarSharedPreference: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("navigation_drawer") lateinit var mNavigationDrawerSharedPreferences: SharedPreferences
    @Inject @field:Named("security") lateinit var mSecuritySharedPreferences: SharedPreferences
    @Inject @field:Named("internal") lateinit var mInternalSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var multiRedditViewModel: MultiRedditViewModel
    lateinit var followedMultiRedditViewModel: MultiRedditViewModel
    lateinit var subscribedSubredditViewModel: SubscribedSubredditViewModel
    lateinit var accountViewModel: AccountViewModel

    private lateinit var binding: ActivityMainBinding
    private val bar get() = binding.includedAppBar
    private val pager get() = bar.viewPagerMainActivity
    private val tabs get() = bar.tabLayoutMainActivity
    private lateinit var navigationWrapper: NavigationWrapper
    private lateinit var drawerToggle: ActionBarDrawerToggle
    private var adapter: NavigationDrawerRecyclerViewMergedAdapter? = null
    private var sectionsPagerAdapter: SectionsPagerAdapter? = null
    private var tabLayoutMediator: TabLayoutMediator? = null
    private var subredditOrUserDialog: AlertDialog? = null
    private var autocompleteJob: Job? = null
    private val anonymous get() = accountName == Account.ANONYMOUS_ACCOUNT

    private var appBarCollapsed = false
    private var keepBottomBarHiddenOnRestore = false
    private var bottomBarHidden = false
    private var fetchUserInfoSuccess = false
    private var fetchSubscriptionsSuccess = false
    private var fetchMultiredditsSuccess = false
    private var drawerOnAccountSwitch = false
    private var messageFullname: String? = null
    private var newAccountName: String? = null
    private val resumeFeed = FeedResumeState()
    private var resumeTabKey: String? = null
    private var lastCapturedTabKey: String? = null
    private var resumeTabApplied = false
    private var hideFab = false
    private var showBottomAppBar = false
    private var backButtonAction = 0
    private var lockBottomAppBar = false
    private var disableSwipingBetweenTabs = false
    private var tabsEnabled = false

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper
    fun isDisableSwipingBetweenTabs() = disableSwipingBetweenTabs

    @ExperimentalBadgeUtils
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        (application as Infinity).appComponent.inject(this)
        setTheme(R.style.AppTheme_NoActionBarWithTransparentStatusBar)
        setHasDrawerLayout()
        super.onCreate(savedInstanceState)

        // A restart skips the snapshot once. Read the whole stack before claiming this screen.
        if (savedInstanceState != null) intent?.removeExtra(ResumeState.EXTRA_SKIP_RESUME)
        val replaying = savedInstanceState == null && isPlainLaunch(intent) &&
            !ResumeState.isSkipped(intent) && replayResumedStack()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (replaying) {
            ResumeState.holdLaunchFrame()
            splashScreen.setKeepOnScreenCondition { ResumeState.isHoldingLaunchFrame() }
        }

        trackAppBarOffsetForResume(bar.appbarLayoutMainActivity)
        claimResumeState()

        hideFab = mSharedPreferences.getBoolean(Keys.HIDE_FAB_IN_POST_FEED, false)
        showBottomAppBar = mSharedPreferences.getBoolean(Keys.BOTTOM_APP_BAR_KEY, false)
        navigationWrapper = NavigationWrapper(
            findViewById(R.id.bottom_app_bar_bottom_app_bar), findViewById(R.id.linear_layout_bottom_app_bar),
            findViewById(R.id.option_1_bottom_app_bar), findViewById(R.id.option_2_bottom_app_bar),
            findViewById(R.id.option_3_bottom_app_bar), findViewById(R.id.option_4_bottom_app_bar),
            bar.fabMainActivity, bar.navigationRail,
            customThemeWrapper, showBottomAppBar
        )
        bar.appbarLayoutMainActivity.addOnOffsetChangedListener(collapseListener)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        configureInsets()
        setSupportActionBar(bar.toolbar)
        setToolbarGoToTop(bar.toolbar)
        configureDrawer()
        mViewPager2 = pager
        mSharedPreferences.stringLiveData(Keys.MAIN_PAGE_BACK_BUTTON_ACTION, "0").observe(this) {
            backButtonAction = it.toIntOrNull() ?: 0
        }
        lockBottomAppBar = mSharedPreferences.getBoolean(Keys.LOCK_BOTTOM_APP_BAR, false)
        disableSwipingBetweenTabs = mSharedPreferences.getBoolean(Keys.DISABLE_SWIPING_BETWEEN_TABS, false)
        restoreLaunchState(savedInstanceState)
        onBackPressedDispatcher.addCallback(this) {
            when {
                binding.drawerLayout.isOpen -> binding.drawerLayout.close()
                backButtonAction == Keys.MAIN_PAGE_BACK_BUTTON_ACTION_CONFIRM_EXIT ->
                    MaterialAlertDialogBuilder(this@MainActivity, R.style.MaterialAlertDialogTheme)
                        .setTitle(R.string.exit_app)
                        .setPositiveButton(R.string.yes) { _, _ -> finish() }
                        .setNegativeButton(R.string.no, null)
                        .show()
                backButtonAction == Keys.MAIN_PAGE_BACK_BUTTON_ACTION_OPEN_NAVIGATION_DRAWER -> binding.drawerLayout.open()
                else -> {
                    isEnabled = false
                    try {
                        triggerBackPress()
                    } finally {
                        isEnabled = true
                    }
                }
            }
        }
        mSharedPreferences.booleanLiveData(Keys.LOCK_TOOLBAR, false).observe(this) { lock ->
            val toolbar = bar.collapsingToolbarLayoutMainActivity
            val params = toolbar.layoutParams as? AppBarLayout.LayoutParams ?: return@observe
            params.scrollFlags = if (lock) SCROLL_FLAG_NO_SCROLL else SCROLL_FLAG_SCROLL or SCROLL_FLAG_ENTER_ALWAYS
            toolbar.layoutParams = params
        }
        initializeNotificationAndBindView()
        val updates = ViewModelProvider(this, UpdateViewModel.factory)[UpdateViewModel::class.java]
        updates.observeOffers(this, supportFragmentManager, automatic = true)
        if (savedInstanceState == null) updates.check(automatic = true)
    }

    private val collapseListener = object : AppBarStateChangeListener() {
        override fun onStateChanged(appBarLayout: AppBarLayout, state: State) {
            if (state != State.IDLE) appBarCollapsed = state == State.COLLAPSED
        }
    }

    override fun applyCustomTheme() {
        val background = customThemeWrapper.backgroundColor
        binding.drawerLayout.setBackgroundColor(background)
        binding.navigationViewMainActivity.setBackgroundColor(background)
        navigationWrapper.applyCustomTheme(customThemeWrapper.bottomAppBarIconColor, customThemeWrapper.bottomAppBarBackgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            bar.appbarLayoutMainActivity, bar.collapsingToolbarLayoutMainActivity, bar.toolbar
        )
        tabs.tabMode = TabLayout.MODE_SCROLLABLE
        applyTabLayoutTheme(tabs)
        applyFABTheme(navigationWrapper.floatingActionButton)
    }

    private fun configureInsets() {
        if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(bar.appbarLayoutMainActivity)
        if (!isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            binding.drawerLayout.setStatusBarBackgroundColor(customThemeWrapper.colorPrimaryDark)
            return
        }
        binding.drawerLayout.setStatusBarBackgroundColor(Color.TRANSPARENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            binding.drawerLayout.fitsSystemWindows = false
            window.setDecorFitsSystemWindows(false)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        }

        ViewGroupCompat.installCompatInsetsDispatch(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
            binding.navigationViewMainActivity.setPadding(bars.left, 0, 0, 0)
            val fab = navigationWrapper.floatingActionButton
            val rail = navigationWrapper.navigationRailView
            when {
                rail?.visibility == View.VISIBLE -> {
                    rail.fitsSystemWindows = false
                    rail.setPadding(0, 0, 0, bars.bottom)
                    setMargins(rail, bars.left, IGNORE_MARGIN, IGNORE_MARGIN, IGNORE_MARGIN)
                    pager.setPadding(0, 0, bars.right, 0)
                }
                navigationWrapper.bottomAppBar?.visibility == View.VISIBLE ->
                    setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, IGNORE_MARGIN, bars.bottom)
                else -> {
                    val gap = Utils.convertDpToPixel(16f, this).toInt()
                    setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, gap + bars.right, gap + bars.bottom)
                    if (rail != null) pager.setPadding(bars.left, 0, bars.right, 0)
                }
            }
            navigationWrapper.linearLayoutBottomAppBar?.run {
                setPadding(paddingLeft, paddingTop, paddingRight, bars.bottom)
            }
            setMargins(bar.toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
            setMargins(tabs, bars.left, IGNORE_MARGIN, bars.right, IGNORE_MARGIN)
            binding.navDrawerRecyclerViewMainActivity.setPadding(0, 0, 0, bars.bottom)
            insets
        }
    }

    private val drawerListener = object : DrawerLayout.SimpleDrawerListener() {
        override fun onDrawerClosed(drawerView: View) {
            adapter?.closeAccountManagement(true)
        }
    }

    private fun configureDrawer() {
        drawerToggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, bar.toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        drawerToggle.drawerArrowDrawable.color = customThemeWrapper.toolbarPrimaryTextAndIconColor
        binding.drawerLayout.addDrawerListener(drawerToggle)
        binding.drawerLayout.addDrawerListener(drawerListener)
        mSharedPreferences.stringLiveData(Keys.NAVIGATION_DRAWER_SWIPE_AREA, "0").observe(this) {
            binding.drawerLayout.swipeEdgeSize = it.toIntOrNull() ?: 0
        }
        drawerToggle.syncState()
    }

    private fun restoreLaunchState(state: Bundle?) {
        if (state == null) {
            messageFullname = intent?.getStringExtra(EXTRA_MESSAGE_FULLNAME)
            newAccountName = intent?.getStringExtra(EXTRA_NEW_ACCOUNT_NAME)
            return
        }
        fetchUserInfoSuccess = state.getBoolean(FETCH_USER_INFO_STATE)
        fetchSubscriptionsSuccess = state.getBoolean(FETCH_SUBSCRIPTIONS_STATE)
        fetchMultiredditsSuccess = state.getBoolean(FETCH_MULTIREDDITS_STATE)
        drawerOnAccountSwitch = state.getBoolean(DRAWER_ON_ACCOUNT_SWITCH_STATE)
        messageFullname = state.getString(MESSAGE_FULLNAME_STATE)
        newAccountName = state.getString(NEW_ACCOUNT_NAME_STATE)
        appBarCollapsed = state.getBoolean(APP_BAR_COLLAPSED_STATE)
        bottomBarHidden = state.getBoolean(BOTTOM_APP_BAR_HIDDEN_STATE)
        if (appBarCollapsed) bar.appbarLayoutMainActivity.setExpanded(false, false)
        if (bottomBarHidden) reHideBottomBarAfterLayout()
    }

    @ExperimentalBadgeUtils
    private fun initializeNotificationAndBindView() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val launcher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
                mInternalSharedPreferences.edit().putBoolean(Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION, true).apply()
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                !mInternalSharedPreferences.getBoolean(Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION, false)
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val requestedAccount = newAccountName
        if (requestedAccount == null || (!anonymous && accountName == requestedAccount)) {
            bindView()
            return
        }
        // A notification may refer to an account removed since it was posted. The switch
        // helper only calls back for existing accounts, so validate before changing the selection.
        lifecycleScope.launch {
            val target = try {
                withContext(Dispatchers.IO) {
                    mRedditDataRoomDatabase.accountDao().getAccountData(requestedAccount)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SQLException) {
                Log.w("MainActivity", "Could not look up the notification account", e)
                null
            }
            if (target == null || Account.isAnonymous(target.accountName)) {
                newAccountName = null
                messageFullname = null
                bindView()
                return@launch
            }
            AccountManagement.switchAccount(
                mRedditDataRoomDatabase, mCurrentAccountSharedPreferences, mExecutor, mHandler, target.accountName
            ) { account ->
                if (isFinishing || isDestroyed) return@switchAccount
                EventBus.getDefault().post(SwitchAccountEvent(this@MainActivity.javaClass.name))
                Toast.makeText(this@MainActivity, R.string.account_switched, Toast.LENGTH_SHORT).show()
                newAccountName = null
                accessToken = account.accessToken
                accountName = account.accountName
                fetchUserInfoSuccess = false
                fetchSubscriptionsSuccess = false
                fetchMultiredditsSuccess = false
                bindView()
            }
        }
    }

    @ExperimentalBadgeUtils
    private fun bindView() {
        if (isFinishing || isDestroyed) return
        val workManager = WorkManager.getInstance(this)
        if (mSharedPreferences.getBoolean(Keys.ENABLE_NOTIFICATION_KEY, true)) {
            val interval = Keys.getLong(mSharedPreferences, Keys.NOTIFICATION_INTERVAL_KEY, "1")
            val unit = if (interval == 15L || interval == 30L) TimeUnit.MINUTES else TimeUnit.HOURS
            val request = PeriodicWorkRequest.Builder(PullNotificationWorker::class.java, interval, unit)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            workManager.enqueueUniquePeriodicWork(PullNotificationWorker.UNIQUE_WORKER_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        } else {
            workManager.cancelUniqueWork(PullNotificationWorker.UNIQUE_WORKER_NAME)
        }
        bindBottomAppBar()
        bindNavigationDrawerAndTabs()
    }

    // The stored FAB, bottom bar and long-press menu use different integer identifiers.
    private fun fabAction(fab: Int) = when (fab) {
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_REFRESH -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SEARCH -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_USER -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_TOP -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_TOP
        else -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS
    }

    override fun fabOptionSelected(option: Int) {
        val action = when (option) {
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SUBMIT_POST -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_REFRESH -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_SORT_TYPE -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_POST_LAYOUT -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SEARCH -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_SUBREDDIT -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_USER -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER
            FABMoreOptionsBottomSheetFragment.FAB_HIDE_READ_POSTS -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS
            FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS
            FABMoreOptionsBottomSheetFragment.FAB_GO_TO_TOP -> Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_TOP
            else -> return
        }
        bottomAppBarOptionAction(action)
    }

    private fun bottomAppBarOptionAction(option: Int) {
        when (option) {
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS -> startActivity(Intent(this, SubscribedThingListingActivity::class.java))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS -> startActivity(multiRedditIntent())
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX -> startActivity(Intent(this, InboxActivity::class.java))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE -> startActivity(userIntent(accountName))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS -> PostTypeBottomSheetFragment().show(supportFragmentManager, null)
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH -> refreshCurrentTab()
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> changeSortType()
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT -> PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH -> startActivity(Intent(this, SearchActivity::class.java))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> showDestinationDialog(subreddit = true)
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> showDestinationDialog(subreddit = false)
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> currentPostFragment()?.hideReadPosts()
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> currentPostFragment()?.filterPosts()
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED -> startActivity(postsIntent(PostPagingSource.USER_WHERE_UPVOTED))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> startActivity(postsIntent(PostPagingSource.USER_WHERE_DOWNVOTED))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN -> startActivity(postsIntent(PostPagingSource.USER_WHERE_HIDDEN))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED -> startActivity(Intent(this, AccountSavedThingActivity::class.java))
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT -> toggleThumbnails()
            else -> onLongPress()
        }
    }

    private fun optionIcon(option: Int) = when (option) {
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS -> R.drawable.ic_subscriptions_bottom_app_bar_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS -> R.drawable.ic_multi_reddit_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX -> R.drawable.ic_inbox_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE -> R.drawable.ic_account_circle_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS -> R.drawable.ic_add_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH -> R.drawable.ic_refresh_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> R.drawable.ic_sort_toolbar_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT -> R.drawable.ic_post_layout_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH -> R.drawable.ic_search_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> R.drawable.ic_subreddit_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> R.drawable.ic_user_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> R.drawable.ic_hide_read_posts_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> R.drawable.ic_filter_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED -> R.drawable.ic_arrow_upward_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> R.drawable.ic_arrow_downward_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN -> R.drawable.ic_lock_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED -> R.drawable.ic_bookmarks_day_night_24dp
        Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT -> R.drawable.ic_thumbnail_left_day_night_24dp
        else -> R.drawable.ic_keyboard_double_arrow_up_day_night_24dp
    }

    fun setBottomAppBarContentDescription(view: View, option: Int) {
        val description = when (option) {
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS -> R.string.content_description_subscriptions
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS -> R.string.content_description_multireddits
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX -> R.string.content_description_inbox
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE -> R.string.content_description_profile
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS -> R.string.content_description_submit_post
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH -> R.string.content_description_refresh
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> R.string.content_description_change_sort_type
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT -> R.string.content_description_change_post_layout
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH -> R.string.content_description_search
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> R.string.content_description_go_to_subreddit
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> R.string.content_description_go_to_user
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> R.string.content_description_hide_read_posts
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> R.string.content_description_filter_posts
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED -> R.string.content_description_upvoted
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> R.string.content_description_downvoted
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN -> R.string.content_description_hidden
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED -> R.string.content_description_saved
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT -> R.string.bottom_app_bar_option_toggle_thumbnail_side
            else -> R.string.content_description_go_to_top
        }
        view.contentDescription = getString(description)
    }

    @ExperimentalBadgeUtils
    private fun bindBottomAppBar() {
        if (isFinishing || isDestroyed) return
        val fab = navigationWrapper.floatingActionButton
        if (showBottomAppBar) {
            bindNavigationActions()
        } else {
            (fab.layoutParams as? CoordinatorLayout.LayoutParams)?.let {
                it.anchorId = View.NO_ID
                it.gravity = Gravity.END or Gravity.BOTTOM
                fab.layoutParams = it
            }
        }
        val selected = fabAction(mBottomAppBarSharedPreference.getInt(
            Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB, Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS
        ))
        val action = if (anonymous && (selected == Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS ||
                selected == Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS)
        ) Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS else selected
        fab.setImageResource(optionIcon(action))
        setBottomAppBarContentDescription(fab, action)
        fab.setOnClickListener { bottomAppBarOptionAction(action) }
        fab.setOnLongClickListener {
            FABMoreOptionsBottomSheetFragment().apply {
                arguments = Bundle().apply { putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, anonymous) }
            }.show(supportFragmentManager, null)
            true
        }
        fab.visibility = if (hideFab) View.GONE else View.VISIBLE
        navigationWrapper.setInboxCount(this, InboxCount.get(mCurrentAccountSharedPreferences))
    }

    private fun bindNavigationActions() {
        val prefs = mBottomAppBarSharedPreference
        val compact = prefs.getInt(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_COUNT, 4) == 2
        val first = prefs.getInt(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_1, Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS)
        val second = prefs.getInt(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_2, Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS)
        val options = if (compact) intArrayOf(first, second) else intArrayOf(
            first, second,
            prefs.getInt(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_3,
                if (anonymous) Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH else Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX),
            prefs.getInt(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_4,
                if (anonymous) Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE else Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE)
        )
        navigationWrapper.bindOptionDrawableResource(*IntArray(options.size) { optionIcon(options[it]) })
        navigationWrapper.bindOptions(*options)
        val rail = navigationWrapper.navigationRailView
        if (rail != null) {
            val ids = intArrayOf(R.id.navigation_rail_option_1, R.id.navigation_rail_option_2,
                R.id.navigation_rail_option_3, R.id.navigation_rail_option_4)
            rail.setOnItemSelectedListener { item ->
                val option = options.getOrNull(ids.indexOf(item.itemId)) ?: return@setOnItemSelectedListener false
                bottomAppBarOptionAction(option)
                true
            }
            return
        }
        val buttons = with(navigationWrapper) {
            if (compact) arrayOf(option2BottomAppBar, option4BottomAppBar)
            else arrayOf(option1BottomAppBar, option2BottomAppBar, option3BottomAppBar, option4BottomAppBar)
        }
        buttons.forEachIndexed { index, button ->
            if (button == null) return@forEachIndexed
            val option = options[index]
            button.setOnClickListener { bottomAppBarOptionAction(option) }
            if (option == Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE) {
                button.setOnLongClickListener {
                    binding.drawerLayout.open()
                    if (!mSecuritySharedPreferences.getBoolean(
                            Keys.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER, false
                        )
                    ) adapter?.openAccountManagementPage()
                    true
                }
            } else {
                button.setOnLongClickListener(null)
                button.isLongClickable = false
            }
            setBottomAppBarContentDescription(button, option)
        }
    }

    private fun userIntent(name: String) = Intent(this, ViewUserDetailActivity::class.java)
        .putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)

    private fun subredditIntent(name: String) = Intent(this, ViewSubredditDetailActivity::class.java)
        .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name)

    private fun multiRedditIntent() = Intent(this, SubscribedThingListingActivity::class.java)
        .putExtra(SubscribedThingListingActivity.EXTRA_SHOW_MULTIREDDITS, true)

    private fun postsIntent(where: String) = Intent(this, AccountPostsActivity::class.java)
        .putExtra(AccountPostsActivity.EXTRA_USER_WHERE, where)

    private fun anonymousHistory(type: Int) = Intent(this, HistoryActivity::class.java)
        .putExtra(HistoryActivity.EXTRA_READ_POST_TYPE, type)

    private fun toggleThumbnails() {
        val key = Keys.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT
        val enabled = !mSharedPreferences.getBoolean(key, false)
        mSharedPreferences.edit().putBoolean(key, enabled).apply()
        EventBus.getDefault().post(ShowThumbnailOnTheLeftInCompactLayoutEvent(enabled))
    }

    private fun restartMain() {
        if (isDestroyed || isFinishing) return
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun openDrawerItem(stringId: Int) {
        when (stringId) {
            R.string.profile -> startActivity(userIntent(accountName))
            R.string.subscriptions -> startActivity(Intent(this, SubscribedThingListingActivity::class.java))
            R.string.multi_reddit -> startActivity(multiRedditIntent())
            R.string.history -> startActivity(Intent(this, HistoryActivity::class.java))
            R.string.recently_visited -> startActivity(Intent(this, RecentlyVisitedActivity::class.java))
            R.string.upvoted -> startActivity(
                if (anonymous) anonymousHistory(ReadPostType.ANONYMOUS_UPVOTED_POSTS)
                else postsIntent(PostPagingSource.USER_WHERE_UPVOTED)
            )
            R.string.downvoted -> startActivity(
                if (anonymous) anonymousHistory(ReadPostType.ANONYMOUS_DOWNVOTED_POSTS)
                else postsIntent(PostPagingSource.USER_WHERE_DOWNVOTED)
            )
            R.string.hidden -> startActivity(
                if (anonymous) anonymousHistory(ReadPostType.ANONYMOUS_HIDDEN_POSTS)
                else postsIntent(PostPagingSource.USER_WHERE_HIDDEN)
            )
            R.string.account_saved_thing_activity_label -> startActivity(
                if (anonymous) anonymousHistory(ReadPostType.ANONYMOUS_SAVED_POSTS)
                else Intent(this, AccountSavedThingActivity::class.java)
            )
            R.string.reminders -> startActivity(Intent(this, ReminderListingActivity::class.java))
            R.string.mod_mail -> startActivity(Intent(this, ModMailActivity::class.java))
            R.string.light_theme, R.string.dark_theme -> {
                val dark = stringId == R.string.dark_theme
                mSharedPreferences.edit().putString(Keys.THEME_KEY, if (dark) Keys.THEME_DARK else Keys.THEME_LIGHT).apply()
                AppCompatDelegate.setDefaultNightMode(if (dark) MODE_NIGHT_YES else MODE_NIGHT_NO)
                customThemeWrapper.themeType = when {
                    !dark -> CustomThemeSharedPreferencesUtils.LIGHT
                    mSharedPreferences.getBoolean(Keys.AMOLED_DARK_KEY, false) -> CustomThemeSharedPreferencesUtils.AMOLED
                    else -> CustomThemeSharedPreferencesUtils.DARK
                }
            }
            R.string.enable_nsfw, R.string.disable_nsfw -> {
                val enabled = stringId == R.string.enable_nsfw
                mNsfwAndSpoilerSharedPreferences.edit().putBoolean(AccountScope.key(accountName, Keys.NSFW_BASE), enabled).apply()
                EventBus.getDefault().post(ChangeNSFWEvent(enabled))
            }
            R.string.settings_show_thumbnail_on_the_left_in_compact_layout -> toggleThumbnails()
            R.string.enable_resume_where_i_left_off -> {
                val enabled = !mSharedPreferences.getBoolean(Keys.RESUME_WHERE_I_LEFT_OFF, false)
                mSharedPreferences.edit().putBoolean(Keys.RESUME_WHERE_I_LEFT_OFF, enabled).apply()
                if (!enabled) {
                    val context = applicationContext
                    lifecycleScope.launch(Dispatchers.IO) { ResumeState.clear(context) }
                }
            }
            R.string.settings -> startActivity(Intent(this, SettingsActivity::class.java))
            R.string.add_account -> {
                val prefs = getSharedPreferences(Keys.DEFAULT_PREFERENCES_FILE, Context.MODE_PRIVATE)
                val defaultId = getString(R.string.default_client_id)
                if (prefs.getBoolean(Keys.ENABLE_API_KEY_OVERRIDES_PREF_KEY, false) &&
                    prefs.getString(Keys.CLIENT_ID_PREF_KEY, defaultId) == defaultId
                ) {
                    MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
                        .setMessage(R.string.set_client_id_dialog_message)
                        .setPositiveButton(R.string.ok, null)
                        .show()
                } else {
                    startActivity(Intent(this, LoginActivity::class.java))
                }
            }
            R.string.anonymous_account, R.string.log_out -> AccountManagement.switchToAnonymousMode(
                this, mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                mExecutor, mHandler, stringId == R.string.log_out, ::restartMain
            )
            R.string.web_login -> startActivity(RedditWebSignInActivity.intent(this, accountName))
            R.string.web_log_out -> WebLogin.logOut(this, mRedditWebTokens, accountName)
        }
        binding.drawerLayout.closeDrawers()
    }

    private val drawerActions = object : NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener {
        override fun onMenuClick(stringId: Int) = openDrawerItem(stringId)

        override fun onSubscribedSubredditClick(subredditName: String) {
            startActivity(subredditIntent(subredditName))
        }

        override fun onAccountClick(accountName: String) {
            AccountManagement.switchAccount(
                mRedditDataRoomDatabase, mCurrentAccountSharedPreferences, mExecutor, mHandler, accountName
            ) { restartMain() }
        }

        override fun onAccountLongClick(accountName: String) {
            MaterialAlertDialogBuilder(this@MainActivity, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.log_out)
                .setMessage(accountName)
                .setPositiveButton(R.string.yes) { _, _ ->
                    AccountManagement.removeAccount(this@MainActivity, mRedditDataRoomDatabase, mExecutor, accountName)
                }
                .setNegativeButton(R.string.no, null)
                .show()
        }

        override fun onMenuLongClick(stringId: Int) {
            if (stringId == R.string.add_account) {
                startActivity(Intent(this@MainActivity, LoginActivity::class.java))
                binding.drawerLayout.closeDrawers()
            }
        }
    }

    @ExperimentalBadgeUtils
    private fun bindNavigationDrawerAndTabs() {
        val drawer = NavigationDrawerRecyclerViewMergedAdapter(
            this, mSharedPreferences, mNsfwAndSpoilerSharedPreferences, mNavigationDrawerSharedPreferences,
            mSecuritySharedPreferences, customThemeWrapper, accountName,
            RecordRecentlyVisited.isEnabled(accountName, mRecentlyVisitedSharedPreferences), drawerActions
        )
        adapter = drawer
        InboxCount.liveData(mCurrentAccountSharedPreferences).observe(this) {
            drawer.setInboxCount(it)
            navigationWrapper.setInboxCount(this, it)
        }
        WebLogin.preferences(this).booleanLiveData(WebLogin.key(accountName), false).observe(this, drawer::setWebLoggedIn)
        mRecentlyVisitedSharedPreferences.booleanLiveData(AccountScope.key(accountName, Keys.RECENTLY_VISITED_ENABLED_BASE), false)
            .observe(this, drawer::setShowRecentlyVisited)
        mSharedPreferences.booleanLiveData(Keys.RESUME_WHERE_I_LEFT_OFF, false).observe(this, drawer::setResumeWhereILeftOff)
        binding.navDrawerRecyclerViewMainActivity.layoutManager = LinearLayoutManagerBugFixed(this)
        binding.navDrawerRecyclerViewMainActivity.adapter = drawer.getConcatAdapter()

        tabsEnabled = mMainActivityTabsSharedPreferences.getBoolean(AccountScope.key(accountName, Keys.MAIN_PAGE_SHOW_TAB_NAMES), true)
        val pages = SectionsPagerAdapter(MainPageTabsUtils.load(mMainActivityTabsSharedPreferences, accountName))
        sectionsPagerAdapter = pages
        pager.adapter = pages
        applyResumeTab()
        pager.isUserInputEnabled = !disableSwipingBetweenTabs
        if (tabsEnabled) {
            tabLayoutMediator = TabLayoutMediator(tabs, pager, false) { tab, position ->
                val page = pages.pageAt(position)
                tab.tag = page?.key.orEmpty()
                Utils.setTitleWithCustomFontToTab(typeface, tab, page?.title.orEmpty())
            }.also { it.attach() }
            anchorTabStripToSelectedTab()
            tabs.addOnTabSelectedListener(tabListener)
        } else {
            tabs.visibility = View.GONE
        }
        pager.registerOnPageChangeCallback(pageListener)
        fixViewPager2Sensitivity(pager)
        handleGoHomeIntent(intent)
        loadSubscriptions()
        loadMultiReddits()
        observeFeeds(pages, drawer)
        loadUserData()
        markMessageRead()
    }

    private val tabListener = object : TabLayout.OnTabSelectedListener {
        private var lastClick = 0L
        private var lastPosition = -1

        override fun onTabSelected(tab: TabLayout.Tab) = handleClick(tab.position)
        override fun onTabUnselected(tab: TabLayout.Tab) {}
        override fun onTabReselected(tab: TabLayout.Tab) = handleClick(tab.position)

        private fun handleClick(position: Int) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (position == lastPosition && now - lastClick < 300) {
                scrollTabToTop(position)
                lastPosition = -1
            } else {
                lastClick = now
                lastPosition = position
            }
        }
    }

    private val pageListener = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            if (!keepBottomBarHiddenOnRestore) {
                if (showBottomAppBar) navigationWrapper.showNavigation()
                if (!hideFab) navigationWrapper.showFab()
            }
            displaySortType()
            ResumeState.noteStateChanged(this@MainActivity)
        }
    }

    private fun observeFeeds(pages: SectionsPagerAdapter, drawer: NavigationDrawerRecyclerViewMergedAdapter) {
        val db = mRedditDataRoomDatabase
        multiRedditViewModel = ViewModelProvider(this, MultiRedditViewModel.Factory(db, accountName))[MultiRedditViewModel::class.java]
        followedMultiRedditViewModel = ViewModelProvider(this, MultiRedditViewModel.Factory(db, accountName, true))[
            "followed_multireddits", MultiRedditViewModel::class.java
        ]
        fun observeMultiReddits(model: MultiRedditViewModel, favorites: Int, others: Int) {
            if (pages.isEnabled(favorites)) {
                model.allFavoriteMultiReddits.observe(this) {
                    pages.updateSource(favorites, MainPageTabsUtils.fromMultiReddits(it, favorites))
                }
            }
            if (pages.isEnabled(others)) {
                model.allMultiReddits.observe(this) { feeds ->
                    pages.updateSource(others, MainPageTabsUtils.fromMultiReddits(MainPageTabsUtils.excludeFavoriteMultiReddits(feeds), others))
                }
            }
        }
        observeMultiReddits(multiRedditViewModel,
            Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS, Keys.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS)
        observeMultiReddits(followedMultiRedditViewModel,
            Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS, Keys.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS)

        subscribedSubredditViewModel = ViewModelProvider(
            this, SubscribedSubredditViewModel.Factory(db, accountName)
        )[SubscribedSubredditViewModel::class.java]
        subscribedSubredditViewModel.allSubscribedSubreddits.observe(this) { subs ->
            drawer.setSubscribedSubreddits(subs)
            val source = Keys.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS
            if (pages.isEnabled(source)) {
                pages.updateSource(source, MainPageTabsUtils.fromSubreddits(MainPageTabsUtils.excludeFavoriteSubscribedSubreddits(subs), source))
            }
        }
        subscribedSubredditViewModel.allFavoriteSubscribedSubreddits.observe(this) { subs ->
            drawer.setFavoriteSubscribedSubreddits(subs)
            val source = Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS
            if (pages.isEnabled(source)) pages.updateSource(source, MainPageTabsUtils.fromSubreddits(subs, source))
        }
        accountViewModel = ViewModelProvider(this, AccountViewModel.Factory(mExecutor, db))[AccountViewModel::class.java]
        accountViewModel.accountsExceptCurrentAccountLiveData.observe(this, drawer::changeAccountsDataset)
        accountViewModel.currentAccountLiveData.observe(this) { account ->
            account?.let { drawer.updateAccountInfo(it.profileImageUrl, it.bannerImageUrl, it.karma) }
        }
    }

    private fun markMessageRead() {
        if (anonymous) return
        val fullname = messageFullname ?: return
        val token = accessToken ?: return
        messageFullname = null
        ReadMessage.readMessage(mOauthRetrofit, token, fullname, object : ReadMessage.ReadMessageListener {
            override fun readSuccess() {
                if (!isDestroyed) InboxCount.decrement(mCurrentAccountSharedPreferences)
            }
            override fun readFailed() {}
        })
    }

    private fun persistFeedData(block: suspend () -> Unit) {
        lifecycleScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainActivity", "Could not save feed data", e)
            }
        }
    }

    private fun loadSubscriptions() {
        if (anonymous || fetchSubscriptionsSuccess) return
        val token = accessToken ?: return
        FetchSubscribedThing.fetchSubscribedThing(
            mExecutor, mHandler, mOauthRetrofit, token, accountName, null, arrayListOf(), arrayListOf(), arrayListOf(),
            object : FetchSubscribedThing.FetchSubscribedThingListener {
                override fun onFetchSubscribedThingSuccess(
                    subscribedSubredditData: ArrayList<SubscribedSubredditData>,
                    subscribedUserData: ArrayList<SubscribedUserData>,
                    subredditData: ArrayList<SubredditData>
                ) {
                    persistFeedData {
                        InsertSubscribedThings.insertSubscribedThings(
                            mRedditDataRoomDatabase, accountName, subscribedSubredditData, subscribedUserData, subredditData
                        )
                        mCurrentAccountSharedPreferences.edit()
                            .putLong(Keys.SUBSCRIBED_THINGS_SYNC_TIME, System.currentTimeMillis()).apply()
                        fetchSubscriptionsSuccess = true
                    }
                }

                override fun onFetchSubscribedThingFail() {
                    fetchSubscriptionsSuccess = false
                }
            }
        )
    }

    private fun loadMultiReddits() {
        if (anonymous || fetchMultiredditsSuccess) return
        val token = accessToken ?: return
        FetchMyMultiReddits.fetchMyMultiReddits(
            mExecutor, mHandler, mOauthRetrofit, token,
            object : FetchMyMultiReddits.FetchMyMultiRedditsListener {
                override fun success(multiReddits: ArrayList<MultiReddit>) {
                    persistFeedData {
                        InsertMultireddit.insertMultireddits(mRedditDataRoomDatabase, multiReddits, accountName)
                        fetchMultiredditsSuccess = true
                    }
                }

                override fun failed() {
                    fetchMultiredditsSuccess = false
                }
            }
        )
    }

    private fun loadUserData() {
        if (anonymous || fetchUserInfoSuccess) return
        val token = accessToken ?: return
        FetchUserData.fetchUserData(
            mExecutor, mHandler, mRedditDataRoomDatabase, mOauthRetrofit, null, token, accountName,
            object : FetchUserData.FetchUserDataListener {
                override fun onFetchUserDataSuccess(userData: UserData) {
                    if (isDestroyed || isFinishing) return
                    accountName = userData.name
                    fetchUserInfoSuccess = true
                    adapter?.setIsMod(userData.isMod)
                    FetchMessage.fetchUnreadMessagesCount(
                        mExecutor, mHandler, mOauthRetrofit, token,
                        object : FetchMessage.FetchUnreadMessagesCountListener {
                            override fun fetchSuccess(unreadCount: Int) {
                                if (!isDestroyed) InboxCount.set(mCurrentAccountSharedPreferences, unreadCount)
                            }
                            override fun fetchFailed() {}
                        }
                    )
                }

                override fun onFetchUserDataFailed() {
                    fetchUserInfoSuccess = false
                }
            }
        )
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_activity, menu)
        return applyMenuItemTheme(menu)
    }

    private fun changeSortType() {
        val fragment = currentPostFragment() ?: return
        SortTypeBottomSheetFragment.getNewInstance(
            fragment.getPostType() != PostType.FRONT_PAGE, fragment.getSortType()
        ).show(supportFragmentManager, null)
    }

    private fun openClipboardRedditLink() {
        val manager = ContextCompat.getSystemService(this, ClipboardManager::class.java)
        val item = manager?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
        val url = RedditLinkUtils.redditLinkOrNull(item?.text?.toString() ?: item?.uri?.toString())
        if (url == null) {
            Toast.makeText(this, R.string.clipboard_no_reddit_link, Toast.LENGTH_SHORT).show()
        } else {
            startActivity(Intent(this, LinkResolverActivity::class.java).setData(Uri.parse(url)))
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_search_main_activity -> startActivity(Intent(this, SearchActivity::class.java))
            R.id.action_sort_main_activity -> changeSortType()
            R.id.action_refresh_main_activity -> {
                refreshCurrentTab()
                fetchUserInfoSuccess = false
                loadUserData()
            }
            R.id.action_change_post_layout_main_activity -> PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            R.id.action_open_clipboard_reddit_link_main_activity -> openClipboardRedditLink()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        currentPostFragment()?.handleKeyDown(keyCode) == true || super.onKeyDown(keyCode, event)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(FETCH_USER_INFO_STATE, fetchUserInfoSuccess)
        outState.putBoolean(FETCH_SUBSCRIPTIONS_STATE, fetchSubscriptionsSuccess)
        outState.putBoolean(FETCH_MULTIREDDITS_STATE, fetchMultiredditsSuccess)
        outState.putBoolean(DRAWER_ON_ACCOUNT_SWITCH_STATE, drawerOnAccountSwitch)
        outState.putString(MESSAGE_FULLNAME_STATE, messageFullname)
        outState.putString(NEW_ACCOUNT_NAME_STATE, newAccountName)
        outState.putBoolean(APP_BAR_COLLAPSED_STATE, appBarCollapsed)
        navigationWrapper.bottomAppBar?.let { bottomBarHidden = it.translationY > 0f }
        outState.putBoolean(BOTTOM_APP_BAR_HIDDEN_STATE, bottomBarHidden)
    }

    @ExperimentalBadgeUtils
    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        autocompleteJob?.cancel()
        subredditOrUserDialog?.dismiss()
        tabLayoutMediator?.detach()
        tabs.removeOnTabSelectedListener(tabListener)
        pager.unregisterOnPageChangeCallback(pageListener)
        binding.drawerLayout.removeDrawerListener(drawerListener)
        binding.drawerLayout.removeDrawerListener(drawerToggle)
        bar.appbarLayoutMainActivity.removeOnOffsetChangedListener(collapseListener)
        navigationWrapper.setInboxCount(this, 0)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        super.onDestroy()
    }

    override fun sortTypeSelected(sortType: SortType) {
        currentPostFragment()?.changeSortType(sortType)
        displaySortType()
    }

    override fun sortTypeSelected(sortType: String) {
        SortTimeBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType) }
        }.show(supportFragmentManager, null)
    }

    override fun postTypeSelected(postType: Int) {
        val destination = when (postType) {
            PostTypeBottomSheetFragment.TYPE_TEXT -> PostTextActivity::class.java
            PostTypeBottomSheetFragment.TYPE_LINK -> PostLinkActivity::class.java
            PostTypeBottomSheetFragment.TYPE_IMAGE -> PostImageActivity::class.java
            PostTypeBottomSheetFragment.TYPE_VIDEO -> PostVideoActivity::class.java
            PostTypeBottomSheetFragment.TYPE_GALLERY -> PostGalleryActivity::class.java
            PostTypeBottomSheetFragment.TYPE_POLL -> PostPollActivity::class.java
            else -> return
        }
        startActivity(Intent(this, destination))
    }

    override fun postLayoutSelected(postLayout: Int) {
        currentPostFragment()?.changePostLayout(postLayout)
    }

    override fun contentScrollUp() {
        if (!::navigationWrapper.isInitialized || keepBottomBarHiddenOnRestore || (showBottomAppBar && lockBottomAppBar)) return
        if (showBottomAppBar) {
            navigationWrapper.showNavigation()
            if (navigationWrapper.bottomAppBar != null) bottomBarHidden = false
        }
        if (!hideFab) navigationWrapper.showFab()
    }

    override fun contentScrollDown() {
        if (!::navigationWrapper.isInitialized || (showBottomAppBar && lockBottomAppBar)) return
        if (!hideFab) navigationWrapper.hideFab()
        if (showBottomAppBar) {
            navigationWrapper.hideNavigation()
            if (navigationWrapper.bottomAppBar != null) bottomBarHidden = true
        }
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (javaClass.name != event.excludeActivityClassName) finish()
    }

    @Subscribe
    fun onChangeNSFWEvent(event: ChangeNSFWEvent) {
        val pages = sectionsPagerAdapter
        if (pages != null) {
            for (position in 0 until pages.itemCount) {
                (pages.fragmentAt(position) as? PostFragment)?.changeNSFW(event.nsfw)
            }
        }
        adapter?.setNSFWEnabled(event.nsfw)
    }

    @Subscribe
    fun onShowThumbnailOnTheLeftInCompactLayoutEvent(event: ShowThumbnailOnTheLeftInCompactLayoutEvent) {
        adapter?.setShowThumbnailOnTheLeft(event.showThumbnailOnTheLeftInCompactLayout)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onRecreateActivityEvent(event: RecreateActivityEvent) {
        ActivityCompat.recreate(this)
    }

    @Subscribe
    fun onChangeLockBottomAppBar(event: ChangeLockBottomAppBarEvent) {
        lockBottomAppBar = event.lockBottomAppBar
    }

    @Subscribe
    fun onChangeDisableSwipingBetweenTabsEvent(event: ChangeDisableSwipingBetweenTabsEvent) {
        disableSwipingBetweenTabs = event.disableSwipingBetweenTabs
        pager.isUserInputEnabled = !disableSwipingBetweenTabs
    }

    @Subscribe
    fun onChangeRequireAuthToAccountSectionEvent(event: ChangeRequireAuthToAccountSectionEvent) {
        adapter?.setRequireAuthToAccountSection(event.requireAuthToAccountSection)
    }

    @Subscribe
    fun onChangeShowAvatarOnTheRightInTheNavigationDrawerEvent(event: ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent) {
        val drawer = adapter ?: return
        drawer.setShowAvatarOnTheRightInTheNavigationDrawer(event.showAvatarOnTheRightInTheNavigationDrawer)
        val list = binding.navDrawerRecyclerViewMainActivity
        val manager = list.layoutManager
        val position = (manager as? LinearLayoutManagerBugFixed)?.findFirstVisibleItemPosition() ?: -1
        list.adapter = null
        list.layoutManager = null
        list.adapter = drawer.getConcatAdapter()
        list.layoutManager = manager
        if (position > 0) list.scrollToPosition(position)
    }

    @Subscribe
    fun onChangeHideKarmaEvent(event: ChangeHideKarmaEvent) {
        adapter?.setHideKarma(event.hideKarma)
    }

    @Subscribe
    fun onChangeNavigationDrawerSectionsEvent(event: ChangeNavigationDrawerSectionsEvent) {
        adapter?.refreshNavigationDrawerSections(mNavigationDrawerSharedPreferences)
    }

    @ExperimentalBadgeUtils
    @Subscribe
    fun onChangeBottomAppBarEvent(event: ChangeBottomAppBarEvent) {
        bindBottomAppBar()
    }

    @Subscribe
    fun onChangeHideFabInPostFeed(event: ChangeHideFabInPostFeedEvent) {
        hideFab = event.hideFabInPostFeed
        navigationWrapper.floatingActionButton.visibility = if (hideFab) View.GONE else View.VISIBLE
    }

    @Subscribe
    fun onNewUserLoggedInEvent(event: NewUserLoggedInEvent) {
        restartMain()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleGoHomeIntent(intent)
    }

    private fun isPlainLaunch(intent: Intent?): Boolean {
        val action = intent?.action
        return (action == null || action == Intent.ACTION_MAIN) && intent?.extras?.isEmpty != false
    }

    private fun replayResumedStack(): Boolean {
        val above = ResumeState.buildRestoreIntents(this)
        if (above.isNullOrEmpty()) return false
        return try {
            startActivities(above)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            ResumeState.endReplay()
            Log.e("MainActivity", "Could not replay the resumed stack", e)
            false
        }
    }

    private fun reHideBottomBarAfterLayout() {
        // Restoring scroll and selecting a page both normally show navigation. Suppress those
        // callbacks until the restored feed has had a chance to settle.
        keepBottomBarHiddenOnRestore = true
        binding.root.post {
            if (!isDestroyed) {
                navigationWrapper.bottomAppBar?.performHide(false)
                navigationWrapper.hideFab()
            }
        }
        lifecycleScope.launch {
            delay(800)
            keepBottomBarHiddenOnRestore = false
        }
    }

    override fun saveResumeState(out: Bundle) {
        val pages = sectionsPagerAdapter ?: return
        val key = pages.pageAt(pager.currentItem)?.key ?: return
        val captured = currentPostFragment()?.captureResumeState(out) == true
        // Do not overwrite the last good feed snapshot with a temporarily empty page.
        if (!captured && key == lastCapturedTabKey) return
        out.putString(STATE_RESUME_TAB_KEY, key)
        out.putBoolean(STATE_RESUME_BOTTOM_BAR_HIDDEN, bottomBarHidden)
        lastCapturedTabKey = if (captured) key else null
        if (captured) saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeTabKey = state.getString(STATE_RESUME_TAB_KEY)
        resumeFeed.read(state)
        lastCapturedTabKey = if (resumeFeed.isPending()) resumeTabKey else null
        if (state.getBoolean(STATE_RESUME_BOTTOM_BAR_HIDDEN)) {
            bottomBarHidden = true
            reHideBottomBarAfterLayout()
        }
        restoreResumeAppBarOffset(state, bar.appbarLayoutMainActivity, pager)
    }

    private fun applyResumeTab() {
        if (resumeTabApplied) return
        val key = resumeTabKey ?: return
        val position = sectionsPagerAdapter?.positionOf(key) ?: return
        if (position < 0) return
        resumeTabApplied = true
        pager.setCurrentItem(position, false)
    }

    private fun anchorTabStripToSelectedTab() {
        OneShotPreDrawListener.add(tabs) {
            tabs.setScrollPosition(pager.currentItem, 0f, false, false)
        }
    }

    private fun handleGoHomeIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_GO_HOME, false) == true) {
            pager.setCurrentItem(0, false)
            intent.removeExtra(EXTRA_GO_HOME)
        }
    }

    private fun currentPostFragment() = sectionsPagerAdapter?.fragmentAt(pager.currentItem) as? PostFragment

    private fun refreshCurrentTab() {
        when (val fragment = sectionsPagerAdapter?.fragmentAt(pager.currentItem)) {
            is PostFragment -> fragment.refresh()
            is CommentsListingFragment -> fragment.refresh()
        }
    }

    private fun scrollTabToTop(position: Int) {
        when (val fragment = sectionsPagerAdapter?.fragmentAt(position)) {
            is PostFragment -> fragment.goBackToTop()
            is CommentsListingFragment -> fragment.goBackToTop()
        }
    }

    override fun onLongPress() {
        if (sectionsPagerAdapter != null) scrollTabToTop(pager.currentItem)
    }

    override fun displaySortType() {
        currentPostFragment()?.let { Utils.displaySortTypeInToolbar(it.getSortType(), bar.toolbar) }
    }

    private fun showDestinationDialog(subreddit: Boolean) {
        val root = layoutInflater.inflate(R.layout.dialog_go_to_thing_edit_text, bar.coordinatorLayoutMainActivity, false)
        val input = root.findViewById<TextInputEditText>(R.id.text_input_edit_text_go_to_thing_edit_text) ?: return
        fun open(name: String) {
            Utils.hideKeyboard(this)
            startActivity(if (subreddit) subredditIntent(name) else userIntent(name))
            subredditOrUserDialog?.dismiss()
        }
        if (subreddit) {
            val results = root.findViewById<RecyclerView>(R.id.recycler_view_go_to_thing_edit_text)
            val suggestions = SubredditAutocompleteRecyclerViewAdapter(this, customThemeWrapper) { open(it.name) }
            results?.adapter = suggestions
            val nsfw = mNsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(accountName, Keys.NSFW_BASE), false)
            input.doAfterTextChanged { editable ->
                autocompleteJob?.cancel()
                val query = editable?.toString()?.trim().orEmpty()
                if (query.isEmpty()) {
                    suggestions.setSubreddits(emptyList())
                } else {
                    autocompleteJob = lifecycleScope.launch {
                        delay(500)
                        suggestions.setSubreddits(fetchSuggestions(query, nsfw))
                    }
                }
            }
        }
        input.requestFocus()
        Utils.showKeyboard(this, mHandler, input)
        input.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            open(input.text?.toString()?.trim().orEmpty())
            true
        }
        subredditOrUserDialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(if (subreddit) R.string.go_to_subreddit else R.string.go_to_user)
            .setView(root)
            .setPositiveButton(R.string.ok) { _, _ -> open(input.text?.toString()?.trim().orEmpty()) }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener {
                autocompleteJob?.cancel()
                subredditOrUserDialog = null
                Utils.hideKeyboard(this)
            }
            .show()
    }

    private suspend fun fetchSuggestions(query: String, nsfw: Boolean): List<SubredditData> {
        val retrofit = if (anonymous) mRetrofit else mOauthRetrofit
        val headers = if (anonymous) emptyMap() else APIUtils.getOAuthHeader(accessToken ?: return emptyList())
        val response = try {
            retrofit.create(RedditAPI::class.java).subredditAutocomplete(headers, query, nsfw).awaitResponse()
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            return emptyList()
        }
        val body = response.body() ?: return emptyList()
        return suspendCancellableCoroutine { continuation ->
            ParseSubredditData.parseSubredditListingData(mExecutor, mHandler, body, nsfw,
                object : ParseSubredditData.ParseSubredditListingDataListener {
                    override fun onParseSubredditListingDataSuccess(subredditData: ArrayList<SubredditData>, after: String) {
                        continuation.resume(subredditData)
                    }

                    override fun onParseSubredditListingDataFail() {
                        continuation.resume(emptyList())
                    }
                }
            )
        }
    }

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.id, ReadPostType.READ_POSTS, limit)
    }

    private data class ResolvedTab(val postType: Int, val name: String, val title: String) {
        val key = MainPageTabsUtils.userKey(postType, name)
        val id = MainPageTabsUtils.stableTabId(key)
    }

    private inner class SectionsPagerAdapter(
        private val tabInputs: List<MainPageTabInput>
    ) : FragmentStateAdapter(this@MainActivity) {
        private val enabled = buildSet {
            if (!tabsEnabled) return@buildSet
            fun include(source: Int, key: String) {
                if (mMainActivityTabsSharedPreferences.getBoolean(AccountScope.key(accountName, key), false)) add(source)
            }
            include(Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS, Keys.MAIN_PAGE_SHOW_FAVORITE_MULTIREDDITS)
            include(Keys.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS, Keys.MAIN_PAGE_SHOW_MULTIREDDITS)
            include(Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS, Keys.MAIN_PAGE_SHOW_FAVORITE_SUBSCRIBED_SUBREDDITS)
            include(Keys.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS, Keys.MAIN_PAGE_SHOW_SUBSCRIBED_SUBREDDITS)
            include(Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS, Keys.MAIN_PAGE_SHOW_FAVORITE_USERS_MULTIREDDITS)
            include(Keys.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS, Keys.MAIN_PAGE_SHOW_USERS_MULTIREDDITS)
        }
        // An absent group is still loading. A loaded group can legitimately be empty.
        private val live = mutableMapOf<Int, List<MainPageTabInput>>()
        private var resolved = resolvePages()

        fun isEnabled(source: Int) = source in enabled
        fun pageAt(position: Int) = resolved.getOrNull(position)
        fun positionOf(key: String) = resolved.indexOfFirst { it.key == key }

        override fun getItemCount() = resolved.size
        override fun getItemId(position: Int) = pageAt(position)?.id ?: RecyclerView.NO_ID
        override fun containsItem(itemId: Long) = resolved.any { it.id == itemId }

        fun fragmentAt(position: Int): Fragment? {
            val page = pageAt(position) ?: return null
            return supportFragmentManager.findFragmentByTag("f${page.id}")
        }

        override fun createFragment(position: Int): Fragment {
            val page = pageAt(position) ?: ResolvedTab(Keys.MAIN_PAGE_TAB_POST_TYPE_POPULAR, "", "")
            val fragment = buildPostFragment(page.postType, page.name)
            if (page.key == resumeTabKey) fragment.arguments?.let(resumeFeed::applyTo)
            return fragment
        }

        private fun resolvePages(): List<ResolvedTab> {
            val inputs = if (tabsEnabled) MainPageTabsUtils.merge(tabInputs, live, enabled)
                else listOf(MainPageTabsUtils.singlePage(tabInputs))
            return inputs.map { ResolvedTab(it.postType, it.name, MainPageTabsUtils.getEffectiveTabLabel(this@MainActivity, it)) }
        }

        fun updateSource(source: Int, items: List<MainPageTabInput>) {
            live[source] = items
            val updated = resolvePages()
            if (updated == resolved) return
            val position = pager.currentItem
            val key = pageAt(position)?.key
            val selected = selectedTabKey()
            resolved = updated
            notifyDataSetChanged()
            if (tabLayoutMediator != null) syncTabStrip(updated)
            if (key != null) {
                val target = positionOf(key).coerceAtLeast(0)
                if (target != pager.currentItem) pager.setCurrentItem(target, false)
            }
            applyResumeTab()
            if (tabLayoutMediator != null && (pager.currentItem != position || selected != selectedTabKey())) {
                anchorTabStripToSelectedTab()
            }
        }

        private fun selectedTabKey() = tabs.getTabAt(tabs.selectedTabPosition)?.tag as? String

        private fun syncTabStrip(updated: List<ResolvedTab>) {
            val oldKeys = List(tabs.tabCount) { tabs.getTabAt(it)?.tag as? String }
            val keepOld = BooleanArray(oldKeys.size)
            val keepNew = BooleanArray(updated.size)
            markCommonKeys(oldKeys, updated, keepOld, keepNew)
            for (i in oldKeys.indices.reversed()) {
                if (!keepOld[i]) tabs.removeTabAt(i)
            }
            updated.forEachIndexed { i, page ->
                if (!keepNew[i]) {
                    val tab = tabs.newTab().setTag(page.key)
                    Utils.setTitleWithCustomFontToTab(typeface, tab, page.title)
                    tabs.addTab(tab, i, false)
                }
            }
            if (tabs.selectedTabPosition < 0 && tabs.tabCount > 0) {
                tabs.selectTab(tabs.getTabAt(minOf(pager.currentItem, tabs.tabCount - 1)))
            }
            updated.forEachIndexed { i, page ->
                val tab = tabs.getTabAt(i) ?: return@forEachIndexed
                if (!TextUtils.equals(tab.text, page.title)) Utils.setTitleWithCustomFontToTab(typeface, tab, page.title)
            }
        }

        // Keep the existing Tab objects for the longest common subsequence. Trim matching
        // ends first so appending or removing a group doesn't allocate a quadratic table.
        private fun markCommonKeys(
            old: List<String?>, updated: List<ResolvedTab>, keepOld: BooleanArray, keepNew: BooleanArray
        ) {
            var head = 0
            while (head < old.size && head < updated.size && old[head] == updated[head].key) {
                keepOld[head] = true
                keepNew[head] = true
                head++
            }
            var oldEnd = old.lastIndex
            var newEnd = updated.lastIndex
            while (oldEnd >= head && newEnd >= head && old[oldEnd] == updated[newEnd].key) {
                keepOld[oldEnd--] = true
                keepNew[newEnd--] = true
            }
            val rows = oldEnd - head + 1
            val cols = newEnd - head + 1
            if (rows <= 0 || cols <= 0) return
            val lengths = Array(rows + 1) { IntArray(cols + 1) }
            for (i in rows - 1 downTo 0) {
                for (j in cols - 1 downTo 0) {
                    lengths[i][j] = if (old[head + i] == updated[head + j].key) {
                        lengths[i + 1][j + 1] + 1
                    } else {
                        maxOf(lengths[i + 1][j], lengths[i][j + 1])
                    }
                }
            }
            var i = 0
            var j = 0
            while (i < rows && j < cols) {
                when {
                    old[head + i] == updated[head + j].key -> {
                        keepOld[head + i++] = true
                        keepNew[head + j++] = true
                    }
                    lengths[i + 1][j] >= lengths[i][j + 1] -> i++
                    else -> j++
                }
            }
        }
    }

    private fun buildPostFragment(postType: Int, name: String): Fragment {
        if (postType == Keys.MAIN_PAGE_TAB_POST_TYPE_SAVED_COMMENTS && !anonymous) {
            return CommentsListingFragment().apply {
                arguments = Bundle().apply {
                    putString(CommentsListingFragment.EXTRA_USERNAME, accountName)
                    putBoolean(CommentsListingFragment.EXTRA_ARE_SAVED_COMMENTS, true)
                }
            }
        }
        val args = Bundle()
        val type = when (postType) {
            Keys.MAIN_PAGE_TAB_POST_TYPE_HOME -> if (anonymous) PostType.ANONYMOUS_FRONT_PAGE else PostType.FRONT_PAGE
            Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT -> {
                args.putString(PostFragment.EXTRA_NAME, name)
                if (anonymous && name.startsWith("/user/-/m/")) PostType.ANONYMOUS_MULTIREDDIT else PostType.MULTIREDDIT
            }
            Keys.MAIN_PAGE_TAB_POST_TYPE_USER -> {
                args.putString(PostFragment.EXTRA_USER_NAME, name)
                args.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_SUBMITTED)
                PostType.USER
            }
            Keys.MAIN_PAGE_TAB_POST_TYPE_UPVOTED, Keys.MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED,
            Keys.MAIN_PAGE_TAB_POST_TYPE_HIDDEN, Keys.MAIN_PAGE_TAB_POST_TYPE_SAVED -> {
                val where = when (postType) {
                    Keys.MAIN_PAGE_TAB_POST_TYPE_UPVOTED -> PostPagingSource.USER_WHERE_UPVOTED
                    Keys.MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED -> PostPagingSource.USER_WHERE_DOWNVOTED
                    Keys.MAIN_PAGE_TAB_POST_TYPE_HIDDEN -> PostPagingSource.USER_WHERE_HIDDEN
                    else -> PostPagingSource.USER_WHERE_SAVED
                }
                args.putString(PostFragment.EXTRA_USER_NAME, accountName)
                args.putBoolean(PostFragment.EXTRA_DISABLE_READ_POSTS, true)
                args.putString(PostFragment.EXTRA_USER_WHERE, where)
                PostType.USER
            }
            else -> {
                val subreddit = when (postType) {
                    Keys.MAIN_PAGE_TAB_POST_TYPE_ALL -> "all"
                    Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT -> name
                    else -> "popular"
                }
                args.putString(PostFragment.EXTRA_NAME, subreddit)
                PostType.SUBREDDIT
            }
        }
        args.putInt(PostFragment.EXTRA_POST_TYPE, type)
        return PostFragment().apply { arguments = args }
    }
}
