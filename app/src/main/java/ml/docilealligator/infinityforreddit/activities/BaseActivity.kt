package ml.docilealligator.infinityforreddit.activities

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.Menu
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.Window
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.appcompat.widget.Toolbar
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.MenuItemCompat
import androidx.core.view.OneShotPreDrawListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_EXIT_UNTIL_COLLAPSED
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import java.util.ArrayDeque
import java.util.Locale
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.slidr.Slidr
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel
import ml.docilealligator.infinityforreddit.events.FinishViewMediaActivityEvent
import ml.docilealligator.infinityforreddit.font.ContentFontFamily
import ml.docilealligator.infinityforreddit.font.ContentFontStyle
import ml.docilealligator.infinityforreddit.font.FontFamily
import ml.docilealligator.infinityforreddit.font.FontStyle
import ml.docilealligator.infinityforreddit.font.TitleFontFamily
import ml.docilealligator.infinityforreddit.font.TitleFontStyle
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.TextToSpeechHelper
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.observeTabCentering
import ml.docilealligator.infinityforreddit.viewmodels.TextToSpeechViewModel
import org.greenrobot.eventbus.EventBus

abstract class BaseActivity : AppCompatActivity(), CustomFontReceiver, Restorable {
    companion object {
        private const val STATE_RESUME_SCROLL_Y = "RSY"
        private const val STATE_RESUME_APP_BAR_OFFSET = "RABO"
        private const val STATE_RESUME_APP_BAR_BOTTOM = "RABB"
        private const val NO_APP_BAR_OFFSET = 1
        private const val REFRESH_RATE_TAG = "RefreshRate"
        const val IGNORE_MARGIN = -1

        @JvmStatic
        fun <T : View> setMargins(view: T, left: Int, top: Int, right: Int, bottom: Int) {
            val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
            if (top >= 0) params.topMargin = top
            if (bottom >= 0) params.bottomMargin = bottom
            if (left >= 0) params.marginStart = left
            if (right >= 0) params.marginEnd = right
            view.layoutParams = params
        }
    }

    private var resumeStateClaimed = false
    private var appBarVerticalOffset = 0
    private var resumeAppBar: AppBarLayout? = null
    private var immersiveInterface = false
    private var changeStatusBarIconColor = false
    private var hasDrawerLayout = false
    private var isImmersiveInterfaceApplicable = true
    private var navBarScrim: View? = null
    private var expandedFlags = 0
    private var collapsedFlags = 0
    private var shouldTrackFullscreenMediaPeekTouchEvent = false

    // Keep the Java fields and overridable methods, plus property access for Kotlin callers.
    @get:JvmName("getCachedCustomThemeWrapper")
    lateinit var customThemeWrapper: CustomThemeWrapper
    @JvmField var typeface: Typeface? = null
    @JvmField var titleTypeface: Typeface? = null
    @JvmField var contentTypeface: Typeface? = null
    @JvmField var mSliderPanel: SliderPanel? = null
    @JvmField var mViewPager2: ViewPager2? = null
    @JvmField var accessToken: String? = null
    @JvmField var accountName: String = Account.ANONYMOUS_ACCOUNT
    @JvmField var mHandler = Handler(Looper.getMainLooper())

    abstract fun getDefaultSharedPreferences(): SharedPreferences
    abstract fun getCurrentAccountSharedPreferences(): SharedPreferences
    abstract fun getCustomThemeWrapper(): CustomThemeWrapper
    protected abstract fun applyCustomTheme()

    @get:JvmName("readDefaultSharedPreferences")
    val defaultSharedPreferences get() = getDefaultSharedPreferences()
    @get:JvmName("readCurrentAccountSharedPreferences")
    val currentAccountSharedPreferences get() = getCurrentAccountSharedPreferences()
    @get:JvmName("readTextToSpeechHelper")
    val textToSpeechHelper get() = getTextToSpeechHelper()
    @get:JvmName("readImmersiveInterfaceRespectForcedEdgeToEdge")
    val isImmersiveInterfaceRespectForcedEdgeToEdge get() = isImmersiveInterfaceRespectForcedEdgeToEdge()
    @get:JvmName("readForcedImmersiveInterface")
    val isForcedImmersiveInterface get() = isForcedImmersiveInterface()
    @get:JvmName("readImmersiveInterfaceEnabled")
    val isImmersiveInterfaceEnabled get() = isImmersiveInterfaceEnabled()
    @get:JvmName("readChangeStatusBarIconColor")
    protected val isChangeStatusBarIconColor get() = isChangeStatusBarIconColor()
    @get:JvmName("readSystemVisibilityToolbarExpanded")
    protected val systemVisibilityToolbarExpanded get() = getSystemVisibilityToolbarExpanded()
    @get:JvmName("readSystemVisibilityToolbarCollapsed")
    protected val systemVisibilityToolbarCollapsed get() = getSystemVisibilityToolbarCollapsed()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        customThemeWrapper = getCustomThemeWrapper()
        val prefs = defaultSharedPreferences
        configureLocale(prefs)
        immersiveInterface = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            prefs.getBoolean(SharedPreferencesUtils.IMMERSIVE_INTERFACE_KEY, true) &&
            (resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE ||
                !prefs.getBoolean(SharedPreferencesUtils.DISABLE_IMMERSIVE_INTERFACE_IN_LANDSCAPE_MODE, false))
        configureTheme(prefs)
        configureSystemBars()
        applyPreferredRefreshRate(window, prefs)

