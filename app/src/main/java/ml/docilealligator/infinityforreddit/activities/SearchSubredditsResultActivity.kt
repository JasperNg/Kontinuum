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
import ml.docilealligator.infinityforreddit.databinding.ActivitySearchSubredditsResultBinding
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.SubredditListingFragment
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class SearchSubredditsResultActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_IS_MULTI_SELECTION = "EIMS"
        const val EXTRA_ALREADY_ADDED_SUBREDDITS = "EAAS"
        const val RETURN_EXTRA_SELECTED_SUBREDDITS = "RESS"
        private const val FRAGMENT_OUT_STATE = "FOS"
    }

    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivitySearchSubredditsResultBinding
    private var listing: SubredditListingFragment? = null
    private val multiSelection get() = intent.getBooleanExtra(EXTRA_IS_MULTI_SELECTION, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySearchSubredditsResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        configureToolbar()

        val container = R.id.frame_layout_search_subreddits_result_activity
        val restored = savedInstanceState?.let {
            supportFragmentManager.getFragment(it, FRAGMENT_OUT_STATE)
        } ?: supportFragmentManager.findFragmentById(container)
        listing = restored as? SubredditListingFragment ?: SubredditListingFragment().apply {
            arguments = Bundle().apply {
                putString(SubredditListingFragment.EXTRA_QUERY, intent.getStringExtra(EXTRA_QUERY))
                putBoolean(SubredditListingFragment.EXTRA_IS_GETTING_SUBREDDIT_INFO, true)
                putBoolean(SubredditListingFragment.EXTRA_IS_MULTI_SELECTION, multiSelection)
                putStringArrayList(
                    SubredditListingFragment.EXTRA_ALREADY_ADDED_SUBREDDITS,
                    intent.getStringArrayListExtra(EXTRA_ALREADY_ADDED_SUBREDDITS),
                )
            }
            this@SearchSubredditsResultActivity.supportFragmentManager.beginTransaction().replace(container, this).commit()
        }
    }

    private fun configureToolbar() {
        val toolbar = binding.toolbarSearchSubredditsResultActivity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor) {
                addOnOffsetChangedListener(binding.appbarLayoutSearchSubredditsResultActivity)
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
                    binding.frameLayoutSearchSubredditsResultActivity.setPadding(bars.left, 0, bars.right, bars.bottom)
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
            binding.appbarLayoutSearchSubredditsResultActivity, null, binding.toolbarSearchSubredditsResultActivity,
        )
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (multiSelection) {
            menuInflater.inflate(R.menu.search_subreddits_result_activity, menu)
            applyMenuItemTheme(menu)
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_save_search_subreddits_result_activity -> {
                val fragment = listing ?: return false
                setResult(RESULT_OK, Intent().apply {
                    putParcelableArrayListExtra(RETURN_EXTRA_SELECTED_SUBREDDITS, fragment.getSelectedSubredditNames())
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
