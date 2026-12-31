package ml.docilealligator.infinityforreddit.fragments

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModelProvider
import java.util.HashSet
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.ChangeAnonymousSubredditSubscriptionEvent
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedType
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedViewModel
import ml.docilealligator.infinityforreddit.subreddit.SubredditSubscription
import ml.docilealligator.infinityforreddit.ui.components.KontinuumEmptyView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumLoadingView
import ml.docilealligator.infinityforreddit.user.UserFollowing
import ml.docilealligator.infinityforreddit.user.UserSaving
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class RecentlyVisitedListingFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_TYPE = "ET"
        const val EXTRA_SEARCH_QUERY = "ESQ"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val listing = ListingState()
    private var model: RecentlyVisitedViewModel? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val type = arguments?.getInt(EXTRA_TYPE) ?: RecentlyVisitedType.SUBREDDIT
        val users = type == RecentlyVisitedType.USER
        val factory = RecentlyVisitedViewModel.Factory(mRedditDataRoomDatabase, host.accountName, type)
        val vm = ViewModelProvider(this, factory)[RecentlyVisitedViewModel::class.java]
        model = vm
        if (savedInstanceState == null) arguments?.getString(EXTRA_SEARCH_QUERY)?.let(vm::setSearchQuery)
        val actions = SubscriptionActions(host, mExecutor, mRedditDataRoomDatabase, mOauthRetrofit, mRetrofit)
        val saved = if (users) mRedditDataRoomDatabase.subscribedUserDao().getSavedUserNames(host.accountName) else null
        val added = actions.subscriptions(users)
        return host.listingView(mCustomThemeWrapper, listing) {
            val recent by vm.recentlyVisited.observeAsState()
            val addedNames = added.names()
            val savedNames = saved?.names().orEmpty()
            when {
                recent == null -> KontinuumLoadingView()
                recent.isNullOrEmpty() -> KontinuumEmptyView(
                    stringResource(if (users) R.string.no_users_visited_yet else R.string.no_subreddits_visited_yet),
                )
                else -> host.ListingColumn(listing, fastScroll = true) {
                    items(recent.orEmpty(), key = { it.name }, contentType = { type }) { item ->
                        val key = item.name.lowercase()
                        ListingRow(item.name, item.iconUrl, users, onClick = { host.openProfile(item.name, users) }) {
                            if (users) {
                                actions.UserButtons(item.name, item.iconUrl, key in addedNames, key in savedNames)
                            } else {
                                actions.SubscribeButton(item.name, key in addedNames)
                            }
                        }
                    }
                }
            }
        }
    }

    fun setSearchQuery(searchQuery: String) { model?.setSearchQuery(searchQuery) }
    fun goBackToTop() = listing.goBackToTop()
    override fun applyTheme() = listing.applyTheme()
}

@Composable
internal fun LiveData<List<String>>.names(): Set<String> {
    val names by observeAsState()
    return remember(names) { names.orEmpty().filterNotNull().mapTo(HashSet()) { it.lowercase() } }
}

/** Room drives the buttons across search, subscriptions and history, including anonymous accounts. */
internal class SubscriptionActions(
    private val host: BaseActivity,
    private val executor: Executor,
    private val database: RedditDataRoomDatabase,
    private val oauth: Retrofit,
    private val retrofit: Retrofit,
) {
    private val account = host.accountName
    private val anonymous = account == Account.ANONYMOUS_ACCOUNT
    private val handler = host.mHandler
    private val token = host.accessToken

    fun subscriptions(users: Boolean) = if (users) {
        database.subscribedUserDao().getFollowedUserNames(account)
    } else {
        database.subscribedSubredditDao().getSubscribedSubredditNames(account)
    }

    @Composable
    fun SubscribeButton(name: String, subscribed: Boolean, confirm: Boolean = false) {
        ListingAction(
            if (subscribed) R.drawable.ic_remove_day_night_24dp else R.drawable.ic_add_day_night_24dp,
            if (subscribed) R.string.unsubscribe_subreddit else R.string.subscribe_subreddit,
        ) {
            val listener = object : SubredditSubscription.SubredditSubscriptionListener {
                override fun onSubredditSubscriptionSuccess() {
                    if (confirm) host.toast(R.string.subscribed)
                    if (anonymous) EventBus.getDefault().post(ChangeAnonymousSubredditSubscriptionEvent())
                }

                override fun onSubredditSubscriptionFail() {
                    host.toast(if (subscribed) R.string.unsubscribe_failed else R.string.subscribe_failed)
                }

                override fun onSubredditSubscriptionNSFWBlocked() {
                    host.toast(R.string.cannot_subscribe_nsfw_subreddit_anonymous)
                }
            }
            with(SubredditSubscription) {
                when {
                    anonymous && subscribed -> anonymousUnsubscribeToSubreddit(executor, handler, database, name, listener)
                    anonymous -> anonymousSubscribeToSubreddit(executor, handler, retrofit, database, name, listener)
                    subscribed -> unsubscribeToSubreddit(executor, handler, oauth, token, name, account, database, listener)
                    else -> subscribeToSubreddit(executor, handler, oauth, retrofit, token, name, account, database, listener)
                }
            }
        }
    }

    @Composable
    fun UserButtons(name: String, icon: String?, followed: Boolean, saved: Boolean) {
        FollowButton(name, followed)
        ListingAction(
            if (saved) R.drawable.ic_bookmark_day_night_24dp else R.drawable.ic_bookmark_border_day_night_24dp,
            if (saved) R.string.unsave_user else R.string.save_user,
        ) {
            if (saved) UserSaving.unsaveUser(executor, handler, database, account, name) {}
            else UserSaving.saveUser(executor, handler, database, account, name, icon) {}
        }
    }

    @Composable
    fun FollowButton(name: String, followed: Boolean, confirm: Boolean = false) {
        ListingAction(
            if (followed) R.drawable.ic_follow_24dp else R.drawable.ic_follow_border_24dp,
            if (followed) R.string.unfollow_user else R.string.follow_user,
        ) {
            val listener = object : UserFollowing.UserFollowingListener {
                override fun onUserFollowingSuccess() {
                    if (confirm) host.toast(R.string.followed)
                }

                override fun onUserFollowingFail() {
                    host.toast(if (followed) R.string.unfollow_failed else R.string.follow_failed)
                }
            }
            with(UserFollowing) {
                when {
                    anonymous && followed -> anonymousUnfollowUser(executor, handler, name, database, listener)
                    anonymous -> anonymousFollowUser(executor, handler, retrofit, name, database, listener)
                    followed -> unfollowUser(executor, handler, oauth, retrofit, token, name, account, database, listener)
                    else -> followUser(executor, handler, oauth, retrofit, token, name, account, database, listener)
                }
            }
        }
    }
}
