package ml.docilealligator.infinityforreddit.activities

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.text.TextWatcher
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.CompoundButton
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentPagerAdapter
import androidx.lifecycle.lifecycleScope
import androidx.viewpager.widget.ViewPager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.TreeSet
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit
import ml.docilealligator.infinityforreddit.asynctasks.InsertSubscribedThings
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivitySubscribedThingListingBinding
import ml.docilealligator.infinityforreddit.databinding.DialogAddUserBinding
import ml.docilealligator.infinityforreddit.databinding.DialogAddUserMultiredditBinding
import ml.docilealligator.infinityforreddit.databinding.DialogGoToThingEditTextBinding
import ml.docilealligator.infinityforreddit.events.GoBackToMainPageEvent
import ml.docilealligator.infinityforreddit.events.RefreshMultiRedditsEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.FollowedMultiRedditListingFragment
import ml.docilealligator.infinityforreddit.fragments.FollowedUsersListingFragment
import ml.docilealligator.infinityforreddit.fragments.MultiRedditListingFragment
import ml.docilealligator.infinityforreddit.fragments.SubscribedSubredditsListingFragment
import ml.docilealligator.infinityforreddit.multireddit.FetchMyMultiReddits
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.network.AnyAccountAccessTokenAuthenticator
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.thing.FetchSubscribedThing
import ml.docilealligator.infinityforreddit.user.FetchUserData
import ml.docilealligator.infinityforreddit.user.UserData
import ml.docilealligator.infinityforreddit.user.UserFollowing
import ml.docilealligator.infinityforreddit.user.UserSaving
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import okhttp3.ConnectionPool
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

