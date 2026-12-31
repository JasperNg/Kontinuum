package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayoutMediator
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SearchPostSortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SearchUserAndSubredditSortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivitySearchResultBinding
import ml.docilealligator.infinityforreddit.databinding.DialogGoToThingEditTextBinding
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.FragmentCommunicator
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.fragments.SubredditListingFragment
import ml.docilealligator.infinityforreddit.fragments.UserListingFragment
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.readpost.insertReadPost
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQuery
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey.THING_TYPE
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class SearchResultActivity : BaseActivity(), SortTypeSelectionCallback,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback, ActivityToolbarInterface,
    FABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
    PostTypeBottomSheetFragment.PostTypeSelectionCallback, RecyclerViewContentScrollingInterface,
    MarkPostAsReadInterface, Restorable, ResumeLaunchExtras {

    companion object {
        private const val STATE_RESUME_TAB = "RTB"
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_TRENDING_SOURCE = "ETS"
        const val EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME = "ESISOUN"
        const val EXTRA_SEARCH_IN_MULTIREDDIT = "ESIM"
        const val EXTRA_SEARCH_IN_MULTIREDDIT_JSON = "ESIMJ"
        const val EXTRA_SEARCH_IN_THING_TYPE = "ESITT"
        const val EXTRA_SHOULD_RETURN_SUBREDDIT_AND_USER_NAME = "ESRSAUN"
        const val EXTRA_INITIAL_SORT_TYPE = "EIST"
        const val EXTRA_INITIAL_SORT_TIME = "EISTM"
        const val EXTRA_INITIAL_TAB = "EIT"
        const val TAB_POSTS = 0
        const val TAB_SUBREDDITS = 1
        const val TAB_USERS = 2
        private const val INSERT_SEARCH_QUERY_SUCCESS_STATE = "ISQSS"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("bottom_app_bar") lateinit var bottomAppBarSharedPreference: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivitySearchResultBinding
    private val pager get() = binding.viewPagerSearchResultActivity
    private val fab get() = binding.fabSearchResultActivity
    private val resumeFeed = FeedResumeState()
    private var resumeTab = -1
    private var query: String? = null
    private var scopeName: String? = null
    private var multi: MultiReddit? = null
    private var thingType = THING_TYPE.SUBREDDIT
    private var picker = false
    private var recorded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySearchResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        mViewPager2 = pager
        configureToolbar()

        query = intent.getStringExtra(EXTRA_QUERY)
        query?.let { title = it }
        scopeName = intent.getStringExtra(EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME)
        multi = launchMulti() ?: intent.getStringExtra(EXTRA_SEARCH_IN_MULTIREDDIT_JSON)?.let {
            try {
                Gson().fromJson(it, MultiReddit::class.java)
            } catch (_: JsonSyntaxException) {
                null
            }
        }
        thingType = intent.getIntExtra(EXTRA_SEARCH_IN_THING_TYPE, THING_TYPE.SUBREDDIT)
        if (thingType == THING_TYPE.MULTIREDDIT && multi == null) thingType = THING_TYPE.SUBREDDIT
        picker = intent.getBooleanExtra(EXTRA_SHOULD_RETURN_SUBREDDIT_AND_USER_NAME, false)
        recorded = savedInstanceState?.getBoolean(INSERT_SEARCH_QUERY_SUCCESS_STATE) == true
        trackAppBarOffsetForResume(binding.appbarLayoutSearchResultActivity)
        // The pager selects its initial tab only once.
        claimResumeState()
        configurePager(savedInstanceState == null)
        configureFab()
        recordQuery()
    }

    private fun configureToolbar() {
        val toolbar = binding.toolbarSearchResultActivity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor) addOnOffsetChangedListener(binding.appbarLayoutSearchResultActivity)
            if (isImmersiveInterfaceRespectForcedEdgeToEdge) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.setDecorFitsSystemWindows(false)
                } else {
                    val flag = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    window.setFlags(flag, flag)
                }
                val margin = Utils.convertDpToPixel(16f, this).toInt()
                ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                    val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface)
                    setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                    pager.setPadding(bars.left, 0, bars.right, 0)
                    setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, margin + bars.right, margin + bars.bottom)
                    setMargins(binding.tabLayoutSearchResultActivity, bars.left, IGNORE_MARGIN, bars.right, IGNORE_MARGIN)
                    insets
                }
            }
        }
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(toolbar)
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutSearchResultActivity,
            binding.collapsingToolbarLayoutSearchResultActivity,
            binding.toolbarSearchResultActivity,
        )
        applyAppBarScrollFlagsIfApplicable(binding.collapsingToolbarLayoutSearchResultActivity)
        applyTabLayoutTheme(binding.tabLayoutSearchResultActivity)
        applyFABTheme(fab)
    }

    override fun saveResumeState(out: Bundle) {
        if (!::binding.isInitialized || pager.adapter == null) return
        val current = currentFragment()
        if (current is PostFragment && !current.captureResumeState(out)) return
        out.putInt(STATE_RESUME_TAB, pager.currentItem)
        saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeTab = state.getInt(STATE_RESUME_TAB, -1)
        resumeFeed.read(state)
        restoreResumeAppBarOffset(state, binding.appbarLayoutSearchResultActivity, pager)
    }

    // Resume capture can run before onCreate and reads only the launch intent.
    private fun launchMulti() = IntentCompat.getParcelableExtra(intent, EXTRA_SEARCH_IN_MULTIREDDIT, MultiReddit::class.java)

    override fun resumeIdentity(): String? = launchMulti()?.name

    override fun resumeLaunchExtras(): Bundle? = intent.extras?.let { extras ->
        Bundle(extras).apply {
            launchMulti()?.let {
                remove(EXTRA_SEARCH_IN_MULTIREDDIT)
                putString(EXTRA_SEARCH_IN_MULTIREDDIT_JSON, Gson().toJson(it))
            }
            // A link's requested tab only applies to the first visit.
            remove(EXTRA_INITIAL_TAB)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(INSERT_SEARCH_QUERY_SUCCESS_STATE, recorded)
    }

    private fun recordQuery() {
        val text = query ?: return
        if (recorded || !mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_SEARCH_HISTORY, true)) return
        val entry = RecentSearchQuery(accountName, text, scopeName, multi?.path, multi?.displayName, thingType)
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { mRedditDataRoomDatabase.recentSearchQueryDao().insert(entry) }
            recorded = true
        }
    }

    private fun configurePager(firstLaunch: Boolean) {
        val sections = SectionsPagerAdapter()
        pager.adapter = sections
        pager.isUserInputEnabled = !mSharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false)
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                fab.show()
                displaySortType()
                if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
            }
        })
        TabLayoutMediator(binding.tabLayoutSearchResultActivity, pager) { tab, position ->
            val label = when (tabType(position)) {
                TAB_POSTS -> R.string.posts
                TAB_SUBREDDITS -> R.string.subreddits
                else -> R.string.users
            }
            Utils.setTitleWithCustomFontToTab(typeface, tab, getString(label))
        }.attach()
        fixViewPager2Sensitivity(pager)
        if (firstLaunch) {
            val tabs = 0 until sections.itemCount
            val initial = intent.getIntExtra(EXTRA_INITIAL_TAB, -1).takeIf { it in tabs }
                ?: resumeTab.takeIf { it in tabs }
                ?: SharedPreferencesUtils.getInt(mSharedPreferences, SharedPreferencesUtils.DEFAULT_SEARCH_RESULT_TAB, "0")
            pager.setCurrentItem(initial.coerceIn(tabs), false)
        }
    }

    private fun tabType(position: Int) = if (picker) position + 1 else position

    private inner class SectionsPagerAdapter : FragmentStateAdapter(this@SearchResultActivity) {
        override fun getItemCount() = if (picker) 2 else 3

        override fun createFragment(position: Int): Fragment = when (tabType(position)) {
            TAB_POSTS -> PostFragment().apply { arguments = postArguments() }
            TAB_SUBREDDITS -> SubredditListingFragment().apply {
                arguments = Bundle().apply {
                    putString(SubredditListingFragment.EXTRA_QUERY, this@SearchResultActivity.query)
                    putBoolean(SubredditListingFragment.EXTRA_IS_GETTING_SUBREDDIT_INFO, picker)
                }
            }
            else -> UserListingFragment().apply {
                arguments = Bundle().apply {
                    putString(UserListingFragment.EXTRA_QUERY, this@SearchResultActivity.query)
                    putBoolean(UserListingFragment.EXTRA_IS_GETTING_USER_INFO, picker)
                }
            }
        }
    }

    private fun postArguments() = Bundle().apply {
        val type = if (thingType == THING_TYPE.MULTIREDDIT) PostType.MULTIREDDIT else PostType.SEARCH
        val target = when (thingType) {
            THING_TYPE.USER -> scopeName?.let { "u_$it" }
            THING_TYPE.MULTIREDDIT -> multi?.path
            else -> scopeName
        }
        putInt(PostFragment.EXTRA_POST_TYPE, type)
        putString(PostFragment.EXTRA_NAME, target)
        putString(PostFragment.EXTRA_QUERY, query)
        putString(PostFragment.EXTRA_TRENDING_SOURCE, intent.getStringExtra(EXTRA_TRENDING_SOURCE))
        intent.getStringExtra(EXTRA_INITIAL_SORT_TYPE)?.let {
            putString(PostFragment.EXTRA_INITIAL_SORT_TYPE, it)
            putString(PostFragment.EXTRA_INITIAL_SORT_TIME, intent.getStringExtra(EXTRA_INITIAL_SORT_TIME))
        }
        resumeFeed.applyTo(this)
    }

    private fun currentFragment(): Fragment? {
        if (!::binding.isInitialized || pager.adapter == null) return null
        return supportFragmentManager.findFragmentByTag("f${pager.currentItem}")
    }

    private fun posts() = supportFragmentManager.findFragmentByTag("f0") as? PostFragment

    private fun configureFab() {
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        val preferred = bottomAppBarSharedPreference.getInt(
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB,
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS,
        )
        // The preference and the options sheet use the same action IDs.
        val action = when (preferred) {
            FABMoreOptionsBottomSheetFragment.FAB_HIDE_READ_POSTS ->
                if (anonymous) FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS else preferred
            in FABMoreOptionsBottomSheetFragment.FAB_OPTION_REFRESH..FABMoreOptionsBottomSheetFragment.FAB_GO_TO_TOP ->
                preferred
            else -> if (anonymous) FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS
                else FABMoreOptionsBottomSheetFragment.FAB_OPTION_SUBMIT_POST
        }
        val icon = when (action) {
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_REFRESH -> R.drawable.ic_refresh_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_SORT_TYPE -> R.drawable.ic_sort_toolbar_24dp
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_POST_LAYOUT -> R.drawable.ic_post_layout_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SEARCH -> R.drawable.ic_search_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_SUBREDDIT -> R.drawable.ic_subreddit_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_USER -> R.drawable.ic_user_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_HIDE_READ_POSTS -> R.drawable.ic_hide_read_posts_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS -> R.drawable.ic_filter_day_night_24dp
            FABMoreOptionsBottomSheetFragment.FAB_GO_TO_TOP -> R.drawable.ic_keyboard_double_arrow_up_day_night_24dp
            else -> R.drawable.ic_add_day_night_24dp
        }
        fab.setImageResource(icon)
        setOtherActivitiesFabContentDescription(fab, action)
        fab.setOnClickListener {
            if (action != FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_SORT_TYPE || currentFragment() is PostFragment) {
                fabOptionSelected(action)
            }
        }
        fab.setOnLongClickListener {
            FABMoreOptionsBottomSheetFragment().apply {
                arguments = Bundle().apply { putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, anonymous) }
            }.showSheet()
            true
        }
    }

    private fun DialogFragment.showSheet() = show(supportFragmentManager, tag)

    override fun fabOptionSelected(option: Int) {
        when (option) {
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SUBMIT_POST -> PostTypeBottomSheetFragment().showSheet()
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_REFRESH -> (currentFragment() as? FragmentCommunicator)?.refresh()
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_SORT_TYPE -> showSortOptions()
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_POST_LAYOUT -> PostLayoutBottomSheetFragment().showSheet()
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_SEARCH -> startActivity(searchIntent())
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_SUBREDDIT -> showDestinationDialog(user = false)
            FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_USER -> showDestinationDialog(user = true)
            FABMoreOptionsBottomSheetFragment.FAB_HIDE_READ_POSTS -> posts()?.hideReadPosts()
            FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS -> posts()?.filterPosts()
            FABMoreOptionsBottomSheetFragment.FAB_GO_TO_TOP -> onLongPress()
        }
    }

    private fun searchIntent() = Intent(this, SearchActivity::class.java).apply {
        putExtra(SearchActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, scopeName)
        putExtra(SearchActivity.EXTRA_SEARCH_IN_MULTIREDDIT, multi)
        putExtra(SearchActivity.EXTRA_SEARCH_IN_THING_TYPE, thingType)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.search_result_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> onBackPressedDispatcher.onBackPressed()
            R.id.action_sort_search_result_activity -> showSortOptions()
            R.id.action_search_search_result_activity -> {
                val target = searchIntent().putExtra(SearchActivity.EXTRA_QUERY, query)
                finish()
                startActivity(target)
            }
            R.id.action_refresh_search_result_activity -> (currentFragment() as? FragmentCommunicator)?.refresh()
            R.id.action_change_post_layout_search_result_activity -> PostLayoutBottomSheetFragment().showSheet()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun showSortOptions() {
        val sheet = when (val fragment = currentFragment()) {
            is PostFragment -> SearchPostSortTypeBottomSheetFragment.getNewInstance(fragment.getSortType())
            is SubredditListingFragment ->
                SearchUserAndSubredditSortTypeBottomSheetFragment.getNewInstance(pager.currentItem, fragment.getSortType())
            is UserListingFragment ->
                SearchUserAndSubredditSortTypeBottomSheetFragment.getNewInstance(pager.currentItem, fragment.getSortType())
            else -> return
        }
        sheet.showSheet()
    }

    override fun sortTypeSelected(sortType: SortType) {
        (currentFragment() as? PostFragment)?.changeSortType(sortType)
        displaySortType()
    }

    override fun sortTypeSelected(sortType: String) {
        SortTimeBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType) }
        }.showSheet()
    }

    override fun searchUserAndSubredditSortTypeSelected(sortType: SortType, fragmentPosition: Int) {
        when (val fragment = supportFragmentManager.findFragmentByTag("f$fragmentPosition")) {
            is SubredditListingFragment -> fragment.changeSortType(sortType)
            is UserListingFragment -> fragment.changeSortType(sortType)
        }
        displaySortType()
    }

    override fun postLayoutSelected(postLayout: Int) {
        (currentFragment() as? PostFragment)?.changePostLayout(postLayout)
    }

    @Subscribe
    fun onChangeNSFWEvent(changeNSFWEvent: ChangeNSFWEvent) {
        (currentFragment() as? PostFragment)?.changeNSFW(changeNSFWEvent.nsfw)
    }

    override fun onLongPress() {
        when (val fragment = currentFragment()) {
            is PostFragment -> fragment.goBackToTop()
            is SubredditListingFragment -> fragment.goBackToTop()
            is UserListingFragment -> fragment.goBackToTop()
        }
    }

    override fun displaySortType() {
        val sort = when (val fragment = currentFragment()) {
            is PostFragment -> fragment.getSortType()
            is SubredditListingFragment -> fragment.getSortType()
            is UserListingFragment -> fragment.getSortType()
            else -> return
        }
        Utils.displaySortTypeInToolbar(sort, binding.toolbarSearchResultActivity)
    }

    private fun showDestinationDialog(user: Boolean) {
        val views = DialogGoToThingEditTextBinding.inflate(layoutInflater, binding.root, false)
        val input = views.textInputEditTextGoToThingEditText
        val autocomplete = if (user) null else SubredditSuggestions(
            this, mRetrofit, mOauthRetrofit, mNsfwAndSpoilerSharedPreferences, mExecutor,
        )
        fun navigate(name: String) {
            if (name.isBlank()) return
            val target = if (user) {
                Intent(this, ViewUserDetailActivity::class.java).putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)
            } else {
                Intent(this, ViewSubredditDetailActivity::class.java)
                    .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name)
            }
            startActivity(target)
        }

        val dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(if (user) R.string.go_to_user else R.string.go_to_subreddit)
            .setView(views.root)
            .setPositiveButton(R.string.ok) { _, _ -> navigate(input.text?.toString().orEmpty().trim()) }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener {
                autocomplete?.cancel()
                Utils.hideKeyboard(this)
            }
            .create()
        input.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            navigate(input.text?.toString().orEmpty().trim())
            dialog.dismiss()
            true
        }
        if (autocomplete != null) {
            val adapter = SubredditAutocompleteRecyclerViewAdapter(this, mCustomThemeWrapper) {
                navigate(it.name)
                dialog.dismiss()
            }
            views.recyclerViewGoToThingEditText.adapter = adapter
            input.doAfterTextChanged { autocomplete.update(it?.toString().orEmpty().trim(), adapter::setSubreddits) }
        }
        dialog.show()
        input.requestFocus()
        Utils.showKeyboard(this, mHandler, input)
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

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        (currentFragment() as? PostFragment)?.handleKeyDown(keyCode) == true || super.onKeyDown(keyCode, event)

    override fun contentScrollUp() = fab.show()
    override fun contentScrollDown() = fab.hide()

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        lifecycleScope.launch(Dispatchers.IO) {
            insertReadPost(mRedditDataRoomDatabase, accountName, post.id, ReadPostType.READ_POSTS, limit)
        }
    }

    override fun lockSwipeRightToGoBack() {
        mSliderPanel?.lock()
    }

    override fun unlockSwipeRightToGoBack() {
        mSliderPanel?.unlock()
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) = finish()

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}
