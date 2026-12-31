package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.SharedPreferences
import androidx.recyclerview.widget.ConcatAdapter
import com.bumptech.glide.Glide
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class NavigationDrawerRecyclerViewMergedAdapter(
    baseActivity: BaseActivity,
    sharedPreferences: SharedPreferences,
    nsfwAndSpoilerSharedPreferences: SharedPreferences,
    navigationDrawerSharedPreferences: SharedPreferences,
    securitySharedPreferences: SharedPreferences,
    customThemeWrapper: CustomThemeWrapper,
    accountName: String,
    showRecentlyVisited: Boolean,
    itemClickListener: ItemClickListener,
) {
    private val glide = Glide.with(baseActivity)
    private val loggedIn = accountName != Account.ANONYMOUS_ACCOUNT
    private val header = HeaderSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, glide, accountName, sharedPreferences,
        navigationDrawerSharedPreferences, securitySharedPreferences,
        object : HeaderSectionRecyclerViewAdapter.PageToggle {
            override fun openAccountManagement() = openAccountSection()
            override fun closeAccountManagement() = closeAccountManagement(false)
        }
    )
    private val account = AccountSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, navigationDrawerSharedPreferences, loggedIn, showRecentlyVisited, itemClickListener
    )
    private val reddit = RedditSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, navigationDrawerSharedPreferences, itemClickListener
    )
    private val post = PostSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, navigationDrawerSharedPreferences, itemClickListener
    )
    private val moderation = ModerationSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, navigationDrawerSharedPreferences, itemClickListener
    )
    private val preference = PreferenceSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, accountName, sharedPreferences,
        nsfwAndSpoilerSharedPreferences, navigationDrawerSharedPreferences, itemClickListener
    )
    private val favorites = FavoriteSubscribedSubredditsSectionRecyclerViewAdapter(
        baseActivity, glide, customThemeWrapper, navigationDrawerSharedPreferences, itemClickListener
    )
    private val subscriptions = SubscribedSubredditsRecyclerViewAdapter(
        baseActivity, glide, customThemeWrapper, navigationDrawerSharedPreferences, itemClickListener
    )
    private val accountManagement = AccountManagementSectionRecyclerViewAdapter(
        baseActivity, customThemeWrapper, glide, loggedIn, itemClickListener
    )

    // Moderation stays off the main page until its menu is enabled.
    private val sections = arrayOf(account, reddit, post, preference, favorites, subscriptions)
    private val mainPage = ConcatAdapter(header, *sections)

    fun getConcatAdapter() = mainPage

    fun openAccountSection() {
        sections.forEach { mainPage.removeAdapter(it) }
        mainPage.addAdapter(accountManagement)
    }

    fun openAccountManagementPage() {
        if (isInAccountManagementPage()) return
        openAccountSection()
        header.openAccountManagement(true)
    }

    fun isInAccountManagementPage() = accountManagement in mainPage.adapters

    fun closeAccountManagement(refreshHeader: Boolean) {
        mainPage.removeAdapter(accountManagement)
        sections.forEach { mainPage.addAdapter(it) }
        if (refreshHeader) header.closeAccountManagement(true)
    }

    fun updateAccountInfo(profileImageUrl: String?, bannerImageUrl: String?, karma: Int) =
        header.updateAccountInfo(profileImageUrl, bannerImageUrl, karma)

    fun setRequireAuthToAccountSection(requireAuthToAccountSection: Boolean) =
        header.setRequireAuthToAccountSection(requireAuthToAccountSection)

    fun setShowAvatarOnTheRightInTheNavigationDrawer(showAvatarOnTheRightInTheNavigationDrawer: Boolean) =
        header.setShowAvatarOnTheRightInTheNavigationDrawer(showAvatarOnTheRightInTheNavigationDrawer)

    fun changeAccountsDataset(accounts: List<Account>?) =
        accountManagement.changeAccountsDataset(accounts)

    fun setWebLoggedIn(webLoggedIn: Boolean) =
        accountManagement.setWebLoggedIn(webLoggedIn)

    fun setShowRecentlyVisited(showRecentlyVisited: Boolean) =
        account.setShowRecentlyVisited(showRecentlyVisited)

    fun setInboxCount(inboxCount: Int) =
        account.setInboxCount(inboxCount)

    fun setNSFWEnabled(isNSFWEnabled: Boolean) =
        preference.setNSFWEnabled(isNSFWEnabled)

    fun setShowThumbnailOnTheLeft(showThumbnailOnTheLeft: Boolean) =
        preference.setShowThumbnailOnTheLeft(showThumbnailOnTheLeft)

    fun setResumeWhereILeftOff(resumeWhereILeftOff: Boolean) =
        preference.setResumeWhereILeftOff(resumeWhereILeftOff)

    fun setFavoriteSubscribedSubreddits(favoriteSubscribedSubreddits: List<SubscribedSubredditData>?) =
        favorites.setFavoriteSubscribedSubreddits(favoriteSubscribedSubreddits)

    fun setSubscribedSubreddits(subscribedSubreddits: List<SubscribedSubredditData>?) =
        subscriptions.setSubscribedSubreddits(subscribedSubreddits)

    fun setHideKarma(hideKarma: Boolean) =
        header.setHideKarma(hideKarma)

    // Re-reads the collapse/hide section settings and applies them live to each section,
    // so the navigation drawer updates without an app restart.
    fun refreshNavigationDrawerSections(prefs: SharedPreferences) {
        account.setCollapseAccountSection(
                prefs.getBoolean(SharedPreferencesUtils.COLLAPSE_ACCOUNT_SECTION, false))
        reddit.setCollapseRedditSection(
                prefs.getBoolean(SharedPreferencesUtils.COLLAPSE_REDDIT_SECTION, false))
        post.setCollapsePostSection(
                prefs.getBoolean(SharedPreferencesUtils.COLLAPSE_POST_SECTION, false))
        preference.setCollapsePreferencesSection(
                prefs.getBoolean(SharedPreferencesUtils.COLLAPSE_PREFERENCES_SECTION, false))
        favorites.setCollapseFavoriteSubredditsSection(
                prefs.getBoolean(SharedPreferencesUtils.COLLAPSE_FAVORITE_SUBREDDITS_SECTION, false))
        favorites.setHideFavoriteSubredditsSection(
                prefs.getBoolean(SharedPreferencesUtils.HIDE_FAVORITE_SUBREDDITS_SECTION, false))
        subscriptions.setCollapseSubscribedSubredditsSection(
                prefs.getBoolean(SharedPreferencesUtils.COLLAPSE_SUBSCRIBED_SUBREDDITS_SECTION, false))
        subscriptions.setHideSubscribedSubredditsSection(
                prefs.getBoolean(SharedPreferencesUtils.HIDE_SUBSCRIBED_SUBREDDITS_SECTIONS, false))
        preference.refreshVisibleRows(prefs)
    }

    fun setIsMod(isMod: Boolean) =
        moderation.setIsMod(isMod)

    interface ItemClickListener {
        fun onMenuClick(stringId: Int)
        fun onMenuLongClick(stringId: Int)
        fun onSubscribedSubredditClick(subredditName: String)
        fun onAccountClick(accountName: String)
        fun onAccountLongClick(accountName: String)
    }
}
