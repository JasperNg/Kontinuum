@file:Suppress("DEPRECATION")

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.Toolbar
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import androidx.viewpager.widget.ViewPager
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeSettingsItem
import ml.docilealligator.infinityforreddit.customviews.slidr.Slidr
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel
import ml.docilealligator.infinityforreddit.databinding.ActivityThemePreviewBinding
import ml.docilealligator.infinityforreddit.font.ContentFontStyle
import ml.docilealligator.infinityforreddit.font.FontStyle
import ml.docilealligator.infinityforreddit.font.TitleFontStyle
import ml.docilealligator.infinityforreddit.fragments.ThemePreviewCommentsFragment
import ml.docilealligator.infinityforreddit.fragments.ThemePreviewPostsFragment
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.observeTabCentering

/** Render the actual post and comment views against the unsaved palette. */
class CustomThemePreviewActivity : AppCompatActivity(), CustomFontReceiver {
    companion object {
        const val EXTRA_CUSTOM_THEME_SETTINGS_ITEMS = "ECTSI"

        @JvmStatic
        fun <T : View> setMargins(view: T, left: Int, top: Int, right: Int, bottom: Int) =
            BaseActivity.setMargins(view, left, top, right, bottom)
    }

    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @JvmField var typeface: Typeface? = null
    @JvmField var titleTypeface: Typeface? = null
    @JvmField var contentTypeface: Typeface? = null
    lateinit var customTheme: CustomTheme
        private set

