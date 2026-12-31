package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.content.IntentCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.ArrayList
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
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
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.AddSubredditOrUserToMultiReddit
import ml.docilealligator.infinityforreddit.asynctasks.CheckIsSubscribedToSubreddit
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.NavigationWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityViewSubredditDetailBinding
import ml.docilealligator.infinityforreddit.databinding.DialogGoToThingEditTextBinding
import ml.docilealligator.infinityforreddit.events.ChangeAnonymousSubredditSubscriptionEvent
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.GoBackToMainPageEvent
import ml.docilealligator.infinityforreddit.events.ShowThumbnailOnTheLeftInCompactLayoutEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.fragments.SidebarFragment
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.recentlyvisited.RecordRecentlyVisited
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditSubscription
import ml.docilealligator.infinityforreddit.subreddit.SubredditViewModel
import ml.docilealligator.infinityforreddit.subreddit.shortcut.ShortcutManager
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

class ViewSubredditDetailActivity : BaseActivity(),
    SortTypeSelectionCallback,
    PostTypeBottomSheetFragment.PostTypeSelectionCallback,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback,
    ActivityToolbarInterface,
    FABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
    MarkPostAsReadInterface,
    RecyclerViewContentScrollingInterface,
    Restorable,
    ResumeLaunchExtras {

    companion object {
        const val EXTRA_SUBREDDIT_NAME_KEY = "ESN"
        private const val STATE_RESUME_PAGE = "RP"
        const val EXTRA_MESSAGE_FULLNAME = "ENF"
        const val EXTRA_NEW_ACCOUNT_NAME = "ENAN"
        const val EXTRA_VIEW_SIDEBAR = "EVSB"
        const val EXTRA_INITIAL_SORT_TYPE = "EIST"
        const val EXTRA_INITIAL_SORT_TIME = "EISTM"
        private const val FETCH_SUBREDDIT_INFO_STATE = "FSIS"
        private const val MESSAGE_FULLNAME_STATE = "MFS"
        private const val NEW_ACCOUNT_NAME_STATE = "NANS"
        private const val APP_BAR_COLLAPSED_STATE = "ABCS"
        private const val BOTTOM_APP_BAR_HIDDEN_STATE = "BABH"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @field:Named("recently_visited") lateinit var mRecentlyVisitedSharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("bottom_app_bar") lateinit var mBottomAppBarSharedPreference: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mSubredditViewModel: SubredditViewModel
    private lateinit var binding: ActivityViewSubredditDetailBinding
    private lateinit var navigation: DetailNavigation
    private lateinit var header: DetailHeader
    private val pager get() = binding.viewPagerViewSubredditDetailActivity
    private val tabs get() = binding.tabLayoutViewSubredditDetailActivity
    private val toolbarView get() = binding.toolbar
    private val appBar get() = binding.appbarLayoutViewSubredditDetailActivity
    private val chip get() = binding.subscribeSubredditChipViewSubredditDetailActivity
    private val posts get() = supportFragmentManager.findFragmentByTag("f0") as? PostFragment
    private val sidebar get() = supportFragmentManager.findFragmentByTag("f1") as? SidebarFragment
    private var mediator: TabLayoutMediator? = null
    private val resumeFeed = FeedResumeState()
    private var resumePage = -1
    private var subredditName = ""
    private var initialSortType: String? = null
    private var initialSortTime: String? = null
    private var messageFullname: String? = null
    private var newAccountName: String? = null
    private var recordedVisit = false
    private var fetched = false
    private var fetchJob: Job? = null
    private var dialog: AlertDialog? = null
    var isNsfwSubreddit = false
        private set
    private var appBarCollapsed = false
    private var subscribed: Boolean? = null
    private var subscriptionPending = false
    private val restoreBottomBar = Runnable {
        navigation.views.bottomAppBar?.performHide(false)
        navigation.views.hideFab()
    }

    private val selectMulti = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data ?: return@registerForActivityResult
        val token = accessToken ?: return@registerForActivityResult
        val multi = IntentCompat.getParcelableExtra(data, SelectThingReturnKey.RETRUN_EXTRA_MULTIREDDIT, MultiReddit::class.java)
            ?: return@registerForActivityResult
        lifecycleScope.launch {
            val error = AddSubredditOrUserToMultiReddit.addSubredditOrUserToMultiReddit(
                mOauthRetrofit, token, multi.path, subredditName,
            )
            val message = if (error == null) {
                R.string.add_subreddit_or_user_to_multireddit_success
            } else {
                R.string.add_subreddit_or_user_to_multireddit_failed
            }
            Toast.makeText(this@ViewSubredditDetailActivity, getString(message, subredditName, multi.displayName), Toast.LENGTH_LONG).show()
        }
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityViewSubredditDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Room matches case-insensitively, but trailing keyboard whitespace prevents a match.
        subredditName = intent.getStringExtra(EXTRA_SUBREDDIT_NAME_KEY)?.trim().orEmpty()
        if (subredditName.isEmpty()) {
            finish()
            return
        }
        FetchRandomSubredditActivity.intentFor(this, subredditName)?.let {
            startActivity(it)
            finish()
            return
        }

        // Restore the offset after inflation and the recorded page before building the adapter.
        trackAppBarOffsetForResume(appBar)
        claimResumeState()
        navigation = DetailNavigation(
            this, binding.fabViewSubredditDetailActivity, mBottomAppBarSharedPreference,
            mNsfwAndSpoilerSharedPreferences, mRetrofit, mOauthRetrofit, mExecutor,
            ::refresh, ::showSortOptions, ::search, ::onLongPress,
        ) { posts }
        header = DetailHeader(
            this, binding.root, appBar, toolbarView, binding.toolbarConstraintLayoutViewSubredditDetailActivity,
            tabs, pager, navigation.views, binding.descriptionTextViewViewSubredditDetailActivity,
        ) { collapsed ->
            appBarCollapsed = collapsed
            if (isChangeStatusBarIconColor) {
                // Use the full system UI flags computed by BaseActivity.
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    if (collapsed) systemVisibilityToolbarCollapsed else systemVisibilityToolbarExpanded
            }
        }
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        mViewPager2 = pager
        initialSortType = intent.getStringExtra(EXTRA_INITIAL_SORT_TYPE)
        initialSortTime = intent.getStringExtra(EXTRA_INITIAL_SORT_TIME)
        if (savedInstanceState == null) {
            messageFullname = intent.getStringExtra(EXTRA_MESSAGE_FULLNAME)
            newAccountName = intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME)
        } else {
            fetched = savedInstanceState.getBoolean(FETCH_SUBREDDIT_INFO_STATE)
            messageFullname = savedInstanceState.getString(MESSAGE_FULLNAME_STATE)
            newAccountName = savedInstanceState.getString(NEW_ACCOUNT_NAME_STATE)
            appBarCollapsed = savedInstanceState.getBoolean(APP_BAR_COLLAPSED_STATE)
            if (appBarCollapsed) appBar.setExpanded(false, false)
            if (savedInstanceState.getBoolean(BOTTOM_APP_BAR_HIDDEN_STATE)) {
                navigation.views.bottomAppBar?.post(restoreBottomBar)
            }
        }

        val title = "r/$subredditName"
        binding.subredditNameTextViewViewSubredditDetailActivity.text = title
        toolbarView.title = title
        setSupportActionBar(toolbarView)
        setToolbarGoToTop(toolbarView)
        initializeAccount(savedInstanceState != null)
    }

    private fun initializeAccount(restoring: Boolean) {
        val target = newAccountName?.takeIf { it.isNotBlank() }
        if (target == null || (accountName != Account.ANONYMOUS_ACCOUNT && accountName == target)) {
            bindAccount(restoring)
            return
        }
        AccountManagement.switchAccount(
            mRedditDataRoomDatabase, mCurrentAccountSharedPreferences, mExecutor, mHandler, target,
        ) { account ->
            if (isDestroyed || isFinishing) return@switchAccount
            newAccountName = null
            accessToken = account.accessToken
            accountName = account.accountName
            EventBus.getDefault().post(SwitchAccountEvent(javaClass.name))
            Toast.makeText(this, R.string.account_switched, Toast.LENGTH_SHORT).show()
            bindAccount(restoring)
        }
    }

    private fun bindAccount(restoring: Boolean) {
        // Consume the message before starting the request so rotation cannot decrement twice.
        messageFullname?.let { fullname ->
            messageFullname = null
            val prefs = mCurrentAccountSharedPreferences
            accessToken?.let { token ->
                ReadMessage.readMessage(mOauthRetrofit, token, fullname, object : ReadMessage.ReadMessageListener {
                    override fun readSuccess() = InboxCount.decrement(prefs)
                    override fun readFailed() = Unit
                })
            }
        }
        navigation.bind(::setOtherActivitiesFabContentDescription)
        initializePager(restoring)
        bindHeader()
        if (!fetched) fetchInfo()
    }

    override fun applyCustomTheme() {
        val theme = mCustomThemeWrapper
        val collapsing = binding.collapsingToolbarLayoutViewSubredditDetailActivity
        binding.root.setBackgroundColor(theme.backgroundColor)
        appBar.doOnLayout {
            collapsing.scrimVisibleHeightTrigger = toolbarView.height + tabs.height + header.topInset * 2
        }
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbarView, false)
        applyAppBarScrollFlagsIfApplicable(collapsing, tabs)
        applyTabLayoutTheme(tabs)
        navigation.views.applyCustomTheme(theme.bottomAppBarIconColor, theme.bottomAppBarBackgroundColor)
        applyFABTheme(navigation.views.floatingActionButton)
        binding.toolbarConstraintLayoutViewSubredditDetailActivity.setBackgroundColor(theme.tabLayoutWithExpandedCollapsingToolbarTabBackground)
        chip.setTextColor(theme.chipTextColor)
        val name = binding.subredditNameTextViewViewSubredditDetailActivity
        name.setTextColor(theme.subreddit)
        val details = listOf(
            binding.subscriberCountTextViewViewSubredditDetailActivity,
            binding.sinceTextViewViewSubredditDetailActivity,
            binding.descriptionTextViewViewSubredditDetailActivity,
        )
        details.forEach { it.setTextColor(theme.primaryTextColor) }
        typeface?.let { font ->
            name.typeface = font
            chip.typeface = font
            details.forEach { it.typeface = font }
        }
    }

    private fun fetchInfo() {
        fetchJob?.cancel()
        fetched = false
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        val token = accessToken
        fetchJob = lifecycleScope.launch {
            fetched = try {
                withContext(Dispatchers.IO) {
                    val call = if (anonymous) {
                        mRetrofit.create(RedditAPI::class.java).getSubredditData(subredditName)
                    } else {
                        mOauthRetrofit.create(RedditAPI::class.java)
                            .getSubredditDataOauth(subredditName, APIUtils.getOAuthHeader(token))
                    }
                    val body = call.awaitResponse().body() ?: return@withContext false
                    val data = ParseSubredditData.parseSubredditDataSync(JSONObject(body).getJSONObject(JSONUtils.DATA_KEY), true)
                        ?: return@withContext false
                    mRedditDataRoomDatabase.subredditDao().insert(data)
                    true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (!fetched) header.message(R.string.cannot_fetch_subreddit_info, ::fetchInfo)
        }
    }

    private fun bindHeader() {
        bindSubscription()
        val factory = SubredditViewModel.Factory(mRedditDataRoomDatabase, subredditName)
        mSubredditViewModel = ViewModelProvider(this, factory)[SubredditViewModel::class.java]
        val date = SimpleDateFormat("MMM d, yyyy", resources.configuration.locales[0] ?: Locale.getDefault())
        val hideDescription = mSharedPreferences.getBoolean(Prefs.HIDE_SUBREDDIT_DESCRIPTION, false)
        mSubredditViewModel.subredditLiveData.observe(this, Observer<SubredditData?> { data ->
            if (data == null) return@Observer
            isNsfwSubreddit = data.isNSFW
            if (!recordedVisit) {
                recordedVisit = true
                RecordRecentlyVisited.recordSubreddit(
                    mExecutor, mRedditDataRoomDatabase, mRecentlyVisitedSharedPreferences, accountName, data.name, data.iconUrl,
                )
            }
            bindImages(data)
            val title = "r/${data.name}"
            supportActionBar?.title = title
            binding.subredditNameTextViewViewSubredditDetailActivity.text = title
            binding.subscriberCountTextViewViewSubredditDetailActivity.text = getString(R.string.subscribers_number_detail, data.nSubscribers)
            binding.sinceTextViewViewSubredditDetailActivity.text = getString(R.string.since_info, date.format(data.createdUTC))
            header.showDescription(if (hideDescription) "" else data.description)
            if (isNsfwSubreddit && dialog?.isShowing != true &&
                !mNsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(accountName, Prefs.NSFW_BASE), false)
            ) {
                dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
                    .setTitle(R.string.warning)
                    .setMessage(R.string.this_is_a_nsfw_subreddit)
                    .setPositiveButton(R.string.leave) { _, _ -> finish() }
                    .setNegativeButton(R.string.dismiss, null)
                    .show()
            }
        })
    }

    private fun bindImages(data: SubredditData) {
        val glide = Glide.with(this)
        val banner = binding.bannerImageViewViewSubredditDetailActivity
        if (data.bannerUrl.isEmpty()) {
            glide.clear(banner)
            banner.setOnClickListener(null)
        } else {
            glide.load(data.bannerUrl).into(banner)
            banner.setOnClickListener { header.showImage(data.bannerUrl, subredditName, "banner") }
        }
        val icon = binding.iconGifImageViewViewSubredditDetailActivity
        val corners = RoundedCornersTransformation(216, 0)
        val fallback = glide.asBitmap().load(R.drawable.subreddit_default_icon).transform(corners)
        if (data.iconUrl.isEmpty()) {
            fallback.into(icon)
            icon.setOnClickListener(null)
        } else {
            glide.asBitmap().load(data.iconUrl).transform(corners).error(fallback).into(icon)
            icon.setOnClickListener { header.showImage(data.iconUrl, subredditName, "icon") }
        }
    }

    private fun pinShortcut() {
        lifecycleScope.launch {
            val drawable = binding.iconGifImageViewViewSubredditDetailActivity.drawable
            val icon = (drawable as? BitmapDrawable)?.bitmap ?: withContext(Dispatchers.IO) {
                BitmapFactory.decodeResource(resources, R.drawable.subreddit_default_icon)
            } ?: return@launch
            ShortcutManager.requestPinShortcut(this@ViewSubredditDetailActivity, subredditName, icon)
        }
    }

    private fun bindSubscription() {
        lifecycleScope.launch {
            renderSubscription(CheckIsSubscribedToSubreddit.checkIsSubscribedToSubreddit(mRedditDataRoomDatabase, subredditName, accountName))
        }
        chip.setOnClickListener {
            val current = subscribed ?: return@setOnClickListener
            if (!subscriptionPending) changeSubscription(!current)
        }
    }

    private fun renderSubscription(value: Boolean) {
        subscribed = value
        chip.setText(if (value) R.string.unsubscribe else R.string.subscribe)
        chip.chipBackgroundColor = ColorStateList.valueOf(
            if (value) mCustomThemeWrapper.subscribed else mCustomThemeWrapper.unsubscribed,
        )
    }

    private fun changeSubscription(subscribe: Boolean) {
        subscriptionPending = true
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        val listener = object : SubredditSubscription.SubredditSubscriptionListener {
            override fun onSubredditSubscriptionSuccess() {
                if (anonymous) EventBus.getDefault().post(ChangeAnonymousSubredditSubscriptionEvent())
                if (isFinishing || isDestroyed) return
                subscriptionPending = false
                renderSubscription(subscribe)
                header.message(if (subscribe) R.string.subscribed else R.string.unsubscribed)
            }

            override fun onSubredditSubscriptionFail() {
                subscriptionPending = false
                header.message(if (subscribe) R.string.subscribe_failed else R.string.unsubscribe_failed)
            }

            override fun onSubredditSubscriptionNSFWBlocked() {
                subscriptionPending = false
                header.message(R.string.cannot_subscribe_nsfw_subreddit_anonymous)
            }
        }
        when {
            anonymous && subscribe -> SubredditSubscription.anonymousSubscribeToSubreddit(
                mExecutor, mHandler, mRetrofit, mRedditDataRoomDatabase, subredditName, listener,
            )
            anonymous -> SubredditSubscription.anonymousUnsubscribeToSubreddit(
                mExecutor, mHandler, mRedditDataRoomDatabase, subredditName, listener,
            )
            subscribe -> SubredditSubscription.subscribeToSubreddit(
                mExecutor, mHandler, mOauthRetrofit, mRetrofit, accessToken, subredditName, accountName, mRedditDataRoomDatabase, listener,
            )
            else -> SubredditSubscription.unsubscribeToSubreddit(
                mExecutor, mHandler, mOauthRetrofit, accessToken, subredditName, accountName, mRedditDataRoomDatabase, listener,
            )
        }
    }

    private val pageCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            applyTab(position)
            ResumeState.noteStateChanged(this@ViewSubredditDetailActivity)
        }
    }

    private val tabListener = object : TabLayout.OnTabSelectedListener {
        private var lastClick = 0L
        private var lastTab = -1

        override fun onTabSelected(tab: TabLayout.Tab) = handleClick(tab.position)
        override fun onTabReselected(tab: TabLayout.Tab) = handleClick(tab.position)
        override fun onTabUnselected(tab: TabLayout.Tab) = Unit

        private fun handleClick(position: Int) {
            val now = SystemClock.uptimeMillis()
            if (position == lastTab && now - lastClick < 300L) {
                if (position == 0) posts?.goBackToTop() else sidebar?.goBackToTop()
                lastTab = -1
            } else {
                lastTab = position
                lastClick = now
            }
        }
    }

    private fun applyTab(position: Int) {
        if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
        navigation.show(onTabChange = true)
        displaySortType()
    }

    private fun initializePager(restoring: Boolean) {
        pager.registerOnPageChangeCallback(pageCallback)
        pager.adapter = SectionsPagerAdapter()
        pager.isUserInputEnabled = !mSharedPreferences.getBoolean(Prefs.DISABLE_SWIPING_BETWEEN_TABS, false)
        mediator = TabLayoutMediator(tabs, pager) { tab, position ->
            tab.setText(if (position == 0) R.string.posts else R.string.about)
        }.also { it.attach() }
        tabs.addOnTabSelectedListener(tabListener)
        when {
            !restoring && intent.getBooleanExtra(EXTRA_VIEW_SIDEBAR, false) -> pager.setCurrentItem(1, false)
            resumePage > 0 -> pager.setCurrentItem(resumePage, false)
        }
        fixViewPager2Sensitivity(pager)
    }

    private inner class SectionsPagerAdapter : FragmentStateAdapter(this@ViewSubredditDetailActivity) {
        override fun getItemCount() = 2

        override fun createFragment(position: Int): Fragment {
            val args = Bundle()
            if (position == 0) {
                args.putInt(PostFragment.EXTRA_POST_TYPE, PostType.SUBREDDIT)
                args.putString(PostFragment.EXTRA_NAME, subredditName)
                applySort(args, PostFragment.EXTRA_INITIAL_SORT_TYPE, PostFragment.EXTRA_INITIAL_SORT_TIME)
                resumeFeed.applyTo(args)
                return PostFragment().apply { arguments = args }
            }
            args.putString(SidebarFragment.EXTRA_SUBREDDIT_NAME, subredditName)
            return SidebarFragment().apply { arguments = args }
        }

        private fun applySort(args: Bundle, typeKey: String, timeKey: String) {
            val type = initialSortType ?: return
            args.putString(typeKey, type)
            initialSortTime?.let { args.putString(timeKey, it) }
        }
    }

    override fun resumeLaunchExtras(): Bundle? = intent.extras?.let { extras ->
        Bundle(extras).apply {
            remove(EXTRA_VIEW_SIDEBAR)
            remove(EXTRA_MESSAGE_FULLNAME)
            remove(EXTRA_NEW_ACCOUNT_NAME)
        }
    }

    override fun saveResumeState(out: Bundle) {
        if (!::binding.isInitialized || pager.adapter == null) return
        // A page without its feed position would overwrite a more complete resume record.
        if (posts?.captureResumeState(out) != true) return
        out.putInt(STATE_RESUME_PAGE, pager.currentItem)
        saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumePage = state.getInt(STATE_RESUME_PAGE, -1)
        resumeFeed.read(state)
        restoreResumeAppBarOffset(state, appBar, pager)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(FETCH_SUBREDDIT_INFO_STATE, fetched)
        outState.putString(MESSAGE_FULLNAME_STATE, messageFullname)
        outState.putString(NEW_ACCOUNT_NAME_STATE, newAccountName)
        outState.putBoolean(APP_BAR_COLLAPSED_STATE, appBarCollapsed)
        val hidden = ::navigation.isInitialized && (navigation.views.bottomAppBar?.translationY ?: 0f) > 0f
        outState.putBoolean(BOTTOM_APP_BAR_HIDDEN_STATE, hidden)
    }

    override fun onDestroy() {
        if (::navigation.isInitialized) {
            EventBus.getDefault().unregister(this)
            navigation.views.bottomAppBar?.removeCallbacks(restoreBottomBar)
            tabs.removeOnTabSelectedListener(tabListener)
            pager.unregisterOnPageChangeCallback(pageCallback)
            mediator?.detach()
            mediator = null
            pager.adapter = null
            header.detach()
            navigation.detach()
            dialog?.dismiss()
        }
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        (::binding.isInitialized && pager.currentItem == 0 && posts?.handleKeyDown(keyCode) == true) ||
            super.onKeyDown(keyCode, event)

    private fun refresh() {
        posts?.refresh()
        sidebar?.fetchSubredditData()
    }

    override fun onLongPress() {
        if (pager.currentItem == 0) posts?.goBackToTop() else sidebar?.goBackToTop()
    }

    private fun currentSort() = if (pager.currentItem == 0) posts?.getSortType() else null

    private fun showSortOptions() {
        val sort = posts?.getSortType() ?: return
        SortTypeBottomSheetFragment.getNewInstance(true, sort).show(supportFragmentManager, null)
    }

    override fun displaySortType() {
        currentSort()?.let { Utils.displaySortTypeInToolbar(it, toolbarView) }
    }

    override fun sortTypeSelected(sortType: SortType) {
        if (pager.currentItem != 0) return
        posts?.changeSortType(sortType) ?: return
        Utils.displaySortTypeInToolbar(sortType, toolbarView)
    }

    override fun sortTypeSelected(sortType: String) {
        SortTimeBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType) }
        }.show(supportFragmentManager, null)
    }

    override fun postLayoutSelected(postLayout: Int) {
        mPostLayoutSharedPreferences.edit().putInt(Prefs.POST_LAYOUT_SUBREDDIT_POST_BASE + subredditName, postLayout).apply()
        if (pager.currentItem == 0) posts?.changePostLayout(postLayout)
    }

    override fun fabOptionSelected(option: Int) = navigation.selectFabOption(option)

    override fun contentScrollUp() = navigation.show()

    override fun contentScrollDown() = navigation.hide()

    override fun lockSwipeRightToGoBack() {
        mSliderPanel?.lock()
    }

    override fun unlockSwipeRightToGoBack() {
        mSliderPanel?.unlock()
    }

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.id, ReadPostType.READ_POSTS, limit)
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (event.excludeActivityClassName != javaClass.name) finish()
    }

    @Subscribe
    fun onChangeNSFWEvent(changeNSFWEvent: ChangeNSFWEvent) {
        if (pager.currentItem == 0) posts?.changeNSFW(changeNSFWEvent.nsfw)
    }

    @Subscribe
    fun goBackToMainPageEvent(event: GoBackToMainPageEvent) {
        finish()
    }

    override fun postTypeSelected(postType: Int) {
        val destination = when (postType) {
            PostTypeBottomSheetFragment.TYPE_TEXT -> Intent(this, PostTextActivity::class.java)
                .putExtra(PostTextActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            PostTypeBottomSheetFragment.TYPE_LINK -> Intent(this, PostLinkActivity::class.java)
                .putExtra(PostLinkActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            PostTypeBottomSheetFragment.TYPE_IMAGE -> Intent(this, PostImageActivity::class.java)
                .putExtra(PostImageActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            PostTypeBottomSheetFragment.TYPE_VIDEO -> Intent(this, PostVideoActivity::class.java)
                .putExtra(PostVideoActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            PostTypeBottomSheetFragment.TYPE_GALLERY -> Intent(this, PostGalleryActivity::class.java)
                .putExtra(PostGalleryActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            PostTypeBottomSheetFragment.TYPE_POLL -> Intent(this, PostPollActivity::class.java)
                .putExtra(PostPollActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            else -> return
        }
        startActivity(destination)
    }

    private fun search() {
        startActivity(Intent(this, SearchActivity::class.java).apply {
            putExtra(SearchActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, subredditName)
        })
    }

    private fun share() {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, RedditLinkUtils.applyShareDomain(mSharedPreferences, APIUtils.API_BASE_URI + "/r/" + subredditName))
        }
        if (share.resolveActivity(packageManager) != null) {
            startActivity(Intent.createChooser(share, getString(R.string.share)))
        } else {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private inline fun signedIn(action: () -> Unit) {
        if (accountName == Account.ANONYMOUS_ACCOUNT) {
            Toast.makeText(this, R.string.login_first, Toast.LENGTH_SHORT).show()
        } else {
            action()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_subreddit_detail_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_sort_view_subreddit_detail_activity -> showSortOptions()
            R.id.action_search_view_subreddit_detail_activity -> search()
            R.id.action_refresh_view_subreddit_detail_activity -> {
                refresh()
                fetchInfo()
            }
            R.id.action_change_post_layout_view_subreddit_detail_activity -> PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            R.id.action_share_view_subreddit_detail_activity -> share()
            R.id.action_add_to_multireddit_view_subreddit_detail_activity -> signedIn {
                selectMulti.launch(Intent(this, SubscribedThingListingActivity::class.java).apply {
                    putExtra(SubscribedThingListingActivity.EXTRA_THING_SELECTION_MODE, true)
                    putExtra(
                        SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE,
                        SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE_MULTIREDDIT,
                    )
                })
            }
            R.id.action_add_to_post_filter_view_subreddit_detail_activity ->
                startActivity(Intent(this, PostFilterPreferenceActivity::class.java)
                    .putExtra(PostFilterPreferenceActivity.EXTRA_SUBREDDIT_NAME, subredditName))
            R.id.action_select_user_flair_view_subreddit_detail_activity -> signedIn {
                startActivity(Intent(this, SelectUserFlairActivity::class.java)
                    .putExtra(SelectUserFlairActivity.EXTRA_SUBREDDIT_NAME, subredditName))
            }
            R.id.action_go_to_wiki_view_subreddit_detail_activity ->
                startActivity(Intent(this, WikiActivity::class.java).apply {
                    putExtra(WikiActivity.EXTRA_SUBREDDIT_NAME, subredditName)
                    putExtra(WikiActivity.EXTRA_WIKI_PATH, "index")
                })
            R.id.action_contact_mods_view_subreddit_detail_activity ->
                startActivity(Intent(this, SendPrivateMessageActivity::class.java)
                    .putExtra(SendPrivateMessageActivity.EXTRA_RECIPIENT_USERNAME, "r/$subredditName"))
            R.id.action_add_to_home_screen_view_subreddit_detail_activity -> pinShortcut()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }
}

/** The two detail screens use the same configurable rail, bottom bar and destination dialogs. */
@androidx.annotation.OptIn(ExperimentalBadgeUtils::class)
internal class DetailNavigation(
    private val host: BaseActivity,
    fab: FloatingActionButton,
    private val preferences: SharedPreferences,
    private val nsfwPreferences: SharedPreferences,
    private val publicRetrofit: Retrofit,
    private val oauthRetrofit: Retrofit,
    private val executor: Executor,
    private val refresh: () -> Unit,
    private val sort: () -> Unit,
    private val search: () -> Unit,
    private val goToTop: () -> Unit,
    private val posts: () -> PostFragment?,
) {
    private val defaults = host.getDefaultSharedPreferences()
    private val showBar = defaults.getBoolean(Prefs.BOTTOM_APP_BAR_KEY, false)
    private val locked = defaults.getBoolean(Prefs.LOCK_BOTTOM_APP_BAR, false)
    private val hideFab = defaults.getBoolean(Prefs.HIDE_FAB_IN_POST_FEED, false)
    private val anonymous get() = host.accountName == Account.ANONYMOUS_ACCOUNT
    private val fragments get() = host.supportFragmentManager
    private var dialog: AlertDialog? = null
    private var autocomplete: Job? = null
    val views = NavigationWrapper(
        host.findViewById(R.id.bottom_app_bar_bottom_app_bar),
        host.findViewById(R.id.linear_layout_bottom_app_bar),
        host.findViewById(R.id.option_1_bottom_app_bar),
        host.findViewById(R.id.option_2_bottom_app_bar),
        host.findViewById(R.id.option_3_bottom_app_bar),
        host.findViewById(R.id.option_4_bottom_app_bar),
        fab, host.findViewById(R.id.navigation_rail), host.customThemeWrapper, showBar,
    )

    fun bind(describe: (FloatingActionButton, Int) -> Unit) {
        val fab = views.floatingActionButton
        if (showBar) {
            bindOptions()
        } else {
            fab.updateLayoutParams<CoordinatorLayout.LayoutParams> {
                anchorId = View.NO_ID
                gravity = Gravity.END or Gravity.BOTTOM
            }
        }
        val requested = preferences.getInt(
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB, Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS,
        )
        val requiresAccount = requested == Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS ||
            requested == Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS
        val option = if (anonymous && requiresAccount) Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_FILTER_POSTS else requested
        fab.visibility = if (hideFab) View.GONE else View.VISIBLE
        fab.setImageResource(iconFor(fabAction(option)))
        describe(fab, option)
        fab.setOnClickListener { selectFabOption(option) }
        fab.setOnLongClickListener {
            FABMoreOptionsBottomSheetFragment().apply {
                arguments = Bundle().apply { putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, anonymous) }
            }.show(fragments, null)
            true
        }
        InboxCount.liveData(host.getCurrentAccountSharedPreferences()).observe(host) {
            views.setInboxCount(host, it)
        }
    }

    private fun bindOptions() {
        val first = preferences.getInt(
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_1, Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME,
        )
        val second = preferences.getInt(
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_2, Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS,
        )
        val compact = preferences.getInt(Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_COUNT, 4) == 2
        val options = if (compact) intArrayOf(first, second) else intArrayOf(
            first, second,
            preferences.getInt(
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_3,
                if (anonymous) Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS else Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX,
            ),
            preferences.getInt(
                Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_4,
                if (anonymous) Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH else Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE,
            ),
        )
        views.bindOptionDrawableResource(*IntArray(options.size) { iconFor(options[it]) })
        views.bindOptions(*options)
        val rail = views.navigationRailView
        if (rail != null) {
            val ids = intArrayOf(
                R.id.navigation_rail_option_1, R.id.navigation_rail_option_2,
                R.id.navigation_rail_option_3, R.id.navigation_rail_option_4,
            )
            rail.setOnItemSelectedListener { item ->
                val option = options.getOrNull(ids.indexOf(item.itemId)) ?: return@setOnItemSelectedListener false
                perform(option)
                true
            }
        } else {
            val buttons = if (compact) {
                listOf(views.option2BottomAppBar, views.option4BottomAppBar)
            } else {
                listOf(views.option1BottomAppBar, views.option2BottomAppBar, views.option3BottomAppBar, views.option4BottomAppBar)
            }
            buttons.forEachIndexed { index, button ->
                if (button != null) {
                    button.setOnClickListener { perform(options[index]) }
                    views.setOtherActivitiesContentDescription(host, button, options[index])
                }
            }
        }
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

    // FAB preferences and the long-press sheet use the same codes, distinct from the rail.
    private fun fabAction(option: Int) = when (option) {
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_REFRESH -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SEARCH -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_USER -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_FILTER_POSTS -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS
        Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_TOP -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_TOP
        else -> Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS
    }

    fun selectFabOption(option: Int) = perform(fabAction(option))

    private fun perform(option: Int) {
        when (option) {
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME -> EventBus.getDefault().post(GoBackToMainPageEvent())
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS ->
                host.startActivity(Intent(host, SubscribedThingListingActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX -> host.startActivity(Intent(host, InboxActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE ->
                host.startActivity(Intent(host, ViewUserDetailActivity::class.java)
                    .putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, host.accountName))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS ->
                host.startActivity(Intent(host, SubscribedThingListingActivity::class.java)
                    .putExtra(SubscribedThingListingActivity.EXTRA_SHOW_MULTIREDDITS, true))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS -> PostTypeBottomSheetFragment().show(fragments, null)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH -> refresh()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> sort()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT -> PostLayoutBottomSheetFragment().show(fragments, null)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH -> search()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> goTo(subreddit = true)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> goTo(subreddit = false)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> posts()?.hideReadPosts()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> posts()?.filterPosts()
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_UPVOTED -> accountPosts(PostPagingSource.USER_WHERE_UPVOTED)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> accountPosts(PostPagingSource.USER_WHERE_DOWNVOTED)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDDEN -> accountPosts(PostPagingSource.USER_WHERE_HIDDEN)
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SAVED -> host.startActivity(Intent(host, AccountSavedThingActivity::class.java))
            Prefs.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT -> {
                val key = Prefs.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT
                val enabled = !defaults.getBoolean(key, false)
                defaults.edit().putBoolean(key, enabled).apply()
                EventBus.getDefault().post(ShowThumbnailOnTheLeftInCompactLayoutEvent(enabled))
            }
            else -> goToTop()
        }
    }

    private fun accountPosts(where: String) {
        host.startActivity(Intent(host, AccountPostsActivity::class.java).putExtra(AccountPostsActivity.EXTRA_USER_WHERE, where))
    }

    fun show(onTabChange: Boolean = false) {
        if (showBar && locked && !onTabChange) return
        if (showBar) views.showNavigation()
        if (!hideFab) views.showFab()
    }

    fun hide() {
        if (showBar && locked) return
        if (!hideFab) views.hideFab()
        if (showBar) views.hideNavigation()
    }

    private fun goTo(subreddit: Boolean) {
        val binding = DialogGoToThingEditTextBinding.inflate(host.layoutInflater)
        val input = binding.textInputEditTextGoToThingEditText
        fun open(name: String) {
            if (name.isBlank()) return
            val destination = if (subreddit) {
                Intent(host, ViewSubredditDetailActivity::class.java).putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name)
            } else {
                Intent(host, ViewUserDetailActivity::class.java).putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)
            }
            host.startActivity(destination)
            dialog?.dismiss()
        }
        if (subreddit) {
            val adapter = SubredditAutocompleteRecyclerViewAdapter(host, host.customThemeWrapper) { open(it.name) }
            binding.recyclerViewGoToThingEditText.adapter = adapter
            val nsfw = nsfwPreferences.getBoolean(AccountScope.key(host.accountName, Prefs.NSFW_BASE), false)
            input.doAfterTextChanged { text ->
                autocomplete?.cancel()
                val query = text?.toString()?.trim().orEmpty()
                adapter.setSubreddits(null)
                if (query.isNotEmpty()) {
                    autocomplete = host.lifecycleScope.launch {
                        delay(500)
                        adapter.setSubreddits(suggestions(query, nsfw))
                    }
                }
            }
        }
        input.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            open(input.text?.toString()?.trim().orEmpty())
            true
        }
        dialog = MaterialAlertDialogBuilder(host, R.style.MaterialAlertDialogTheme)
            .setTitle(if (subreddit) R.string.go_to_subreddit else R.string.go_to_user)
            .setView(binding.root)
            .setPositiveButton(R.string.ok) { _, _ -> open(input.text?.toString()?.trim().orEmpty()) }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener {
                autocomplete?.cancel()
                binding.recyclerViewGoToThingEditText.adapter = null
                dialog = null
                Utils.hideKeyboard(host)
            }
            .show()
        input.requestFocus()
        Utils.showKeyboard(host, host.mHandler, input)
    }

    private suspend fun suggestions(query: String, nsfw: Boolean): List<SubredditData> {
        val retrofit = if (anonymous) publicRetrofit else oauthRetrofit
        val headers = if (anonymous) emptyMap() else APIUtils.getOAuthHeader(host.accessToken)
        val body = try {
            retrofit.create(RedditAPI::class.java).subredditAutocomplete(headers, query, nsfw).awaitResponse().body()
        } catch (e: IOException) {
            null
        } ?: return emptyList()
        return suspendCancellableCoroutine { continuation ->
            ParseSubredditData.parseSubredditListingData(executor, host.mHandler, body, nsfw,
                object : ParseSubredditData.ParseSubredditListingDataListener {
                    override fun onParseSubredditListingDataSuccess(subredditData: ArrayList<SubredditData>, after: String) {
                        continuation.resume(subredditData)
                    }

                    override fun onParseSubredditListingDataFail() = continuation.resume(emptyList())
                },
            )
        }
    }

    fun detach() {
        autocomplete?.cancel()
        dialog?.dismiss()
        views.navigationRailView?.setOnItemSelectedListener(null)
        views.floatingActionButton.setOnClickListener(null)
        views.floatingActionButton.setOnLongClickListener(null)
        views.option1BottomAppBar?.setOnClickListener(null)
        views.option2BottomAppBar?.setOnClickListener(null)
        views.option3BottomAppBar?.setOnClickListener(null)
        views.option4BottomAppBar?.setOnClickListener(null)
        views.setInboxCount(host, 0)
    }
}
