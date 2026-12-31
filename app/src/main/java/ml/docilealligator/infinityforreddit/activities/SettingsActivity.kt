package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.appbar.AppBarLayout.LayoutParams
import com.google.android.material.snackbar.Snackbar
import java.util.ArrayList
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScopedKeys
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ActivitySettingsBinding
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.settings.APIKeysPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.AboutPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.DebugPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.FontPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.GesturesAndButtonsPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.GlobalSettingsManagementPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.InterfacePreferenceFragment
import ml.docilealligator.infinityforreddit.settings.MainPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.PostPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.SettingsScreenArgs
import ml.docilealligator.infinityforreddit.settings.SettingsSearchFragment
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.booleanLiveData
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class SettingsActivity : BaseActivity(), PreferenceFragmentCompat.OnPreferenceStartFragmentCallback,
    AccountChooserBottomSheetFragment.AccountChooserListener {

    private companion object {
        const val TITLE_STATE = "TS"
        const val RESUME_FRAGMENTS_STATE = "RFS"
        const val RESUME_FRAGMENT_TITLES_STATE = "RFTS"
    }

    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("navigation_drawer") lateinit var mNavigationDrawerSharedPreferences: SharedPreferences
    @Inject @field:Named("post_details") lateinit var mPostDetailsSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivitySettingsBinding
    private val currentScreen get() = supportFragmentManager.findFragmentById(R.id.frame_layout_settings_activity)
    private val lockToolbar get() = mSharedPreferences.getBoolean(SharedPreferencesUtils.LOCK_TOOLBAR, false)

    // The back stack does not expose which screens it added. Keep their names and titles in order.
    private val resumeFragments = arrayListOf<String>()
    private val resumeFragmentTitles = arrayListOf<String>()
    private var resumeFragmentsRestorable = false
    private val syncResumeFragments = Runnable {
        val depth = supportFragmentManager.backStackEntryCount
        while (resumeFragments.size > depth) {
            resumeFragments.removeAt(resumeFragments.lastIndex)
            resumeFragmentTitles.removeAt(resumeFragmentTitles.lastIndex)
        }
        ResumeState.noteStateChanged(this)
    }

    fun accountScopedPreferencesFor(sharedPreferencesName: String?): SharedPreferences? =
        when (sharedPreferencesName) {
            // AndroidX names the default file explicitly. The legacy API keys file stays separate.
            null, packageName + "_preferences" -> mSharedPreferences
            SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE -> mNavigationDrawerSharedPreferences
            SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE -> mPostDetailsSharedPreferences
            else -> {
                check(!AccountScopedKeys.isWholeFileScoped(sharedPreferencesName)) {
                    "No account-scoped SharedPreferences injected for $sharedPreferencesName"
                }
                null
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutSettingsActivity)
            if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
                ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                    val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
                    setMargins(binding.toolbarSettingsActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                    insets
                }
            }
        }
        setSupportActionBar(binding.toolbarSettingsActivity)
        resumeFragmentsRestorable = savedInstanceState == null
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.frame_layout_settings_activity, MainPreferenceFragment()).commit()
        } else {
            title = savedInstanceState.getCharSequence(TITLE_STATE)
            val screens = savedInstanceState.getStringArrayList(RESUME_FRAGMENTS_STATE)
            val titles = savedInstanceState.getStringArrayList(RESUME_FRAGMENT_TITLES_STATE)
            if (screens != null && titles != null && screens.size == titles.size) {
                resumeFragments.addAll(screens)
                resumeFragmentTitles.addAll(titles)
            }
        }
        supportFragmentManager.addOnBackStackChangedListener {
            invalidateOptionsMenu()
            // The final count is only reliable after the change callback returns.
            mHandler.removeCallbacks(syncResumeFragments)
            mHandler.post(syncResumeFragments)
            updateToolbar()
        }
        mSharedPreferences.booleanLiveData(SharedPreferencesUtils.LOCK_TOOLBAR, false).observe(this) {
            setToolbarScrollLocked(it || currentScreen is SettingsSearchFragment)
        }
    }

    private fun updateToolbar() {
        val screen = currentScreen
        setToolbarScrollLocked(lockToolbar || screen is SettingsSearchFragment)
        title = when {
            supportFragmentManager.backStackEntryCount == 0 -> getString(R.string.settings_activity_label)
            screen is SettingsSearchFragment -> getString(R.string.settings_search_settings)
            else -> SettingsScreenArgs.screenTitle(screen) ?: getString(
                when (screen) {
                    is AboutPreferenceFragment -> R.string.settings_about_master_title
                    is InterfacePreferenceFragment -> R.string.settings_interface_title
                    is FontPreferenceFragment -> R.string.settings_font_title
                    is GesturesAndButtonsPreferenceFragment -> R.string.settings_gestures_and_buttons_title
                    is PostPreferenceFragment -> R.string.settings_category_post_title
                    is GlobalSettingsManagementPreferenceFragment -> R.string.settings_global_settings_management_title
                    is APIKeysPreferenceFragment -> R.string.settings_api_keys_title
                    is DebugPreferenceFragment -> R.string.settings_debug_title
                    is MainPreferenceFragment -> R.string.settings_activity_label
                    else -> return
                }
            )
        }
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun applyCustomTheme() {
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutSettingsActivity, binding.collapsingToolbarLayoutSettingsActivity,
            binding.toolbarSettingsActivity,
        )
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_settings, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.action_search_settings)?.isVisible = currentScreen !is SettingsSearchFragment
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> {
            onBackPressedDispatcher.onBackPressed()
            true
        }
        R.id.action_search_settings -> {
            if (currentScreen !is SettingsSearchFragment) {
                navigateToSettingsFragment(SettingsSearchFragment(), getString(R.string.settings_search_settings))
            }
            true
        }
        else -> false
    }

    fun navigateToSettingsFragment(fragment: Fragment, title: CharSequence?) = openScreen(fragment, title, true)

    private fun openScreen(fragment: Fragment, screenTitle: CharSequence?, animate: Boolean) {
        val args = fragment.arguments ?: Bundle().also { fragment.arguments = it }
        SettingsScreenArgs.putScreenTitle(args, screenTitle)
        val transaction = supportFragmentManager.beginTransaction()
        if (animate) {
            transaction.setCustomAnimations(
                R.anim.enter_from_right, R.anim.exit_to_left, R.anim.enter_from_left, R.anim.exit_to_right,
            )
        }
        resumeFragments.add(fragment.javaClass.name)
        resumeFragmentTitles.add(screenTitle?.toString().orEmpty())
        transaction.replace(R.id.frame_layout_settings_activity, fragment).addToBackStack(null).commit()
        binding.appbarLayoutSettingsActivity.setExpanded(true)
        setToolbarScrollLocked(lockToolbar || fragment is SettingsSearchFragment)
        title = screenTitle
    }

    private fun setToolbarScrollLocked(locked: Boolean) {
        val toolbar = binding.collapsingToolbarLayoutSettingsActivity
        val params = toolbar.layoutParams as LayoutParams
        params.scrollFlags = if (locked) LayoutParams.SCROLL_FLAG_NO_SCROLL
            else LayoutParams.SCROLL_FLAG_SCROLL or LayoutParams.SCROLL_FLAG_ENTER_ALWAYS
        toolbar.layoutParams = params
    }

    public override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putCharSequence(TITLE_STATE, title)
        outState.putStringArrayList(RESUME_FRAGMENTS_STATE, ArrayList(resumeFragments))
        outState.putStringArrayList(RESUME_FRAGMENT_TITLES_STATE, ArrayList(resumeFragmentTitles))
    }

    override fun saveResumeState(out: Bundle) {
        super.saveResumeState(out)
        // Omit search itself but keep the destination it opened, even when returning to root.
        val screens = arrayListOf<String>()
        val titles = arrayListOf<String>()
        resumeFragments.forEachIndexed { index, name ->
            if (name != SettingsSearchFragment::class.java.name) {
                screens.add(name)
                titles.add(resumeFragmentTitles[index])
            }
        }
        out.putStringArrayList(RESUME_FRAGMENTS_STATE, screens)
        out.putStringArrayList(RESUME_FRAGMENT_TITLES_STATE, titles)
    }

    override fun restoreResumeState(state: Bundle) {
        super.restoreResumeState(state)
        if (!resumeFragmentsRestorable) return
        val screens = state.getStringArrayList(RESUME_FRAGMENTS_STATE) ?: return
        val titles = state.getStringArrayList(RESUME_FRAGMENT_TITLES_STATE) ?: return
        if (screens.size != titles.size) return
        resumeFragmentsRestorable = false
        screens.forEachIndexed { index, name ->
            val screen = try {
                supportFragmentManager.fragmentFactory.instantiate(classLoader, name)
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                // A removed screen ends the restorable part of the stack.
                return
            }
            openScreen(screen, titles[index], false)
            supportFragmentManager.executePendingTransactions()
        }
    }

    override fun onSupportNavigateUp() =
        supportFragmentManager.popBackStackImmediate() || super.onSupportNavigateUp()

    @Suppress("DEPRECATION")
    override fun onPreferenceStartFragment(caller: PreferenceFragmentCompat, pref: Preference): Boolean {
        val name = pref.fragment ?: return false
        val screen = supportFragmentManager.fragmentFactory.instantiate(classLoader, name)
        screen.arguments = Bundle(pref.extras)
        screen.setTargetFragment(caller, 0)
        navigateToSettingsFragment(screen, pref.title)
        ResumeState.noteStateChanged(this)
        return true
    }

    override fun onAccountSelected(account: Account) {
        (currentScreen as? AccountChooserBottomSheetFragment.AccountChooserListener)?.onAccountSelected(account)
    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
    }

    fun showSnackbar(stringId: Int, actionStringId: Int, onClickListener: View.OnClickListener) {
        Snackbar.make(binding.root, stringId, Snackbar.LENGTH_SHORT).setAction(actionStringId, onClickListener).show()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onRecreateActivityEvent(recreateActivityEvent: RecreateActivityEvent) {
        ActivityCompat.recreate(this)
    }
}
