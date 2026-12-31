package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ActivityHistoryBinding
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment
import ml.docilealligator.infinityforreddit.fragments.HistoryPostFragment
import ml.docilealligator.infinityforreddit.fragments.PostFragmentBase
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class HistoryActivity : BaseActivity(), ActivityToolbarInterface, PostLayoutBottomSheetFragment.PostLayoutSelectionCallback {
    companion object {
        const val EXTRA_READ_POST_TYPE = "EHT"
        private const val STATE_RESUME_TAB = "RTB"
    }

    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivityHistoryBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private val pager get() = binding.viewPagerHistoryActivity
    private val tabs get() = binding.tabLayoutTabLayoutHistoryActivityActivity
    private val appBar get() = binding.appbarLayoutHistoryActivity
    private val toolbar get() = binding.toolbarHistoryActivity
    private val currentFragment get() = supportFragmentManager.findFragmentByTag("f${pager.currentItem}")
    private var resumeTab = -1
    private val resumeFeed = FeedResumeState()
    private var readPostType = ReadPostType.READ_POSTS
    private val hasCommentsTab get() = readPostType == ReadPostType.ANONYMOUS_SAVED_POSTS

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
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
        readPostType = intent.getIntExtra(EXTRA_READ_POST_TYPE, ReadPostType.READ_POSTS)
        setTitle(when (readPostType) {
            ReadPostType.ANONYMOUS_UPVOTED_POSTS -> R.string.upvoted
            ReadPostType.ANONYMOUS_DOWNVOTED_POSTS -> R.string.downvoted
            ReadPostType.ANONYMOUS_HIDDEN_POSTS -> R.string.hidden
            ReadPostType.ANONYMOUS_SAVED_POSTS -> R.string.saved
            else -> R.string.history_activity_read_posts_label
        })
        toolbar.setSubtitle(R.string.history_activity_subtitle)
        trackAppBarOffsetForResume(appBar)
        claimResumeState()
        initializePager()
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.collapsingToolbarLayoutHistoryActivity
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
        val titles = intArrayOf(R.string.posts, R.string.comments)
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = if (hasCommentsTab) 2 else 1

            override fun createFragment(position: Int): Fragment = if (position == 1) {
                CommentsListingFragment().apply {
                    arguments = Bundle().apply {
                        putString(CommentsListingFragment.EXTRA_USERNAME, this@HistoryActivity.accountName)
                        putBoolean(CommentsListingFragment.EXTRA_ARE_LOCAL_SAVED_COMMENTS, true)
                    }
                }
            } else {
                HistoryPostFragment().apply {
                    arguments = Bundle().apply {
                        putInt(HistoryPostFragment.EXTRA_READ_POST_TYPE, this@HistoryActivity.readPostType)
                        this@HistoryActivity.resumeFeed.applyTo(this)
                    }
                }
            }
        }
        pager.isUserInputEnabled = hasCommentsTab && !mSharedPreferences.getBoolean(
            SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false
        )
        tabs.visibility = if (hasCommentsTab) View.VISIBLE else View.GONE
        if (hasCommentsTab) TabLayoutMediator(tabs, pager) { tab, position ->
            Utils.setTitleWithCustomFontToTab(typeface, tab, getString(titles[position]))
        }.attach()
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
                if (hasCommentsTab) ResumeState.noteStateChanged(this@HistoryActivity)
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
        val key = SharedPreferencesUtils.HISTORY_POST_LAYOUT_READ_POST
        mPostLayoutSharedPreferences.edit().putInt(key, postLayout).apply()
        (currentFragment as? PostFragmentBase)?.changePostLayout(postLayout)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.history_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_refresh_history_activity -> when (val fragment = currentFragment) {
                is PostFragmentBase -> fragment.refresh()
                is CommentsListingFragment -> fragment.refresh()
            }
            R.id.action_change_post_layout_history_activity -> {
                val sheet = PostLayoutBottomSheetFragment()
                sheet.show(supportFragmentManager, sheet.tag)
            }
            else -> return false
        }
        return true
    }

    override fun saveResumeState(out: Bundle) {
        if (!::binding.isInitialized || pager.adapter == null) return
        // Keep the previous anchor until the visible feed can describe its position.
        when (val fragment = currentFragment) {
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
}
