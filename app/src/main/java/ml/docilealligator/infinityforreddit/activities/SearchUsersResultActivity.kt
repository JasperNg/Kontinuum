package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import androidx.core.view.ViewCompat
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ActivitySearchUsersResultBinding
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.UserListingFragment
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class SearchUsersResultActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_IS_MULTI_SELECTION = "EIMS"
        const val RETURN_EXTRA_SELECTED_USERNAMES = "RESU"
        private const val FRAGMENT_OUT_STATE = "FOS"
    }

    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivitySearchUsersResultBinding
    private var listing: UserListingFragment? = null
    private val multiSelection get() = intent.getBooleanExtra(EXTRA_IS_MULTI_SELECTION, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySearchUsersResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        configureToolbar()

        val container = R.id.frame_layout_search_users_result_activity
        val restored = savedInstanceState?.let {
            supportFragmentManager.getFragment(it, FRAGMENT_OUT_STATE)
        } ?: supportFragmentManager.findFragmentById(container)
        listing = restored as? UserListingFragment ?: UserListingFragment().apply {
            arguments = Bundle().apply {
                putString(UserListingFragment.EXTRA_QUERY, intent.getStringExtra(EXTRA_QUERY))
                putBoolean(UserListingFragment.EXTRA_IS_GETTING_USER_INFO, true)
                putBoolean(UserListingFragment.EXTRA_IS_MULTI_SELECTION, multiSelection)
            }
            this@SearchUsersResultActivity.supportFragmentManager.beginTransaction().replace(container, this).commit()
        }
    }

    private fun configureToolbar() {
        val toolbar = binding.toolbarSearchUsersResultActivity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor) {
                addOnOffsetChangedListener(binding.appbarLayoutSearchUsersResultActivity)
            }
            if (isImmersiveInterfaceRespectForcedEdgeToEdge) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.setDecorFitsSystemWindows(false)
                } else {
                    val flag = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    window.setFlags(flag, flag)
                }
                ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                    val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface)
                    setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                    binding.frameLayoutSearchUsersResultActivity.setPadding(bars.left, 0, bars.right, bars.bottom)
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
            binding.appbarLayoutSearchUsersResultActivity, null, binding.toolbarSearchUsersResultActivity,
        )
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (multiSelection) {
            menuInflater.inflate(R.menu.search_users_result_activity, menu)
            applyMenuItemTheme(menu)
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_save_search_users_result_activity -> {
                val fragment = listing ?: return false
                setResult(RESULT_OK, Intent().apply {
                    putStringArrayListExtra(RETURN_EXTRA_SELECTED_USERNAMES, fragment.getSelectedUsernames())
                })
                finish()
            }
            else -> return false
        }
        return true
    }

    override fun onLongPress() {
        listing?.goBackToTop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        listing?.takeIf { it.isAdded }?.let {
            supportFragmentManager.putFragment(outState, FRAGMENT_OUT_STATE, it)
        }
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