        val account = currentAccountSharedPreferences
        accessToken = account.getString(SharedPreferencesUtils.ACCESS_TOKEN, null)
        accountName = account.getString(SharedPreferencesUtils.ACCOUNT_NAME, null)?.takeIf { it.isNotBlank() }
            ?: Account.ANONYMOUS_ACCOUNT

        // Recents may recreate just the top screen. Recover the stack below it before any capture.
        ResumeState.seedFromSnapshot(this)
    }

    private fun configureLocale(prefs: SharedPreferences) {
        val language = prefs.getString(SharedPreferencesUtils.LANGUAGE, null)
        val system = Resources.getSystem().configuration.locales[0]
        val locale = when (language) {
            null, "", SharedPreferencesUtils.LANGUAGE_DEFAULT_VALUE -> system
            else -> Locale.forLanguageTag(language.replace("-r", "-"))
        }
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    private fun configureTheme(prefs: SharedPreferences) {
        val mode = when (SharedPreferencesUtils.getInt(
            prefs, SharedPreferencesUtils.THEME_KEY, SharedPreferencesUtils.THEME_FOLLOW_SYSTEM
        )) {
            0 -> MODE_NIGHT_NO
            1 -> MODE_NIGHT_YES
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MODE_NIGHT_FOLLOW_SYSTEM else MODE_NIGHT_AUTO_BATTERY
        }
        AppCompatDelegate.setDefaultNightMode(mode)
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        when {
            mode == MODE_NIGHT_NO || (mode != MODE_NIGHT_YES && night == Configuration.UI_MODE_NIGHT_NO) -> {
                theme.applyStyle(R.style.Theme_Normal, true)
                customThemeWrapper.themeType = CustomThemeSharedPreferencesUtils.LIGHT
            }
            prefs.getBoolean(SharedPreferencesUtils.AMOLED_DARK_KEY, false) -> {
                theme.applyStyle(R.style.Theme_Normal_AmoledDark, true)
                customThemeWrapper.themeType = CustomThemeSharedPreferencesUtils.AMOLED
            }
            else -> {
                theme.applyStyle(R.style.Theme_Normal_NormalDark, true)
                customThemeWrapper.themeType = CustomThemeSharedPreferencesUtils.DARK
            }
        }
        theme.applyStyle(prefs.enumValue(SharedPreferencesUtils.FONT_SIZE_KEY, FontStyle.Normal).resId, true)
        theme.applyStyle(prefs.enumValue(SharedPreferencesUtils.TITLE_FONT_SIZE_KEY, TitleFontStyle.Normal).resId, true)
        theme.applyStyle(prefs.enumValue(SharedPreferencesUtils.CONTENT_FONT_SIZE_KEY, ContentFontStyle.Normal).resId, true)
        theme.applyStyle(prefs.enumValue(SharedPreferencesUtils.FONT_FAMILY_KEY, FontFamily.Default).resId, true)
        theme.applyStyle(prefs.enumValue(SharedPreferencesUtils.TITLE_FONT_FAMILY_KEY, TitleFontFamily.Default).resId, true)
        theme.applyStyle(prefs.enumValue(SharedPreferencesUtils.CONTENT_FONT_FAMILY_KEY, ContentFontFamily.Default).resId, true)
    }

    private inline fun <reified T : Enum<T>> SharedPreferences.enumValue(key: String, fallback: T): T {
        val name = getString(key, null) ?: return fallback
        return kotlin.enums.enumEntries<T>().firstOrNull { it.name == name } ?: fallback
    }

    private fun configureSystemBars() {
        changeStatusBarIconColor = isImmersiveInterface() &&
            customThemeWrapper.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface
        val lightStatus = customThemeWrapper.isLightStatusBar
        val navFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && customThemeWrapper.isLightNavBar) {
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else 0
        expandedFlags = navFlags or (if (lightStatus) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else 0)
        collapsedFlags = if (changeStatusBarIconColor) expandedFlags xor View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else expandedFlags
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            enableEdgeToEdge()
            ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
                if (!isImmersiveInterface()) {
                    val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                    view.setBackgroundColor(customThemeWrapper.colorPrimary)
                    view.setPadding(bars.left, bars.top, bars.right, 0)
                    updateNavBarScrim(bars.bottom)
                }
                insets
            }
        }
        window.decorView.systemUiVisibility = expandedFlags
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (isImmersiveInterface()) {
                window.navigationBarColor = Color.TRANSPARENT
                window.statusBarColor = Color.TRANSPARENT
            } else {
                window.navigationBarColor = customThemeWrapper.navBarColor
                if (!hasDrawerLayout) window.statusBarColor = customThemeWrapper.colorPrimaryDark
            }
        }
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        claimResumeState()
    }

    /** Call early if building the UI depends on restored state. The fallback in onPostCreate is idempotent. */
    protected fun claimResumeState() {
        if (resumeStateClaimed) return
        resumeStateClaimed = true
        ResumeState.claim(this)?.let(::restoreResumeState)
    }

    override fun saveResumeState(out: Bundle) {
        val scrollY = findFirstScrollable(findViewById(android.R.id.content))?.scrollY ?: return
        if (scrollY > 0) out.putInt(STATE_RESUME_SCROLL_Y, scrollY)
    }

    override fun restoreResumeState(state: Bundle) {
        val scrollY = state.getInt(STATE_RESUME_SCROLL_Y)
        if (scrollY <= 0) return
        val content = findViewById<View>(android.R.id.content) ?: return
        OneShotPreDrawListener.add(content) {
            content.post { findFirstScrollable(content)?.scrollTo(0, scrollY) }
        }
    }

    private val offsetListener = AppBarLayout.OnOffsetChangedListener { _, offset -> appBarVerticalOffset = offset }
    private var restoreListener: ViewTreeObserver.OnGlobalLayoutListener? = null
    private var restoringAppBar: AppBarLayout? = null

    protected fun trackAppBarOffsetForResume(appBar: AppBarLayout) {
        resumeAppBar?.removeOnOffsetChangedListener(offsetListener)
        resumeAppBar = appBar
        appBar.addOnOffsetChangedListener(offsetListener)
    }

    protected fun saveResumeAppBarOffset(out: Bundle) {
        if (appBarVerticalOffset >= 0) return
        out.putInt(STATE_RESUME_APP_BAR_OFFSET, appBarVerticalOffset)
        // The header may have grown since the last offset change.
        resumeAppBar?.let { out.putInt(STATE_RESUME_APP_BAR_BOTTOM, it.bottom) }
    }

    private fun stopRestoringAppBar() {
        val observer = restoringAppBar?.viewTreeObserver
        if (observer?.isAlive == true) restoreListener?.let(observer::removeOnGlobalLayoutListener)
        restoreListener = null
        restoringAppBar = null
    }

    protected fun restoreResumeAppBarOffset(state: Bundle, appBar: AppBarLayout, scrollingChild: View?) {
        val offset = state.getInt(STATE_RESUME_APP_BAR_OFFSET)
        if (offset >= 0) return
        // Zero is a valid fully collapsed edge. Older snapshots only have an offset.
        val recordedBottom = state.getInt(STATE_RESUME_APP_BAR_BOTTOM, -1)
        stopRestoringAppBar()
        restoringAppBar = appBar
        val listener = object : ViewTreeObserver.OnGlobalLayoutListener {
            private var applied = NO_APP_BAR_OFFSET
            private var appliedHeight = 0

            override fun onGlobalLayout() {
                if (!keepWatching()) stopRestoringAppBar()
            }

            private fun keepWatching(): Boolean {
                val parent = appBar.parent as? CoordinatorLayout ?: return false
                val params = appBar.layoutParams as? CoordinatorLayout.LayoutParams ?: return false
                val behavior = params.behavior as? AppBarLayout.Behavior ?: return false
                val current = behavior.topAndBottomOffset
                val height = appBar.height
                // Movement without a remeasure means the user has scrolled. Their position wins.
                if (applied != NO_APP_BAR_OFFSET && current != applied && height == appliedHeight) return false

                // Recalculate the offset as images and descriptions arrive and grow the header.
                val target = if (recordedBottom >= 0) {
                    (recordedBottom - height).coerceIn(-appBar.totalScrollRange, 0)
                } else {
                    if (appBar.totalScrollRange < -offset) return current == 0
                    offset
                }
                if (current > target) {
                    // Use nested scrolling to keep the pinned toolbar and dependent views in sync.
                    behavior.onNestedPreScroll(
                        parent, appBar, scrollingChild ?: appBar, 0, current - target, IntArray(2), ViewCompat.TYPE_TOUCH
                    )
                    parent.dispatchDependentViewsChanged(appBar)
                }
                applied = behavior.topAndBottomOffset
                appliedHeight = height
                return recordedBottom >= 0
            }
        }
        restoreListener = listener
        appBar.viewTreeObserver.addOnGlobalLayoutListener(listener)
    }

    private fun findFirstScrollable(root: View?): View? {
        val queue = ArrayDeque<View>()
        queue.add(root ?: return null)
        while (queue.isNotEmpty()) {
            val view = queue.removeFirst()
            if (view is ScrollView || view is NestedScrollView) return view
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) queue.addLast(view.getChildAt(i))
            }
        }
        return null
    }

    private fun applyPreferredRefreshRate(window: Window, prefs: SharedPreferences) {
        val screen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay
        if (screen == null) {
            Log.w(REFRESH_RATE_TAG, "No display available")
            return
        }
        val enabled = prefs.getBoolean(SharedPreferencesUtils.FORCE_MAX_REFRESH_RATE_KEY, false)
        Log.d(REFRESH_RATE_TAG, "${javaClass.simpleName} enabled=$enabled current=${screen.mode.refreshRate}Hz")
        if (enabled) {
            val highest = screen.supportedModes.maxOfOrNull { it.refreshRate } ?: 0f
            if (highest > 0f) {
                window.attributes = window.attributes.apply { preferredRefreshRate = highest }
                Log.d(REFRESH_RATE_TAG, "Requested preferredRefreshRate = ${highest}Hz")
            }
        }
        mHandler.postDelayed({
            Log.d(REFRESH_RATE_TAG, "${javaClass.simpleName} effective refresh rate after settle = ${screen.mode.refreshRate}Hz")
        }, 1500)
    }

    private val clearTranslucency = Runnable {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) setTranslucent(false)
    }

    override fun onResume() {
        super.onResume()
        mHandler.removeCallbacks(clearTranslucency)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mSliderPanel != null) setTranslucent(true)
    }

    override fun onPause() {
        super.onPause()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mSliderPanel != null && !isFinishing) {
            mHandler.postDelayed(clearTranslucency, 500)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) textToSpeechViewModel().shutdownTextToSpeech()
    }

    override fun onDestroy() {
        mHandler.removeCallbacksAndMessages(null)
        stopRestoringAppBar()
        resumeAppBar?.removeOnOffsetChangedListener(offsetListener)
        statusBarAppBar?.removeOnOffsetChangedListener(statusListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            ViewCompat.setOnApplyWindowInsetsListener(window.decorView, null)
        }
        super.onDestroy()
    }

    private fun textToSpeechViewModel() = ViewModelProvider(this)[TextToSpeechViewModel::class.java]

    open fun getTextToSpeechHelper(): TextToSpeechHelper = textToSpeechViewModel().getTextToSpeechHelper(this)

    open fun stopTextToSpeech() = textToSpeechViewModel().stopTextToSpeech()

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!shouldTrackFullscreenMediaPeekTouchEvent) return super.dispatchTouchEvent(ev)
        if (ev.action == MotionEvent.ACTION_CANCEL || ev.action == MotionEvent.ACTION_UP) {
            shouldTrackFullscreenMediaPeekTouchEvent = false
            EventBus.getDefault().post(FinishViewMediaActivityEvent())
        }
        return true
    }

    protected open fun isChangeStatusBarIconColor() = changeStatusBarIconColor
    protected open fun getSystemVisibilityToolbarExpanded() = expandedFlags
    protected open fun getSystemVisibilityToolbarCollapsed() = collapsedFlags

    open fun isImmersiveInterfaceRespectForcedEdgeToEdge() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM || isImmersiveInterface()

    private fun isImmersiveInterface() = immersiveInterface && isImmersiveInterfaceApplicable

    open fun isForcedImmersiveInterface() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && !immersiveInterface

    open fun isImmersiveInterfaceEnabled() = immersiveInterface

    // Android 15 ignores navigationBarColor. Paint the themed strip ourselves.
    private fun updateNavBarScrim(bottomInset: Int) {
        val content = findViewById<ViewGroup>(android.R.id.content) ?: return
        val scrim = navBarScrim ?: View(this).also {
            content.addView(it, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, bottomInset, Gravity.BOTTOM))
            navBarScrim = it
        }
        if (scrim.layoutParams.height != bottomInset) {
            scrim.layoutParams = scrim.layoutParams.apply { height = bottomInset }
        }
        scrim.setBackgroundColor(customThemeWrapper.navBarColor)
        scrim.visibility = if (bottomInset > 0) View.VISIBLE else View.GONE
    }

    protected open fun setToolbarGoToTop(toolbar: Toolbar) {
        toolbar.setOnLongClickListener {
            (this as? ActivityToolbarInterface)?.onLongPress()
            true
        }
    }

    private var statusBarAppBar: AppBarLayout? = null
    private val statusListener = object : AppBarStateChangeListener() {
        override fun onStateChanged(appBarLayout: AppBarLayout, state: State) {
            window.decorView.systemUiVisibility = when (state) {
                State.COLLAPSED -> getSystemVisibilityToolbarCollapsed()
                State.EXPANDED -> getSystemVisibilityToolbarExpanded()
                State.IDLE -> return
            }
        }
    }

    protected open fun addOnOffsetChangedListener(appBarLayout: AppBarLayout) {
        statusBarAppBar?.removeOnOffsetChangedListener(statusListener)
        statusBarAppBar = appBarLayout
        appBarLayout.addOnOffsetChangedListener(statusListener)
    }

    protected open fun setTransparentStatusBarAfterToolbarCollapsed() {}

    protected open fun setHasDrawerLayout() {
        hasDrawerLayout = true
    }

    open fun setImmersiveModeNotApplicableBelowAndroid16() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) isImmersiveInterfaceApplicable = false
    }

    protected open fun applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
        appBarLayout: AppBarLayout, collapsingToolbarLayout: CollapsingToolbarLayout?, toolbar: Toolbar
    ) = applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBarLayout, collapsingToolbarLayout, toolbar, true)

    protected open fun applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
        appBarLayout: AppBarLayout,
        collapsingToolbarLayout: CollapsingToolbarLayout?,
        toolbar: Toolbar,
        setToolbarBackgroundColor: Boolean
    ) {
        val primary = customThemeWrapper.colorPrimary
        appBarLayout.setBackgroundColor(primary)
        collapsingToolbarLayout?.setContentScrimColor(primary)
        if (setToolbarBackgroundColor) {
            toolbar.setBackgroundColor(primary)
        } else if (!isImmersiveInterface()) {
            toolbar.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(primary, Color.TRANSPARENT))
        }
        val tint = customThemeWrapper.toolbarPrimaryTextAndIconColor
        toolbar.setTitleTextColor(tint)
        toolbar.setSubtitleTextColor(customThemeWrapper.toolbarSecondaryTextColor)
        toolbar.navigationIcon?.setColorFilter(tint, PorterDuff.Mode.SRC_IN)
        toolbar.overflowIcon?.setColorFilter(tint, PorterDuff.Mode.SRC_IN)
        if (typeface != null) {
            toolbar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                for (i in 0 until toolbar.childCount) {
                    (toolbar.getChildAt(i) as? TextView)?.typeface = typeface
                }
            }
        }
    }

    protected open fun applyAppBarScrollFlagsIfApplicable(collapsingToolbarLayout: CollapsingToolbarLayout) =
        applyAppBarScrollFlagsIfApplicable(collapsingToolbarLayout, null)

    protected open fun applyAppBarScrollFlagsIfApplicable(
        collapsingToolbarLayout: CollapsingToolbarLayout, tabLayout: TabLayout?
    ) {
        if (!defaultSharedPreferences.getBoolean(SharedPreferencesUtils.LOCK_TOOLBAR, false)) return
        fun lock(view: View) {
            val params = view.layoutParams as? AppBarLayout.LayoutParams ?: return
            params.scrollFlags = SCROLL_FLAG_SCROLL or SCROLL_FLAG_EXIT_UNTIL_COLLAPSED
            view.layoutParams = params
        }
        lock(collapsingToolbarLayout)
        tabLayout?.let(::lock)
    }

    @SuppressLint("RestrictedApi")
    protected open fun applyMenuItemTheme(menu: Menu): Boolean {
        if (!::customThemeWrapper.isInitialized) return true
        val tint = ColorStateList.valueOf(customThemeWrapper.toolbarPrimaryTextAndIconColor)
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            if (item is MenuItemImpl && item.requestsActionButton()) MenuItemCompat.setIconTintList(item, tint)
            Utils.setTitleWithCustomFontToMenuItem(typeface, item, null)
        }
        return true
    }

    protected open fun applyTabLayoutTheme(tabLayout: TabLayout) {
        tabLayout.observeTabCentering(this, defaultSharedPreferences)
        tabLayout.setBackgroundColor(customThemeWrapper.colorPrimary)
        tabLayout.setSelectedTabIndicatorColor(customThemeWrapper.tabLayoutWithCollapsedCollapsingToolbarTabIndicator)
        val textColor = customThemeWrapper.tabLayoutWithCollapsedCollapsingToolbarTextColor
        tabLayout.setTabTextColors(textColor, textColor)
    }

    protected open fun applyFABTheme(fab: FloatingActionButton) {
        fab.backgroundTintList = ColorStateList.valueOf(customThemeWrapper.colorAccent)
        fab.imageTintList = ColorStateList.valueOf(customThemeWrapper.fabIconColor)
    }

    protected open fun fixViewPager2Sensitivity(viewPager2: ViewPager2) {
        val recyclerView = viewPager2.getChildAt(0) as? RecyclerView ?: return
        try {
            val field = RecyclerView::class.java.getDeclaredField("mTouchSlop").apply { isAccessible = true }
            val factor = SharedPreferencesUtils.getInt(defaultSharedPreferences, SharedPreferencesUtils.TAB_SWITCHING_SENSITIVITY, "4")
            field.setInt(recyclerView, field.getInt(recyclerView) * factor)
        } catch (e: ReflectiveOperationException) {
            Log.d("BaseActivity", "Unable to adjust pager touch sensitivity", e)
        }
    }

    protected open fun setOtherActivitiesFabContentDescription(fab: FloatingActionButton, fabOption: Int) {
        val description = when (fabOption) {
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS -> R.string.content_description_submit_post
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_REFRESH -> R.string.content_description_refresh
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE -> R.string.content_description_change_sort_type
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT -> R.string.content_description_change_post_layout
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SEARCH -> R.string.content_description_search
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT -> R.string.content_description_go_to_subreddit
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_USER -> R.string.content_description_go_to_user
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS -> R.string.content_description_hide_read_posts
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_FILTER_POSTS -> R.string.content_description_filter_posts
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_TOP -> R.string.content_description_go_to_top
            else -> return
        }
        fab.contentDescription = getString(description)
    }

    protected open fun attachSliderPanelIfApplicable() {
        val prefs = defaultSharedPreferences
        if (prefs.getBoolean(SharedPreferencesUtils.SWIPE_RIGHT_TO_GO_BACK, true)) {
            mSliderPanel = Slidr.attach(this, SharedPreferencesUtils.getFloat(
                prefs, SharedPreferencesUtils.SWIPE_RIGHT_TO_GO_BACK_SENSITIVITY, "0.1"
            ))
        }
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        this.typeface = typeface
        this.titleTypeface = titleTypeface
        this.contentTypeface = contentTypeface
    }

    open fun lockSwipeRightToGoBack() {}
    open fun unlockSwipeRightToGoBack() {}

    open fun copyLink(link: String) {
        copyToClipboard(RedditLinkUtils.applyShareDomain(defaultSharedPreferences, link), R.string.copy_link_failed)
    }

    open fun copyText(text: String) = copyToClipboard(text, R.string.copy_failed)

    private fun copyToClipboard(text: String, error: Int) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
            return
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("simple text", text))
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copy_success, Toast.LENGTH_SHORT).show()
    }

    open fun shareLink(link: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, RedditLinkUtils.applyShareDomain(defaultSharedPreferences, link))
        }
        try {
            startActivity(Intent.createChooser(send, getString(R.string.share)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_activity_found_for_share, Toast.LENGTH_SHORT).show()
        }
    }

    open fun triggerBackPress() = onBackPressedDispatcher.onBackPressed()

    open fun setShouldTrackFullscreenMediaPeekTouchEvent(value: Boolean) {
        shouldTrackFullscreenMediaPeekTouchEvent = value
    }
}
