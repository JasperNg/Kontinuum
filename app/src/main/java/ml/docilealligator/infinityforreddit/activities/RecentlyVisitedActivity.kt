package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import androidx.activity.addCallback
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ActivityRecentlyVisitedBinding
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.RecentlyVisitedListingFragment
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedType
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class RecentlyVisitedActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        private const val TAB_COUNT = 2
        private const val SEARCH_OPEN_STATE = "SOS"
        private const val STATE_RESUME_TAB = "RTB"
    }

    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivityRecentlyVisitedBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private val pager get() = binding.viewPagerRecentlyVisitedActivity
    private val tabs get() = binding.tabLayoutRecentlyVisitedActivity
    private val appBar get() = binding.appbarLayoutRecentlyVisitedActivity
    private val toolbar get() = binding.toolbarRecentlyVisitedActivity
    private val currentFragment get() = supportFragmentManager.findFragmentByTag("f${pager.currentItem}")
    private var resumeTab = -1
    private val search get() = binding.searchEditTextRecentlyVisitedActivity
    private val searchContainer get() = binding.searchContainerRecentlyVisitedActivity
    private val query get() = "%${search.text?.toString().orEmpty()}%"
    private var searchItem: MenuItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityRecentlyVisitedBinding.inflate(layoutInflater)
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
        setTitle(R.string.recently_visited)
        toolbar.setSubtitle(R.string.recently_visited_activity_subtitle)
        search.doAfterTextChanged { applySearchQuery() }
        onBackPressedDispatcher.addCallback(this) {
            if (searchContainer.isVisible) {
                Utils.hideKeyboard(this@RecentlyVisitedActivity)
                searchContainer.isVisible = false
                search.setText("")
                searchItem?.isVisible = true
            } else {
                isEnabled = false
                triggerBackPress()
            }
        }
        searchContainer.isVisible = savedInstanceState?.getBoolean(SEARCH_OPEN_STATE) == true
        claimResumeState()
        initializePager()
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.collapsingToolbarLayoutRecentlyVisitedActivity
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbar)
        applyAppBarScrollFlagsIfApplicable(collapsing)
        applyTabLayoutTheme(tabs)
        search.setTextColor(mCustomThemeWrapper.toolbarPrimaryTextAndIconColor)
        search.setHintTextColor(mCustomThemeWrapper.toolbarSecondaryTextColor)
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
        val titles = intArrayOf(R.string.subreddits, R.string.users)
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = TAB_COUNT

            override fun createFragment(position: Int): Fragment = RecentlyVisitedListingFragment().apply {
                arguments = Bundle().apply {
                    putInt(RecentlyVisitedListingFragment.EXTRA_TYPE,
                        if (position == 0) RecentlyVisitedType.SUBREDDIT else RecentlyVisitedType.USER)
                    putString(RecentlyVisitedListingFragment.EXTRA_SEARCH_QUERY, this@RecentlyVisitedActivity.query)
                }
            }
        }
        pager.isUserInputEnabled = true
        TabLayoutMediator(tabs, pager) { tab, position ->
            Utils.setTitleWithCustomFontToTab(typeface, tab, getString(titles[position]))
        }.attach()
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
                applySearchQuery()
            }
        })
        fixViewPager2Sensitivity(pager)
        if (resumeTab in 1 until (pager.adapter?.itemCount ?: 0)) pager.setCurrentItem(resumeTab, false)
    }

    private fun applySearchQuery() {
        val filter = query
        for (index in 0 until TAB_COUNT) {
            val fragment = supportFragmentManager.findFragmentByTag("f$index")
            (fragment as? RecentlyVisitedListingFragment)?.setSearchQuery(filter)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.recently_visited_activity, menu)
        searchItem = menu.findItem(R.id.action_search_recently_visited_activity)
        searchItem?.isVisible = !searchContainer.isVisible
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_search_recently_visited_activity -> {
                searchContainer.isVisible = true
                search.requestFocus()
                Utils.showKeyboard(this, mHandler, search)
                item.isVisible = false
            }
            else -> return false
        }
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(SEARCH_OPEN_STATE, searchContainer.isVisible)
    }

    override fun saveResumeState(out: Bundle) {
        if (::binding.isInitialized) out.putInt(STATE_RESUME_TAB, pager.currentItem)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeTab = state.getInt(STATE_RESUME_TAB, -1)
    }

    override fun onLongPress() {
        (currentFragment as? RecentlyVisitedListingFragment)?.goBackToTop()
    }
}
