package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityAccountSavedThingBinding
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.SavedThingChangedEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment
import ml.docilealligator.infinityforreddit.fragments.HistoryPostFragment
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.fragments.PostFragmentBase
import ml.docilealligator.infinityforreddit.localsaved.LocalSaved
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class AccountSavedThingActivity : BaseActivity(), ActivityToolbarInterface,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback, MarkPostAsReadInterface {
    companion object {
        private const val STATE_RESUME_TAB = "RTB"
        private const val SEARCH_DEBOUNCE_MS = 500L
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityAccountSavedThingBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private val pager get() = binding.accountSavedThingViewPager2
    private val tabs get() = binding.accountSavedThingTabLayout
    private val appBar get() = binding.accountSavedThingAppbarLayout
    private val toolbar get() = binding.accountSavedThingToolbar
    private val currentFragment get() = supportFragmentManager.findFragmentByTag("f${pager.currentItem}")
    private var resumeTab = -1
    private val resumeFeed = FeedResumeState()
    private var currentSearchQuery = ""
    private var pendingSearch: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityAccountSavedThingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        mViewPager2 = pager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(appBar)
            if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.setDecorFitsSystemWindows(false)
                } else {
                    val flag = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    window.setFlags(flag, flag)
                }
                ViewGroupCompat.installCompatInsetsDispatch(binding.root)
                ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                    val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
                    setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                    pager.setPadding(bars.left, 0, bars.right, 0)
                    insets
                }
            }
        }
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(toolbar)
        trackAppBarOffsetForResume(appBar)
        claimResumeState()
        initializePager()
        LocalSaved.reconcile(mRedditDataRoomDatabase, mOauthRetrofit, accessToken, accountName)
    }

    override fun applyCustomTheme() {
        binding.accountSavedThingCoordinatorLayout.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.accountSavedThingCollapsingToolbarLayout
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbar)
        applyAppBarScrollFlagsIfApplicable(collapsing)
        applyTabLayoutTheme(tabs)
    }

    override fun lockSwipeRightToGoBack() { mSliderPanel?.lock() }
    override fun unlockSwipeRightToGoBack() { mSliderPanel?.unlock() }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    private fun initializePager() {
        val titles = intArrayOf(R.string.posts, R.string.comments, R.string.local_posts, R.string.local_comments)
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = titles.size

            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> PostFragment().apply {
                    arguments = Bundle().apply {
                        putInt(PostFragment.EXTRA_POST_TYPE, PostType.USER)
                        putString(PostFragment.EXTRA_USER_NAME, this@AccountSavedThingActivity.accountName)
                        putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_SAVED)
                        putBoolean(PostFragment.EXTRA_DISABLE_READ_POSTS, true)
                        this@AccountSavedThingActivity.resumeFeed.applyTo(this)
                    }
                }
                2 -> HistoryPostFragment().apply {
                    arguments = Bundle().apply {
                        putInt(HistoryPostFragment.EXTRA_READ_POST_TYPE, ReadPostType.LOCAL_SAVED_POSTS)
                        this@AccountSavedThingActivity.resumeFeed.applyTo(this)
                    }
                }
                else -> CommentsListingFragment().apply {
                    arguments = Bundle().apply {
                        putString(CommentsListingFragment.EXTRA_USERNAME, this@AccountSavedThingActivity.accountName)
                        val key = if (position == 3) CommentsListingFragment.EXTRA_ARE_LOCAL_SAVED_COMMENTS
                            else CommentsListingFragment.EXTRA_ARE_SAVED_COMMENTS
                        putBoolean(key, true)
                    }
                }
            }
        }
        pager.isUserInputEnabled = !mSharedPreferences.getBoolean(
            SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false
        )
        TabLayoutMediator(tabs, pager) { tab, position ->
            Utils.setTitleWithCustomFontToTab(typeface, tab, getString(titles[position]))
        }.attach()
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
                ResumeState.noteStateChanged(this@AccountSavedThingActivity)
                pager.post { if (!isFinishing && !isDestroyed) filterCurrentTab() }
            }
        })
        fixViewPager2Sensitivity(pager)
        if (resumeTab in 1 until (pager.adapter?.itemCount ?: 0)) pager.setCurrentItem(resumeTab, false)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (pager.currentItem == 0 && (currentFragment as? PostFragmentBase)?.handleKeyDown(keyCode) == true) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onLongPress() {
        when (val fragment = currentFragment) {
            is PostFragmentBase -> fragment.goBackToTop()
            is CommentsListingFragment -> fragment.goBackToTop()
        }
    }

    @Subscribe
    fun onChangeNSFWEvent(event: ChangeNSFWEvent) {
        (currentFragment as? PostFragmentBase)?.changeNSFW(event.nsfw)
    }

    override fun postLayoutSelected(postLayout: Int) {
        val key = SharedPreferencesUtils.POST_LAYOUT_USER_POST_BASE + accountName
        mPostLayoutSharedPreferences.edit().putInt(key, postLayout).apply()
        (currentFragment as? PostFragmentBase)?.changePostLayout(postLayout)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.account_saved_thing_activity, menu)
        applyMenuItemTheme(menu)
        setupSearchView(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_refresh_account_saved_thing_activity -> when (val fragment = currentFragment) {
                is PostFragmentBase -> fragment.refresh()
                is CommentsListingFragment -> fragment.refresh()
            }
            R.id.action_change_post_layout_account_saved_thing_activity -> {
                val sheet = PostLayoutBottomSheetFragment()
                sheet.show(supportFragmentManager, sheet.tag)
            }
            R.id.action_bypass_cache_account_saved_thing_activity -> {
                item.isChecked = !item.isChecked
                if (item.isChecked) {
                    (currentFragment as? PostFragment)?.forceFreshSaved()
                    Toast.makeText(this, R.string.bypass_saved_cache_on, Toast.LENGTH_SHORT).show()
                }
            }
            else -> return false
        }
        return true
    }

    override fun saveResumeState(out: Bundle) {
        if (!::binding.isInitialized || pager.adapter == null) return
        // Keep the previous anchor until the visible feed can describe its position.
        when (val fragment = currentFragment) {
            is PostFragment -> if (!fragment.captureResumeState(out)) return
            is HistoryPostFragment -> if (!fragment.captureResumeState(out)) return
            is CommentsListingFragment -> Unit
            else -> return
        }
        out.putInt(STATE_RESUME_TAB, pager.currentItem)
        saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeTab = state.getInt(STATE_RESUME_TAB, -1)
        resumeFeed.read(state)
        restoreResumeAppBarOffset(state, appBar, pager)
    }

    private fun setupSearchView(menu: Menu) {
        val item = menu.findItem(R.id.action_search_account_saved_thing_activity)
        val search = item?.actionView as? SearchView ?: return
        search.queryHint = getString(R.string.action_search)
        val color = mCustomThemeWrapper.toolbarPrimaryTextAndIconColor
        search.findViewById<EditText>(androidx.appcompat.R.id.search_src_text)?.apply {
            setTextColor(color)
            setHintTextColor(Color.argb(150, Color.red(color), Color.green(color), Color.blue(color)))
        }
        search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                applySearch(query.orEmpty(), debounce = false)
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                applySearch(newText.orEmpty(), debounce = true)
                return true
            }
        })
        search.setOnCloseListener {
            applySearch("", debounce = false)
            false
        }
    }

    private fun applySearch(query: String, debounce: Boolean) {
        // A tab selected during the debounce should immediately see the latest query.
        currentSearchQuery = query
        pendingSearch?.cancel()
        pendingSearch = lifecycleScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            filterCurrentTab()
        }
    }

    private fun filterCurrentTab() {
        when (val fragment = currentFragment) {
            is PostFragment -> fragment.filterSaved(currentSearchQuery)
            is HistoryPostFragment -> fragment.filterSaved(currentSearchQuery)
            is CommentsListingFragment -> fragment.filterSaved(currentSearchQuery)
        }
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.action_bypass_cache_account_saved_thing_activity)?.isVisible = pager.currentItem == 0
        return super.onPrepareOptionsMenu(menu)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSavedThingChangedEvent(event: SavedThingChangedEvent) {
        // Invalidate both the server and local lists, including any offscreen cache.
        val positions = if (event.kind == SavedThingChangedEvent.Kind.POST) intArrayOf(0, 2) else intArrayOf(1, 3)
        for (position in positions) {
            when (val fragment = supportFragmentManager.findFragmentByTag("f$position")) {
                is PostFragment -> fragment.onSavedThingChanged()
                is HistoryPostFragment -> fragment.onSavedThingChanged()
                is CommentsListingFragment -> fragment.onSavedThingChanged()
            }
        }
    }

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        ReadPostModification.insertReadPost(
            mRedditDataRoomDatabase, mExecutor, accountName, post.id, ReadPostType.READ_POSTS, limit
        )
    }
}
