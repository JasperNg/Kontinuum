package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ActivityAccountPostsBinding
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class AccountPostsActivity : BaseActivity(), SortTypeSelectionCallback,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback, ActivityToolbarInterface {
    companion object {
        const val EXTRA_USER_WHERE = "EUW"
    }

    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivityAccountPostsBinding
    private var posts: PostFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityAccountPostsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor) addOnOffsetChangedListener(binding.accountPostsAppbarLayout)
            if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                    val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface)
                    setMargins(binding.accountPostsToolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                    binding.accountPostsFrameLayout.setPadding(bars.left, 0, bars.right, 0)
                    insets
                }
            }
        }
        val where = intent.getStringExtra(EXTRA_USER_WHERE) ?: return finish()
        binding.accountPostsToolbar.setTitle(when (where) {
            PostPagingSource.USER_WHERE_UPVOTED -> R.string.upvoted
            PostPagingSource.USER_WHERE_DOWNVOTED -> R.string.downvoted
            PostPagingSource.USER_WHERE_HIDDEN -> R.string.hidden
            else -> return finish()
        })
        setSupportActionBar(binding.accountPostsToolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(binding.accountPostsToolbar)

        val container = binding.accountPostsFrameLayout.id
        posts = supportFragmentManager.findFragmentById(container) as? PostFragment ?: PostFragment().also {
            it.arguments = Bundle().apply {
                putInt(PostFragment.EXTRA_POST_TYPE, PostType.USER)
                putString(PostFragment.EXTRA_USER_NAME, accountName)
                putString(PostFragment.EXTRA_USER_WHERE, where)
                putBoolean(PostFragment.EXTRA_DISABLE_READ_POSTS, true)
            }
            supportFragmentManager.beginTransaction().replace(container, it).commit()
        }
        EventBus.getDefault().register(this)
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.accountPostsAppbarLayout, binding.accountPostsCollapsingToolbarLayout, binding.accountPostsToolbar
        )
        applyAppBarScrollFlagsIfApplicable(binding.accountPostsCollapsingToolbarLayout)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        posts?.handleKeyDown(keyCode) == true || super.onKeyDown(keyCode, event)

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.account_posts_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_refresh_account_posts_activity -> posts?.refresh()
            R.id.action_change_post_layout_account_posts_activity ->
                PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            android.R.id.home -> finish()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    override fun sortTypeSelected(sortType: SortType) {
        posts?.changeSortType(sortType)
    }

    override fun sortTypeSelected(sortType: String) = Unit

    override fun postLayoutSelected(postLayout: Int) {
        mPostLayoutSharedPreferences.edit()
            .putInt(SharedPreferencesUtils.POST_LAYOUT_USER_POST_BASE + accountName, postLayout).apply()
        posts?.changePostLayout(postLayout)
    }

    override fun onLongPress() {
        posts?.goBackToTop()
    }

    override fun lockSwipeRightToGoBack() {
        mSliderPanel?.lock()
    }

    override fun unlockSwipeRightToGoBack() {
        mSliderPanel?.unlock()
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) = finish()

    @Subscribe
    fun onChangeNSFWEvent(changeNSFWEvent: ChangeNSFWEvent) {
        posts?.changeNSFW(changeNSFWEvent.nsfw)
    }

    override fun onDestroy() {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this)
        super.onDestroy()
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
}