    private lateinit var binding: ActivityThemePreviewBinding
    private var slider: SliderPanel? = null
    private var topSystemBarHeight = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as Infinity).appComponent.inject(this)
        val rows = IntentCompat.getParcelableArrayListExtra(
            intent, EXTRA_CUSTOM_THEME_SETTINGS_ITEMS, CustomThemeSettingsItem::class.java,
        ) ?: return finish()
        customTheme = CustomTheme.convertSettingsItemsToCustomTheme(rows, "ThemePreview")
        applyStyles()
        binding = ActivityThemePreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()
        if (mSharedPreferences.getBoolean(Keys.SWIPE_RIGHT_TO_GO_BACK, true)) {
            slider = Slidr.attach(this, Keys.getFloat(mSharedPreferences, Keys.SWIPE_RIGHT_TO_GO_BACK_SENSITIVITY, "0.1"))
        }
        configureBars()
        setSupportActionBar(binding.toolbar)
        with(binding.subscribeSubredditChipThemePreviewActivity) {
            setOnClickListener {
                val subscribing = text.toString() == getString(R.string.subscribe)
                setText(if (subscribing) R.string.unsubscribe else R.string.subscribe)
                chipBackgroundColor = ColorStateList.valueOf(
                    if (subscribing) customTheme.subscribed else customTheme.unsubscribed,
                )
            }
        }
        with(binding.viewPagerThemePreviewActivity) {
            adapter = SectionsPagerAdapter(supportFragmentManager)
            offscreenPageLimit = 2
            addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    if (position == 0) slider?.unlock() else slider?.lock()
                }
            })
            binding.tabLayoutThemePreviewActivity.setupWithViewPager(this)
        }
    }

    private fun applyStyles() {
        val mode = when (Keys.getInt(mSharedPreferences, Keys.THEME_KEY, Keys.THEME_FOLLOW_SYSTEM)) {
            0 -> AppCompatDelegate.MODE_NIGHT_NO
            1 -> AppCompatDelegate.MODE_NIGHT_YES
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                else AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY
        }
        AppCompatDelegate.setDefaultNightMode(mode)
        val dark = when (mode) {
            AppCompatDelegate.MODE_NIGHT_NO -> false
            AppCompatDelegate.MODE_NIGHT_YES -> true
            else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_NO
        }
        val style = when {
            !dark -> R.style.Theme_Normal
            mSharedPreferences.getBoolean(Keys.AMOLED_DARK_KEY, false) -> R.style.Theme_Normal_AmoledDark
            else -> R.style.Theme_Normal_NormalDark
        }
        theme.applyStyle(style, true)
        val font = mSharedPreferences.getString(Keys.FONT_SIZE_KEY, null)
        val title = mSharedPreferences.getString(Keys.TITLE_FONT_SIZE_KEY, null)
        val content = mSharedPreferences.getString(Keys.CONTENT_FONT_SIZE_KEY, null)
        theme.applyStyle((FontStyle.entries.find { it.name == font } ?: FontStyle.Normal).resId, true)
        theme.applyStyle((TitleFontStyle.entries.find { it.name == title } ?: TitleFontStyle.Normal).resId, true)
        theme.applyStyle((ContentFontStyle.entries.find { it.name == content } ?: ContentFontStyle.Normal).resId, true)
    }

    private fun configureBars() {
        val requested = mSharedPreferences.getBoolean(Keys.IMMERSIVE_INTERFACE_KEY, true)
        val immersive = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && requested) ||
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
        val flipIcons = immersive && requested && customTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = customTheme.isLightStatusBar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            controller.isAppearanceLightNavigationBars = customTheme.isLightNavBar
            window.navigationBarColor = customTheme.navBarColor
        }
        if (immersive) configureInsets(!requested)
        binding.appbarLayoutThemePreviewActivity.addOnOffsetChangedListener(object : AppBarStateChangeListener() {
            override fun onStateChanged(appBarLayout: AppBarLayout, state: State) {
                if (state == State.IDLE) return
                val collapsed = state == State.COLLAPSED
                if (flipIcons) controller.isAppearanceLightStatusBars = customTheme.isLightStatusBar xor collapsed
                updateTabs(collapsed)
            }
        })
    }

    private fun configureInsets(forced: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (forced) {
            ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                view.setBackgroundColor(customTheme.colorPrimary)
                view.setPadding(bars.left, bars.top, bars.right, 0)
                insets
            }
        }
        ViewGroupCompat.installCompatInsetsDispatch(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = Utils.getInsets(insets, false, forced)
            topSystemBarHeight = bars.top
            val padding = Utils.convertDpToPixel(16f, this).toInt()
            with(binding) {
                setMargins(fabThemePreviewActivity, -1, -1, -1, bars.bottom)
                toolbarLinearLayoutThemePreviewActivity.setPadding(
                    padding + bars.left, toolbar.paddingTop, padding + bars.right, toolbar.paddingBottom,
                )
                viewPagerThemePreviewActivity.setPadding(bars.left, 0, bars.right, 0)
                with(linearLayoutBottomAppBarThemePreviewActivity) {
                    setPadding(paddingLeft, paddingTop, paddingRight, bars.bottom)
                }
                setMargins(toolbar, bars.left, bars.top, bars.right, -1)
                tabLayoutThemePreviewActivity.setPadding(bars.left, 0, bars.right, 0)
            }
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun updateTabs(collapsed: Boolean) = with(customTheme) {
        val text = if (collapsed) tabLayoutWithCollapsedCollapsingToolbarTextColor else tabLayoutWithExpandedCollapsingToolbarTextColor
        val indicator = if (collapsed) tabLayoutWithCollapsedCollapsingToolbarTabIndicator else tabLayoutWithExpandedCollapsingToolbarTabIndicator
        val background = if (collapsed) tabLayoutWithCollapsedCollapsingToolbarTabBackground else tabLayoutWithExpandedCollapsingToolbarTabBackground
        binding.tabLayoutThemePreviewActivity.apply {
            setTabTextColors(text, text)
            setSelectedTabIndicatorColor(indicator)
            setBackgroundColor(background)
        }
    }

    private fun applyCustomTheme() = with(binding) {
        coordinatorLayoutThemePreviewActivity.setBackgroundColor(customTheme.backgroundColor)
        appbarLayoutThemePreviewActivity.doOnLayout {
            collapsingToolbarLayoutThemePreviewActivity.scrimVisibleHeightTrigger =
                toolbar.height + tabLayoutThemePreviewActivity.height + topSystemBarHeight * 2
        }
        collapsingToolbarLayoutThemePreviewActivity.setContentScrimColor(customTheme.colorPrimary)
        subscribeSubredditChipThemePreviewActivity.setTextColor(customTheme.chipTextColor)
        subscribeSubredditChipThemePreviewActivity.chipBackgroundColor = ColorStateList.valueOf(customTheme.unsubscribed)
        applyAppBarLayoutAndToolbarTheme(appbarLayoutThemePreviewActivity, toolbar)
        extraPaddingViewThemePreviewActivity.setBackgroundColor(customTheme.colorPrimary)
        subredditNameTextViewThemePreviewActivity.setTextColor(customTheme.subreddit)
        userNameTextViewThemePreviewActivity.setTextColor(customTheme.username)
        primaryTextTextViewThemePreviewActivity.setTextColor(customTheme.primaryTextColor)
        secondaryTextTextViewThemePreviewActivity.setTextColor(customTheme.secondaryTextColor)
        bottomNavigationThemePreviewActivity.setBackgroundTint(ColorStateList.valueOf(customTheme.bottomAppBarBackgroundColor))
        listOf(
            subscriptionsBottomAppBarThemePreviewActivity, multiRedditBottomAppBarThemePreviewActivity,
            messageBottomAppBarThemePreviewActivity, profileBottomAppBarThemePreviewActivity,
        ).forEach { it.setColorFilter(customTheme.bottomAppBarIconColor, PorterDuff.Mode.SRC_IN) }
        applyTabLayoutTheme(tabLayoutThemePreviewActivity)
        applyFABTheme(fabThemePreviewActivity)
        typeface?.let { font ->
            subredditNameTextViewThemePreviewActivity.typeface = font
            userNameTextViewThemePreviewActivity.typeface = font
            primaryTextTextViewThemePreviewActivity.typeface = font
            secondaryTextTextViewThemePreviewActivity.typeface = font
            subscribeSubredditChipThemePreviewActivity.typeface = font
        }
    }

    protected fun applyAppBarLayoutAndToolbarTheme(appBarLayout: AppBarLayout, toolbar: Toolbar) {
        appBarLayout.setBackgroundColor(customTheme.colorPrimary)
        val primary = customTheme.toolbarPrimaryTextAndIconColor
        toolbar.setTitleTextColor(primary)
        toolbar.setSubtitleTextColor(customTheme.toolbarSecondaryTextColor)
        toolbar.navigationIcon?.setColorFilter(primary, PorterDuff.Mode.SRC_IN)
        toolbar.overflowIcon?.setColorFilter(primary, PorterDuff.Mode.SRC_IN)
        typeface?.let { font ->
            toolbar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                toolbar.children.filterIsInstance<TextView>().forEach { it.typeface = font }
            }
        }
    }

    protected fun applyTabLayoutTheme(tabLayout: TabLayout) {
        tabLayout.observeTabCentering(this, mSharedPreferences)
        tabLayout.setBackgroundColor(customTheme.colorPrimary)
        tabLayout.setSelectedTabIndicatorColor(customTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator)
        val color = customTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor
        tabLayout.setTabTextColors(color, color)
    }

    protected fun applyFABTheme(fab: FloatingActionButton) {
        fab.backgroundTintList = ColorStateList.valueOf(customTheme.colorAccent)
        fab.imageTintList = ColorStateList.valueOf(customTheme.fabIconColor)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return false
        finish()
        return true
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        this.typeface = typeface
        this.titleTypeface = titleTypeface
        this.contentTypeface = contentTypeface
    }

    private inner class SectionsPagerAdapter(manager: FragmentManager) :
        FragmentPagerAdapter(manager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
        override fun getItem(position: Int): Fragment =
            if (position == 0) ThemePreviewPostsFragment() else ThemePreviewCommentsFragment()

        override fun getCount() = 2
        override fun getPageTitle(position: Int) = Utils.getTabTextWithCustomFont(
            typeface, getString(if (position == 0) R.string.posts else R.string.comments),
        )
    }
}
