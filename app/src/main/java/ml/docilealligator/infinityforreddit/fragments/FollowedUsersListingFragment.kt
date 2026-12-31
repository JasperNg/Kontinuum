package ml.docilealligator.infinityforreddit.fragments

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserViewModel
import ml.docilealligator.infinityforreddit.thing.FavoriteThing
import retrofit2.Retrofit

class FollowedUsersListingFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_IS_USER_SELECTION = "EIUS"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mSubscribedUserViewModel: SubscribedUserViewModel
    private val listing = ListingState()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val factory = SubscribedUserViewModel.Factory(mRedditDataRoomDatabase, host.accountName)
        mSubscribedUserViewModel = ViewModelProvider(this, factory)[SubscribedUserViewModel::class.java]
        val selecting = arguments?.getBoolean(EXTRA_IS_USER_SELECTION) == true
        val actions = SubscriptionActions(host, mExecutor, mRedditDataRoomDatabase, mOauthRetrofit, mRetrofit)
        return host.listingView(mCustomThemeWrapper, listing) {
            val users by mSubscribedUserViewModel.allSubscribedUsers.observeAsState()
            val (favorites, others) = remember(users) { users.orEmpty().partition { it.isFavorite } }
            host.SubscriptionList(listing, users == null, users.isNullOrEmpty(), R.string.no_users) {
                favoriteSections(favorites, others, { it.name }) { user ->
                    ListingRow(user.name, user.iconUrl, user = true, onClick = {
                        if (selecting) host.returnSelection(user.name, user.iconUrl, true)
                        else host.openProfile(user.name, true)
                    }) {
                        actions.UserButtons(user.name, user.iconUrl, user.isFollowed, user.isSaved)
                        FavoriteButton(user.isFavorite) {
                            val change = if (user.isFavorite) FavoriteThing::unfavoriteUser else FavoriteThing::favoriteUser
                            change(mExecutor, host.mHandler, mOauthRetrofit, mRedditDataRoomDatabase, host.accessToken,
                                host.accountName, user, host.favoriteListener(user.isFavorite))
                        }
                    }
                }
            }
        }
    }

    fun changeSearchQuery(searchQuery: String) {
        if (::mSubscribedUserViewModel.isInitialized) mSubscribedUserViewModel.setSearchQuery(searchQuery)
    }

    fun goBackToTop() = listing.goBackToTop()
    override fun stopRefreshProgressbar() { listing.refreshing = false }
    override fun applyTheme() = listing.applyTheme()
}
