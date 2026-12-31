@file:Suppress("DEPRECATION")

package ml.docilealligator.infinityforreddit.fragments

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModelProvider
import androidx.paging.PagedList
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.state.NetworkState
import ml.docilealligator.infinityforreddit.subreddit.ExcludedSubreddits
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditListingViewModel
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import retrofit2.Retrofit

class SubredditListingFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_IS_GETTING_SUBREDDIT_INFO = "EIGSI"
        const val EXTRA_IS_MULTI_SELECTION = "EIMS"
        const val EXTRA_ALREADY_ADDED_SUBREDDITS = "EAAS"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mSubredditListingViewModel: SubredditListingViewModel
    private val listing = ListingState()
    private var sort = SortType(SortType.Type.RELEVANCE)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val selecting = arguments?.getBoolean(EXTRA_IS_GETTING_SUBREDDIT_INFO) == true
        val multi = arguments?.getBoolean(EXTRA_IS_MULTI_SELECTION) == true
        val query = arguments?.getString(EXTRA_QUERY)
        sort = mSortTypeSharedPreferences.searchOrder(SharedPreferencesUtils.SORT_TYPE_SEARCH_SUBREDDIT)
        val nsfw = mNsfwAndSpoilerSharedPreferences.getBoolean(
            AccountScope.key(host.accountName, SharedPreferencesUtils.NSFW_BASE), false,
        )
        val excluded = arguments?.getStringArrayList(EXTRA_ALREADY_ADDED_SUBREDDITS)
            ?.let(::ExcludedSubreddits) ?: ExcludedSubreddits.NONE
        val factory = SubredditListingViewModel.Factory(
            mExecutor, host.mHandler, mRetrofit, mOauthRetrofit, query, sort, host.accessToken, host.accountName, nsfw, excluded,
        )
        val vm = ViewModelProvider(this, factory)[SubredditListingViewModel::class.java]
        mSubredditListingViewModel = vm
        val actions = SubscriptionActions(host, mExecutor, mRedditDataRoomDatabase, mOauthRetrofit, mRetrofit)
        val subscriptions = if (multi) null else actions.subscriptions(false)
        return host.listingView(mCustomThemeWrapper, listing) {
            val added = subscriptions?.names().orEmpty()
            host.PagedListing(
                listing, vm.subreddits, vm.initialLoadingState, vm.paginationNetworkState, vm.hasSubredditLiveData(),
                R.string.no_subreddits, R.string.search_subreddits_error, ::refresh, vm::retryLoadingMore, { it.name },
            ) { _, result ->
                var checked by remember(result) { mutableStateOf(result.isSelected) }
                ListingRow(
                    result.name, result.iconUrl, detail = stringResource(R.string.subscribers_number_detail, result.nSubscribers),
                    onClick = {
                        when {
                            multi -> {
                                checked = !checked
                                result.isSelected = checked
                            }
                            selecting -> host.returnSelection(result.name, result.iconUrl, false)
                            else -> host.openProfile(result.name, false)
                        }
                    },
                ) {
                    if (multi) Checkbox(checked, onCheckedChange = null)
                    else if (result.name.lowercase() !in added) actions.SubscribeButton(result.name, false, confirm = true)
                }
            }
        }
    }

    fun changeSortType(sortType: SortType) {
        sort = sortType
        if (::mSubredditListingViewModel.isInitialized) {
            mSortTypeSharedPreferences.edit().putString(SharedPreferencesUtils.SORT_TYPE_SEARCH_SUBREDDIT, sort.type.name).apply()
            mSubredditListingViewModel.changeSortType(sort)
        }
    }

    fun getSortType(): SortType = sort
    fun goBackToTop() = listing.goBackToTop()
    override fun applyTheme() = listing.applyTheme()

    override fun refresh() {
        if (::mSubredditListingViewModel.isInitialized) mSubredditListingViewModel.refresh()
    }

    fun getSelectedSubredditNames(): ArrayList<SubredditData>? {
        if (!::mSubredditListingViewModel.isInitialized) return null
        return mSubredditListingViewModel.subreddits.value?.mapNotNullTo(ArrayList()) { row ->
            row?.takeIf { it.isSelected }
        }
    }
}

internal fun SharedPreferences.searchOrder(key: String): SortType {
    val stored = getString(key, null)
    return SortType(SortType.Type.entries.find { it.name.equals(stored, ignoreCase = true) } ?: SortType.Type.RELEVANCE)
}

/** PagedList appends in place without a LiveData emission. Publish immutable snapshots and
 * signal access only for composed rows, so reading keys never requests a page. */
@Composable
internal fun <T : Any> BaseActivity.PagedListing(
    listing: ListingState,
    source: LiveData<PagedList<T>>,
    initial: LiveData<NetworkState>,
    pagination: LiveData<NetworkState>,
    hasItems: LiveData<Boolean>,
    emptyLabel: Int,
    errorLabel: Int,
    refresh: () -> Unit,
    retry: () -> Unit,
    itemKey: (T) -> String,
    row: @Composable (Int, T) -> Unit,
) {
    val current by source.observeAsState()
    val pages = current
    val load by initial.observeAsState()
    val next by pagination.observeAsState()
    val available by hasItems.observeAsState()
    var snapshot by remember(pages) { mutableStateOf(pages?.snapshot().orEmpty()) }
    DisposableEffect(pages) {
        val callback = object : PagedList.Callback() {
            private fun update() { snapshot = pages?.snapshot().orEmpty() }
            override fun onChanged(position: Int, count: Int) = update()
            override fun onInserted(position: Int, count: Int) = update()
            override fun onRemoved(position: Int, count: Int) = update()
        }
        pages?.addWeakCallback(callback)
        snapshot = pages?.snapshot().orEmpty()
        onDispose { pages?.removeWeakCallback(callback) }
    }
    val rows = snapshot
    val loading = load?.status == NetworkState.Status.LOADING
    KontinuumPullToRefreshBox(loading && rows.isNotEmpty(), refresh) {
        ListingColumn(listing) {
            when {
                load?.status == NetworkState.Status.FAILED -> item("error", "error") {
                    KontinuumErrorView(stringResource(errorLabel), refresh, Modifier.fillParentMaxSize())
                }
                rows.isEmpty() -> item("status", "status") {
                    if (!loading && available == false) {
                        KontinuumEmptyView(stringResource(emptyLabel), Modifier.fillParentMaxSize())
                    } else KontinuumLoadingView(Modifier.fillParentMaxSize())
                }
                else -> {
                    // Forward-only pages sometimes overlap at a Reddit cursor.
                    items(rows.size, key = { index -> "$index:" + rows[index]?.let(itemKey) }, contentType = { "result" }) { index ->
                        LaunchedEffect(pages, index) {
                            if (pages != null && index in pages.indices) pages.loadAround(index)
                        }
                        rows[index]?.let { row(index, it) }
                    }
                    if (!loading) when (next?.status) {
                        NetworkState.Status.LOADING -> item("more", "loading") {
                            KontinuumLoadingView(Modifier.fillMaxWidth().height(72.dp))
                        }
                        NetworkState.Status.FAILED -> item("retry", "error") {
                            KontinuumErrorView(stringResource(errorLabel), retry, Modifier.fillMaxWidth())
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