class SubscribedThingListingActivity : BaseActivity(),
    ActivityToolbarInterface, Restorable, ResumeLaunchExtras {

    companion object {
        const val EXTRA_SHOW_MULTIREDDITS = "ESM"
        const val EXTRA_THING_SELECTION_MODE = "ETSM"
        const val EXTRA_THING_SELECTION_TYPE = "ETST"
        const val EXTRA_SPECIFIED_ACCOUNT = "ESA"
        const val EXTRA_EXTRA_CLEAR_SELECTION = "EECS"
        const val EXTRA_THING_SELECTION_TYPE_ALL = 0
        const val EXTRA_THING_SELECTION_TYPE_SUBREDDIT = 1
        const val EXTRA_THING_SELECTION_TYPE_USER = 2
        const val EXTRA_THING_SELECTION_TYPE_MULTIREDDIT = 3
        private const val INSERT_SUBSCRIBED_SUBREDDIT_STATE = "ISSS"
        private const val INSERT_MULTIREDDIT_STATE = "IMS"
        private const val STATE_RESUME_TAB = "RTB"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences

    private lateinit var binding: ActivitySubscribedThingListingBinding
    private val toolbar get() = binding.toolbarSubscribedThingListingActivity
    private val appBar get() = binding.appbarLayoutSubscribedThingListingActivity
    private val pager get() = binding.viewPagerSubscribedThingListingActivity
    private val tabs get() = binding.tabLayoutSubscribedThingListingActivity
    private val fab get() = binding.fabSubscribedThingListingActivity
    private val search get() = binding.searchEditTextSubscribedThingListingActivity
    private val searchContainer get() = binding.searchContainerSubscribedThingListingActivity
    private val prefixSwitch get() = binding.prefixMatchSwitchSubscribedThingListingActivity
    private val anonymous get() = accountName == Account.ANONYMOUS_ACCOUNT
    private var insertedSubscriptions = false
    private var insertedMultis = false
    private var selecting = false
    private var selectionType = EXTRA_THING_SELECTION_TYPE_ALL
    private var profileImageUrl: String? = null
    private var resumeTab = -1
    private var searchItem: MenuItem? = null
    private var searchWatcher: TextWatcher? = null
    private var dialog: AlertDialog? = null
    private val searchLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        setResult(RESULT_OK, it.data)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySubscribedThingListingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        configureInsets()
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(toolbar)
        configureAccount()
        insertedSubscriptions = savedInstanceState?.getBoolean(INSERT_SUBSCRIBED_SUBREDDIT_STATE) == true
        insertedMultis = savedInstanceState?.getBoolean(INSERT_MULTIREDDIT_STATE) == true
        selecting = intent.getBooleanExtra(EXTRA_THING_SELECTION_MODE, false)
        selectionType = intent.getIntExtra(EXTRA_THING_SELECTION_TYPE, EXTRA_THING_SELECTION_TYPE_ALL)
        if (selecting) {
            when (selectionType) {
                EXTRA_THING_SELECTION_TYPE_SUBREDDIT -> supportActionBar?.setTitle(R.string.subreddit_selection_activity_label)
                EXTRA_THING_SELECTION_TYPE_MULTIREDDIT -> supportActionBar?.setTitle(R.string.multireddit_selection_activity_label)
            }
            if (selectionType != EXTRA_THING_SELECTION_TYPE_ALL) tabs.visibility = View.GONE
        }
        configureSearch(savedInstanceState)
        claimResumeState()
        configurePager(savedInstanceState == null && intent.getBooleanExtra(EXTRA_SHOW_MULTIREDDITS, false))
        EventBus.getDefault().register(this)
        loadSubscriptions(false)
    }

    private fun configureAccount() {
        val account = IntentCompat.getParcelableExtra(intent, EXTRA_SPECIFIED_ACCOUNT, Account::class.java)
        if (account == null) {
            profileImageUrl = mCurrentAccountSharedPreferences.getString(SharedPreferencesUtils.ACCOUNT_IMAGE_URL, null)
            return
        }
        accessToken = account.accessToken
        accountName = account.accountName
        profileImageUrl = account.profileImageUrl
        val client = NetworkModule.clientBuilder()
            .authenticator(AnyAccountAccessTokenAuthenticator(
                APIUtils.getClientId(applicationContext), mRetrofit, mRedditDataRoomDatabase,
                account, mCurrentAccountSharedPreferences
            ))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
            .build()
        mOauthRetrofit = mOauthRetrofit.newBuilder().client(client).build()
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
            val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
            setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
            pager.setPadding(bars.left, 0, bars.right, 0)
            setMargins(fab, IGNORE_MARGIN, IGNORE_MARGIN, margin + bars.right, margin + bars.bottom)
            insets
        }
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.collapsingToolbarLayoutSubscribedThingListingActivity
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbar)
        applyAppBarScrollFlagsIfApplicable(collapsing)
        applyTabLayoutTheme(tabs)
        applyFABTheme(fab)
        search.setTextColor(mCustomThemeWrapper.toolbarPrimaryTextAndIconColor)
        search.setHintTextColor(mCustomThemeWrapper.toolbarSecondaryTextColor)
        prefixSwitch.setTextColor(mCustomThemeWrapper.toolbarPrimaryTextAndIconColor)
    }

    private fun configureSearch(state: Bundle?) {
        if (anonymous && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            search.imeOptions = search.imeOptions or EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        if (state?.getBoolean("searchVisible") == true) searchContainer.visibility = View.VISIBLE
        prefixSwitch.isChecked = false
        prefixSwitch.setOnCheckedChangeListener { _, _ -> applySearchQuery() }
        searchWatcher = search.doAfterTextChanged { applySearchQuery() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (searchContainer.visibility == View.VISIBLE) {
                    Utils.hideKeyboard(this@SubscribedThingListingActivity)
                    searchContainer.visibility = View.GONE
                    search.setText("")
                    searchItem?.isVisible = true
                } else {
                    isEnabled = false
                    triggerBackPress()
                }
            }
        })
    }

    private fun applySearchQuery() {
        val text = search.text.toString()
        val query = if (prefixSwitch.isChecked) "$text%" else "%$text%"
        for (fragment in supportFragmentManager.fragments) {
            when (fragment) {
                is SubscribedSubredditsListingFragment -> fragment.changeSearchQuery(query)
                is FollowedUsersListingFragment -> fragment.changeSearchQuery(query)
                is MultiRedditListingFragment -> fragment.changeSearchQuery(query)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.subscribed_thing_listing_activity, menu)
        searchItem = menu.findItem(R.id.action_search_subscribed_thing_listing_activity)
        searchItem?.isVisible = searchContainer.visibility != View.VISIBLE
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_search_subscribed_thing_listing_activity -> {
                if (selecting && selectionType != EXTRA_THING_SELECTION_TYPE_MULTIREDDIT) {
                    val key = when (selectionType) {
                        EXTRA_THING_SELECTION_TYPE_SUBREDDIT -> SearchActivity.EXTRA_SEARCH_ONLY_SUBREDDITS
                        EXTRA_THING_SELECTION_TYPE_USER -> SearchActivity.EXTRA_SEARCH_ONLY_USERS
                        else -> SearchActivity.EXTRA_SEARCH_SUBREDDITS_AND_USERS
                    }
                    searchLauncher.launch(Intent(this, SearchActivity::class.java).putExtra(key, true))
                } else {
                    item.isVisible = false
                    searchContainer.visibility = View.VISIBLE
                    if (search.requestFocus()) {
                        val keyboard = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        keyboard?.showSoftInput(search, 0)
                    }
                }
            }
            else -> return false
        }
        return true
    }

    private val pageListener = object : ViewPager.SimpleOnPageChangeListener() {
        override fun onPageSelected(position: Int) {
            if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
            if (selecting) fab.hide() else fab.show()
            fab.contentDescription = getString(when (position) {
                0 -> R.string.go_to_subreddit
                1 -> R.string.add_user_to_list_title
                3 -> R.string.add_user_multireddit_title
                else -> R.string.content_description_create_multireddit
            })
        }
    }

    private fun configurePager(showMultis: Boolean) {
        fab.setOnClickListener {
            when (pager.currentItem) {
                0 -> showGoToSubredditDialog()
                1 -> showAddUserDialog()
                3 -> showUserMultiredditsDialog()
                else -> startActivity(Intent(this, CreateMultiRedditActivity::class.java))
            }
        }
        val adapter = SectionsPagerAdapter()
        pager.adapter = adapter
        pager.offscreenPageLimit = 3
        pager.addOnPageChangeListener(pageListener)
        tabs.setupWithViewPager(pager)
        when {
            showMultis -> pager.setCurrentItem(2, false)
            resumeTab in 1 until adapter.count -> pager.setCurrentItem(resumeTab, false)
        }
        pageListener.onPageSelected(pager.currentItem)
    }

    fun showFabInMultiredditTab() {
        if (!selecting) fab.show()
    }

    fun hideFabInMultiredditTab() {
        if (!selecting) fab.hide()
    }

    override fun onLongPress() {
        // FragmentPagerAdapter retains and restores by item ID, independently of fragment order.
        when (val page = supportFragmentManager.findFragmentByTag("android:switcher:${pager.id}:${pager.currentItem}")) {
            is SubscribedSubredditsListingFragment -> page.goBackToTop()
            is FollowedUsersListingFragment -> page.goBackToTop()
            is MultiRedditListingFragment -> page.goBackToTop()
        }
    }

    override fun lockSwipeRightToGoBack() {
        mSliderPanel?.lock()
    }

    override fun unlockSwipeRightToGoBack() {
        mSliderPanel?.unlock()
    }

    private enum class Tab(val title: Int) {
        SUBREDDITS(R.string.subreddits),
        USERS(R.string.users),
        MULTIS(R.string.multi_reddits),
        FOLLOWED(R.string.users_multireddits)
    }

    private inner class SectionsPagerAdapter :
        FragmentPagerAdapter(supportFragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
        private val pages = when {
            !selecting -> Tab.entries
            selectionType == EXTRA_THING_SELECTION_TYPE_SUBREDDIT -> listOf(Tab.SUBREDDITS)
            selectionType == EXTRA_THING_SELECTION_TYPE_USER -> listOf(Tab.USERS)
            selectionType == EXTRA_THING_SELECTION_TYPE_MULTIREDDIT -> listOf(Tab.MULTIS)
            anonymous -> listOf(Tab.SUBREDDITS, Tab.USERS)
            else -> listOf(Tab.SUBREDDITS, Tab.USERS, Tab.MULTIS)
        }

        override fun getCount() = pages.size

        override fun getPageTitle(position: Int) = Utils.getTabTextWithCustomFont(typeface, getString(pages[position].title))

        override fun getItem(position: Int): Fragment = when (pages[position]) {
            Tab.SUBREDDITS -> SubscribedSubredditsListingFragment().apply {
                arguments = Bundle().apply {
                    putBoolean(SubscribedSubredditsListingFragment.EXTRA_IS_SUBREDDIT_SELECTION, selecting)
                    putBoolean(
                        SubscribedSubredditsListingFragment.EXTRA_EXTRA_CLEAR_SELECTION,
                        selecting && intent.getBooleanExtra(EXTRA_EXTRA_CLEAR_SELECTION, false)
                    )
                    putString(SubscribedSubredditsListingFragment.EXTRA_ACCOUNT_PROFILE_IMAGE_URL, profileImageUrl)
                }
            }
            Tab.USERS -> FollowedUsersListingFragment().apply {
                arguments = Bundle().apply { putBoolean(FollowedUsersListingFragment.EXTRA_IS_USER_SELECTION, selecting) }
            }
            Tab.MULTIS -> MultiRedditListingFragment().apply {
                arguments = Bundle().apply { putBoolean(MultiRedditListingFragment.EXTRA_IS_MULTIREDDIT_SELECTION, selecting) }
            }
            Tab.FOLLOWED -> FollowedMultiRedditListingFragment().apply {
                arguments = Bundle().apply {
                    putBoolean(MultiRedditListingFragment.EXTRA_IS_MULTIREDDIT_SELECTION, false)
                    putBoolean(MultiRedditListingFragment.EXTRA_IS_FOLLOWED, true)
                }
            }
        }
    }

    override fun resumeLaunchExtras() = (intent.extras ?: Bundle()).apply {
        remove(EXTRA_SHOW_MULTIREDDITS)
        remove(EXTRA_EXTRA_CLEAR_SELECTION)
    }

    override fun saveResumeState(out: Bundle) {
        if (::binding.isInitialized) out.putInt(STATE_RESUME_TAB, pager.currentItem)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeTab = state.getInt(STATE_RESUME_TAB, -1)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(INSERT_SUBSCRIBED_SUBREDDIT_STATE, insertedSubscriptions)
        outState.putBoolean(INSERT_MULTIREDDIT_STATE, insertedMultis)
        outState.putBoolean("searchVisible", searchContainer.visibility == View.VISIBLE)
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    @Subscribe
    fun goBackToMainPageEvent(event: GoBackToMainPageEvent) {
        finish()
    }

    @Subscribe
    fun onRefreshMultiRedditsEvent(event: RefreshMultiRedditsEvent) {
        loadMultiReddits()
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        dialog?.dismiss()
        searchWatcher?.let(search::removeTextChangedListener)
        prefixSwitch.setOnCheckedChangeListener(null)
        pager.removeOnPageChangeListener(pageListener)
        tabs.setupWithViewPager(null)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        mSliderPanel?.setOnPanelSlideListener(null)
        mSliderPanel = null
        super.onDestroy()
    }

    fun loadSubscriptions(forceLoad: Boolean) {
        if (anonymous) return
        val lastSync = mCurrentAccountSharedPreferences.getLong(SharedPreferencesUtils.SUBSCRIBED_THINGS_SYNC_TIME, 0L)
        if (!forceLoad && System.currentTimeMillis() - lastSync < TimeUnit.DAYS.toMillis(1)) return
        if (forceLoad || !insertedSubscriptions) {
            FetchSubscribedThing.fetchSubscribedThing(
                mExecutor, mHandler, mOauthRetrofit, accessToken, accountName, null,
                ArrayList(), ArrayList(), ArrayList(), object : FetchSubscribedThing.FetchSubscribedThingListener {
                    override fun onFetchSubscribedThingSuccess(
                        subscribedSubredditData: ArrayList<SubscribedSubredditData>,
                        subscribedUserData: ArrayList<SubscribedUserData>,
                        subredditData: ArrayList<SubredditData>
                    ) {
                        lifecycleScope.launch {
                            try {
                                InsertSubscribedThings.insertSubscribedThings(
                                    mRedditDataRoomDatabase, accountName, subscribedSubredditData, subscribedUserData, subredditData
                                )
                                mCurrentAccountSharedPreferences.edit()
                                    .putLong(SharedPreferencesUtils.SUBSCRIBED_THINGS_SYNC_TIME, System.currentTimeMillis()).apply()
                                finishRefresh(multis = false, success = true)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                onFetchSubscribedThingFail()
                            }
                        }
                    }

                    override fun onFetchSubscribedThingFail() = finishRefresh(multis = false, success = false)
                }
            )
        }
        if (forceLoad || !insertedMultis) loadMultiReddits()
    }

    private fun loadMultiReddits() {
        if (anonymous) return
        FetchMyMultiReddits.fetchMyMultiReddits(
            mExecutor, mHandler, mOauthRetrofit, accessToken, object : FetchMyMultiReddits.FetchMyMultiRedditsListener {
                override fun success(multiReddits: ArrayList<MultiReddit>) {
                    lifecycleScope.launch {
                        try {
                            InsertMultireddit.insertMultireddits(mRedditDataRoomDatabase, multiReddits, accountName)
                            finishRefresh(multis = true, success = true)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failed()
                        }
                    }
                }

                override fun failed() = finishRefresh(multis = true, success = false)
            }
        )
    }

    private fun finishRefresh(multis: Boolean, success: Boolean) {
        if (isFinishing || isDestroyed) return
        if (multis) insertedMultis = success else insertedSubscriptions = success
        for (fragment in supportFragmentManager.fragments) {
            when (fragment) {
                is SubscribedSubredditsListingFragment -> if (!multis) fragment.stopRefreshProgressbar()
                is FollowedUsersListingFragment -> if (!multis) fragment.stopRefreshProgressbar()
                is MultiRedditListingFragment -> if (multis && fragment !is FollowedMultiRedditListingFragment) {
                    fragment.stopRefreshProgressbar()
                }
            }
        }
        if (!success) toast(if (multis) R.string.error_loading_multi_reddit_list else R.string.error_loading_subscriptions)
    }

    fun deleteMultiReddit(multiReddit: MultiReddit?) {
        if (multiReddit == null) return
        dialog = confirmMultiRemoval(multiReddit.path, multiReddit.isFollowed, mRedditDataRoomDatabase, mOauthRetrofit) {
            if (!multiReddit.isFollowed && !anonymous) loadMultiReddits()
        }
    }

    private fun showGoToSubredditDialog() {
        dialog = showThingLookup(
            binding.root, R.string.add_subreddit, if (anonymous) null else mOauthRetrofit, mNsfwAndSpoilerSharedPreferences
        ) { input ->
            val name = input.removePrefix("/r/").removePrefix("r/").trim()
            if (name.isNotEmpty()) {
                startActivity(Intent(this, ViewSubredditDetailActivity::class.java)
                    .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name))
            }
        }
    }

    private fun showAddUserDialog() {
        val views = DialogAddUserBinding.inflate(layoutInflater, binding.root, false)
        val follow = views.followSwitchAddUser
        val save = views.saveSwitchAddUser
        save.isChecked = true
        val prompt = promptForUser(views.root, views.autoCompleteTextViewAddUser, R.string.add_user_to_list_title) { name ->
            when {
                follow.isChecked -> followUser(name, save.isChecked)
                save.isChecked -> saveUser(name)
            }
        }
        val ok = prompt.getButton(AlertDialog.BUTTON_POSITIVE)
        val update = CompoundButton.OnCheckedChangeListener { _, _ -> ok.isEnabled = follow.isChecked || save.isChecked }
        follow.setOnCheckedChangeListener(update)
        save.setOnCheckedChangeListener(update)
    }

    private fun showUserMultiredditsDialog() {
        val views = DialogAddUserMultiredditBinding.inflate(layoutInflater, binding.root, false)
        promptForUser(
            views.root, views.autoCompleteTextViewAddUserMultireddit, R.string.add_user_multireddit_title
        ) { name ->
            startActivity(Intent(this, UserMultiRedditsActivity::class.java).putExtra(UserMultiRedditsActivity.EXTRA_USERNAME, name))
        }
    }

    private fun promptForUser(root: View, input: AutoCompleteTextView, title: Int, submit: (String) -> Unit): AlertDialog {
        val prompt = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setView(root)
            .setPositiveButton(R.string.ok) { _, _ ->
                val raw = input.text.toString().trim()
                val name = when {
                    raw.startsWith("/u/") -> raw.drop(3)
                    raw.startsWith("u/") -> raw.drop(2)
                    else -> raw.removePrefix("@")
                }.trim()
                if (name.isNotEmpty()) submit(name)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
        dialog = prompt
        val ok = prompt.getButton(AlertDialog.BUTTON_POSITIVE)
        input.setOnEditorActionListener { _, action, _ ->
            action == EditorInfo.IME_ACTION_DONE && ok.isEnabled && ok.performClick()
        }
        input.requestFocus()
        Utils.showKeyboard(this, mHandler, input)
        val suggestions = lifecycleScope.launch {
            val names = try {
                withContext(Dispatchers.IO) {
                    val users = TreeSet(String.CASE_INSENSITIVE_ORDER)
                    for (path in mRedditDataRoomDatabase.multiRedditDao().getFollowedMultiRedditPaths(accountName)) {
                        if (path.startsWith("/user/")) users.add(path.removePrefix("/user/").substringBefore('/'))
                    }
                    mRedditDataRoomDatabase.subscribedUserDao().getAllSubscribedUsersList(accountName).mapTo(users) { it.name }
                    users.toList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@launch
            }
            input.setAdapter(ArrayAdapter(this@SubscribedThingListingActivity, android.R.layout.simple_dropdown_item_1line, names))
        }
        prompt.setOnDismissListener {
            suggestions.cancel()
            Utils.hideKeyboard(this)
        }
        return prompt
    }

    private fun saveUser(username: String) {
        FetchUserData.fetchUserData(mExecutor, mHandler, mRetrofit, username, object : FetchUserData.FetchUserDataListener {
            override fun onFetchUserDataSuccess(userData: UserData) {
                UserSaving.saveUser(
                    mExecutor, mHandler, mRedditDataRoomDatabase, accountName, userData.name, userData.iconUrl
                ) { toast(R.string.saved_user) }
            }

            override fun onFetchUserDataFailed() = toast(R.string.save_user_failed)
        })
    }

    private fun followUser(username: String, save: Boolean) {
        val listener = object : UserFollowing.UserFollowingListener {
            override fun onUserFollowingSuccess() {
                toast(R.string.followed)
                if (save) saveUser(username)
            }

            override fun onUserFollowingFail() {
                showFollowFailureReason(username)
            }
        }
        if (anonymous) {
            UserFollowing.anonymousFollowUser(mExecutor, mHandler, mRetrofit, username, mRedditDataRoomDatabase, listener)
        } else {
            UserFollowing.followUser(
                mExecutor, mHandler, mOauthRetrofit, mRetrofit, accessToken, username, accountName, mRedditDataRoomDatabase, listener
            )
        }
    }

    private fun showFollowFailureReason(username: String) {
        lifecycleScope.launch {
            val reason = try {
                withContext(Dispatchers.IO) {
                    val call = if (anonymous) mRetrofit.create(RedditAPI::class.java).getUserData(username)
                    else mOauthRetrofit.create(RedditAPI::class.java).getUserDataOauth(APIUtils.getOAuthHeader(accessToken), username)
                    val response = call.awaitResponse()
                    if (response.code() == 404) return@withContext R.string.follow_failed_user_not_found
                    val body = response.body() ?: return@withContext null
                    val data = JSONObject(body).optJSONObject(JSONUtils.DATA_KEY) ?: return@withContext null
                    val subreddit = data.optJSONObject(JSONUtils.SUBREDDIT_KEY)
                    when {
                        data.optBoolean(JSONUtils.IS_SUSPENDED_KEY) -> R.string.follow_failed_user_suspended
                        data.optBoolean(JSONUtils.IS_BLOCKED_KEY) -> R.string.follow_failed_user_blocked
                        subreddit == null -> R.string.follow_failed_user_cannot_be_followed
                        subreddit.optBoolean(JSONUtils.OVER_18_KEY) -> R.string.follow_failed_user_nsfw
                        else -> null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SubscribedThingListingActivity", "Could not determine follow failure", e)
                null
            }
            if (reason == null) toast(R.string.follow_failed)
            else Toast.makeText(this@SubscribedThingListingActivity, getString(reason, username), Toast.LENGTH_LONG).show()
        }
    }

    private fun toast(message: Int) {
        if (!isFinishing && !isDestroyed) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

/** Both listing screens cancel the debounce and the active Retrofit call when the dialog closes. */
internal fun BaseActivity.showThingLookup(
    parent: ViewGroup,
    title: Int,
    autocomplete: Retrofit?,
    nsfwPreferences: SharedPreferences,
    open: (String) -> Unit,
): AlertDialog {
    val views = DialogGoToThingEditTextBinding.inflate(layoutInflater, parent, false)
    val input = views.textInputEditTextGoToThingEditText
    if (title == R.string.add_subreddit) input.setHint(title)
    val dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
        .setTitle(title)
        .setView(views.root)
        .setPositiveButton(R.string.ok) { _, _ -> open(input.text?.toString().orEmpty().trim()) }
        .setNegativeButton(R.string.cancel, null)
        .create()
    input.setOnEditorActionListener { _, action, _ ->
        action == EditorInfo.IME_ACTION_DONE && dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
    }
    var pending: Job? = null
    val watcher = autocomplete?.let { client ->
        val adapter = SubredditAutocompleteRecyclerViewAdapter(this, customThemeWrapper) {
            dialog.dismiss()
            open(it.name)
        }
        views.recyclerViewGoToThingEditText.adapter = adapter
        val nsfw = nsfwPreferences.getBoolean(AccountScope.key(accountName, SharedPreferencesUtils.NSFW_BASE), false)
        input.doAfterTextChanged { text ->
            pending?.cancel()
            val query = text?.toString().orEmpty().trim()
            if (query.isEmpty()) {
                adapter.setSubreddits(null)
                return@doAfterTextChanged
            }
            pending = lifecycleScope.launch {
                delay(500)
                val suggestions = try {
                    withContext(Dispatchers.IO) {
                        val headers = if (accountName == Account.ANONYMOUS_ACCOUNT) emptyMap()
                        else APIUtils.getOAuthHeader(accessToken)
                        val body = client.create(RedditAPI::class.java)
                            .subredditAutocomplete(headers, query, nsfw).awaitResponse().body()
                            ?: return@withContext emptyList<SubredditData>()
                        val children = JSONObject(body).getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY)
                        buildList {
                            for (i in 0 until children.length()) {
                                val item = children.getJSONObject(i).getJSONObject(JSONUtils.DATA_KEY)
                                ParseSubredditData.parseSubredditDataSync(item, nsfw)?.let { add(it) }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptyList()
                }
                adapter.setSubreddits(suggestions)
            }
        }
    }
    dialog.setOnDismissListener {
        pending?.cancel()
        watcher?.let(input::removeTextChangedListener)
        Utils.hideKeyboard(this)
    }
    dialog.show()
    input.requestFocus()
    Utils.showKeyboard(this, mHandler, input)
    return dialog
}
