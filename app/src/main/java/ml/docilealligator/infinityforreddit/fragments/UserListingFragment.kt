@file:Suppress("DEPRECATION")

package ml.docilealligator.infinityforreddit.fragments

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.user.UserListingViewModel
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import retrofit2.Retrofit

class UserListingFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_IS_GETTING_USER_INFO = "EIGUI"
        const val EXTRA_IS_MULTI_SELECTION = "EIMS"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mUserListingViewModel: UserListingViewModel
    private val listing = ListingState()
    private var sort = SortType(SortType.Type.RELEVANCE)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val selecting = arguments?.getBoolean(EXTRA_IS_GETTING_USER_INFO) == true
        val multi = arguments?.getBoolean(EXTRA_IS_MULTI_SELECTION) == true
        val query = arguments?.getString(EXTRA_QUERY).orEmpty()
        sort = mSortTypeSharedPreferences.searchOrder(SharedPreferencesUtils.SORT_TYPE_SEARCH_USER)
        val nsfw = mNsfwAndSpoilerSharedPreferences.getBoolean(
            AccountScope.key(host.accountName, SharedPreferencesUtils.NSFW_BASE), false,
        )
        val factory = UserListingViewModel.Factory(
            mExecutor, host.mHandler, mRetrofit, query, sort, nsfw,
        )
        val vm = ViewModelProvider(this, factory)[UserListingViewModel::class.java]
        mUserListingViewModel = vm
        val actions = SubscriptionActions(host, mExecutor, mRedditDataRoomDatabase, mOauthRetrofit, mRetrofit)
        val subscriptions = if (multi) null else actions.subscriptions(true)
        return host.listingView(mCustomThemeWrapper, listing) {
            val added = subscriptions?.names().orEmpty()
            host.PagedListing(
                listing, vm.users, vm.initialLoadingState, vm.paginationNetworkState, vm.hasUser(),
                R.string.no_users, R.string.search_users_error, ::refresh, vm::retryLoadingMore, { it.name },
            ) { _, result ->
                var checked by remember(result) { mutableStateOf(result.isSelected) }
                ListingRow(
                    result.name, result.iconUrl, user = true,
                    onClick = {
                        when {
                            multi -> {
                                checked = !checked
                                result.isSelected = checked
                            }
                            selecting -> host.returnSelection(result.name, result.iconUrl, true)
                            else -> host.openProfile(result.name, true)
                        }
                    },
                ) {
                    if (multi) Checkbox(checked, onCheckedChange = null)
                    else if (result.name.lowercase() !in added) actions.FollowButton(result.name, false, confirm = true)
                }
            }
        }
    }

    fun changeSortType(sortType: SortType) {
        sort = sortType
        if (::mUserListingViewModel.isInitialized) {
            mSortTypeSharedPreferences.edit().putString(SharedPreferencesUtils.SORT_TYPE_SEARCH_USER, sort.type.name).apply()
            mUserListingViewModel.changeSortType(sort)
        }
    }

    fun getSortType(): SortType = sort
    fun goBackToTop() = listing.goBackToTop()
    override fun applyTheme() = listing.applyTheme()

    override fun refresh() {
        if (::mUserListingViewModel.isInitialized) mUserListingViewModel.refresh()
    }

    fun getSelectedUsernames(): ArrayList<String>? {
        if (!::mUserListingViewModel.isInitialized) return null
        return mUserListingViewModel.users.value?.mapNotNullTo(ArrayList()) { row ->
            row?.takeIf { it.isSelected }?.name
        }
    }
}
