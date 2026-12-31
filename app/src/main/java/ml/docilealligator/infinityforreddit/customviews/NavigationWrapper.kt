package ml.docilealligator.infinityforreddit.customviews

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.view.Menu
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.core.view.MenuItemCompat
import com.google.android.material.badge.BadgeDrawable
import com.google.android.material.badge.BadgeUtils
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.bottomappbar.BottomAppBar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigationrail.NavigationRailView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

// Main's landscape and tablet layouts omit the bottom bar and its buttons entirely.
// The standalone FAB is present in every configuration, even when the rail header replaces it.
class NavigationWrapper(
    @JvmField val bottomAppBar: BottomAppBar?,
    @JvmField val linearLayoutBottomAppBar: LinearLayout?,
    @JvmField val option1BottomAppBar: ImageView?,
    @JvmField val option2BottomAppBar: ImageView?,
    @JvmField val option3BottomAppBar: ImageView?,
    @JvmField val option4BottomAppBar: ImageView?,
    floatingActionButton: FloatingActionButton,
    @JvmField val navigationRailView: NavigationRailView?,
    private val customThemeWrapper: CustomThemeWrapper,
    showBottomAppBar: Boolean,
) {
    @JvmField
    val floatingActionButton = if (navigationRailView != null && showBottomAppBar) {
        navigationRailView.headerView as? FloatingActionButton ?: floatingActionButton
    } else {
        navigationRailView?.visibility = View.GONE
        floatingActionButton
    }

    private val buttons = arrayOf(option1BottomAppBar, option2BottomAppBar, option3BottomAppBar, option4BottomAppBar)
    private val options = IntArray(4) { -1 }
    private var inboxCount = 0
    private var badgeDrawable: BadgeDrawable? = null
    private var badgedView: View? = null
    private var badgeLayoutListener: View.OnLayoutChangeListener? = null

    fun applyCustomTheme(bottomAppBarIconColor: Int, bottomAppBarBackgroundColor: Int) {
        if (navigationRailView == null) {
            for (button in buttons) button?.setColorFilter(bottomAppBarIconColor, PorterDuff.Mode.SRC_IN)
            bottomAppBar?.backgroundTint = ColorStateList.valueOf(bottomAppBarBackgroundColor)
        } else {
            navigationRailView.setBackgroundColor(bottomAppBarBackgroundColor)
            applyMenuItemTheme(navigationRailView.menu, bottomAppBarIconColor)
        }
    }

    @SuppressLint("RestrictedApi")
    private fun applyMenuItemTheme(menu: Menu, color: Int) {
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            if (item is MenuItemImpl && item.requestsActionButton()) {
                MenuItemCompat.setIconTintList(item, ColorStateList.valueOf(color))
            }
        }
    }

    fun bindOptionDrawableResource(vararg imageResources: Int) {
        val compact = imageResources.size == 2
        if (navigationRailView == null) {
            bottomAppBar?.visibility = View.VISIBLE
            linearLayoutBottomAppBar?.weightSum = if (compact) 3f else 5f
            val visibility = if (compact) View.GONE else View.VISIBLE
            option1BottomAppBar?.visibility = visibility
            option3BottomAppBar?.visibility = visibility
            if (compact) {
                option2BottomAppBar?.setImageResource(imageResources[0])
                option4BottomAppBar?.setImageResource(imageResources[1])
            } else {
                for (i in buttons.indices) buttons[i]?.setImageResource(imageResources[i])
            }
        } else {
            navigationRailView.visibility = View.VISIBLE
            val menu = navigationRailView.menu
            menu.findItem(R.id.navigation_rail_option_1)?.setIcon(imageResources[0])
            menu.findItem(R.id.navigation_rail_option_2)?.setIcon(imageResources[1])
            val third = menu.findItem(R.id.navigation_rail_option_3)
            val fourth = menu.findItem(R.id.navigation_rail_option_4)
            if (!compact) {
                third?.setIcon(imageResources[2])
                fourth?.setIcon(imageResources[3])
            }
            third?.isVisible = !compact
            fourth?.isVisible = !compact
        }
    }

    fun bindOptions(vararg options: Int) {
        // Clear stale slots when rebinding from four actions to two.
        this.options.fill(-1)
        if (options.size == 2 && navigationRailView == null) {
            this.options[1] = options[0]
            this.options[3] = options[1]
        } else {
            options.copyInto(this.options, endIndex = minOf(options.size, this.options.size))
        }
    }

    fun setOtherActivitiesContentDescription(context: Context, view: View, option: Int) {
        val description = when (option) {
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME -> R.string.content_description_home
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS -> R.string.content_description_subscriptions
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX -> R.string.content_description_inbox
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE -> R.string.content_description_profile
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS -> R.string.content_description_multireddits
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS -> R.string.content_description_submit_post
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH -> R.string.content_description_refresh
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE -> R.string.content_description_change_sort_type
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT -> R.string.content_description_change_post_layout
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH -> R.string.content_description_search
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT -> R.string.content_description_go_to_subreddit
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER -> R.string.content_description_go_to_user
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS -> R.string.content_description_hide_read_posts
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS -> R.string.content_description_filter_posts
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_UPVOTED -> R.string.content_description_upvoted
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_DOWNVOTED -> R.string.content_description_downvoted
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDDEN -> R.string.content_description_hidden
            SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SAVED -> R.string.content_description_saved
            else -> R.string.content_description_go_to_top
        }
        view.contentDescription = context.getString(description)
    }

    fun showNavigation() {
        bottomAppBar?.performShow()
    }

    fun hideNavigation() {
        bottomAppBar?.performHide()
    }

    fun showFab() {
        if (navigationRailView == null) floatingActionButton.show()
    }

    fun hideFab() {
        if (navigationRailView == null) floatingActionButton.hide()
    }

    @ExperimentalBadgeUtils
    fun setInboxCount(context: Context, inboxCount: Int) {
        this.inboxCount = inboxCount.coerceAtLeast(0)
        if (navigationRailView != null) return
        // The overlay belongs to the previous anchor until explicitly detached.
        detachBadge()
        if (this.inboxCount == 0) return
        val index = options.indexOfFirst {
            it == SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX ||
                it == SharedPreferencesUtils.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX
        }
        val anchor = buttons.getOrNull(index) ?: return
        badgedView = anchor
        val listener = View.OnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) applyBadge(context)
        }
        badgeLayoutListener = listener
        anchor.addOnLayoutChangeListener(listener)
        applyBadge(context)
    }

    @ExperimentalBadgeUtils
    private fun applyBadge(context: Context) {
        val anchor = badgedView ?: return
        if (inboxCount == 0 || anchor.width == 0) return
        badgeDrawable?.let { BadgeUtils.detachBadgeDrawable(it, anchor) }
        val badge = BadgeDrawable.create(context).apply {
            number = inboxCount
            backgroundColor = customThemeWrapper.colorAccent
            badgeTextColor = customThemeWrapper.buttonTextColor
            horizontalOffset = anchor.width / 2
        }
        badgeDrawable = badge
        BadgeUtils.attachBadgeDrawable(badge, anchor)
    }

    @ExperimentalBadgeUtils
    private fun detachBadge() {
        badgedView?.let { anchor ->
            badgeDrawable?.let { BadgeUtils.detachBadgeDrawable(it, anchor) }
            badgeLayoutListener?.let(anchor::removeOnLayoutChangeListener)
        }
        badgeDrawable = null
        badgeLayoutListener = null
        badgedView = null
    }
}
