package ml.docilealligator.infinityforreddit.fragments

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.ViewMultiRedditDetailActivity
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit
import ml.docilealligator.infinityforreddit.bottomsheetfragments.MultiRedditOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.FavoriteMultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditViewModel
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import retrofit2.Retrofit

open class MultiRedditListingFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_IS_MULTIREDDIT_SELECTION = "EIMS"
        const val EXTRA_IS_FOLLOWED = "EIF"
    }

    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mMultiRedditViewModel: MultiRedditViewModel
    private val listing = ListingState()
    private var query = "%"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val selecting = arguments?.getBoolean(EXTRA_IS_MULTIREDDIT_SELECTION) == true
        val followed = arguments?.getBoolean(EXTRA_IS_FOLLOWED) ?: (this is FollowedMultiRedditListingFragment)
        val factory = MultiRedditViewModel.Factory(mRedditDataRoomDatabase, host.accountName, followed)
        mMultiRedditViewModel = ViewModelProvider(this, factory)[MultiRedditViewModel::class.java]
        if (followed) {
            // The host reports completion only for owned feeds. Saved feeds are local.
            mMultiRedditViewModel.allMultiReddits.observe(viewLifecycleOwner) { stopRefreshProgressbar() }
        }
        return host.listingView(mCustomThemeWrapper, listing) {
            val feeds by mMultiRedditViewModel.allMultiReddits.observeAsState()
            val rows = feeds.orEmpty()
            val groups = remember(rows) { if (followed) rows.groupByFeedOwner() else emptyMap() }
            val favorites = remember(rows) { rows.filter { it.isFavorite } }
            val row: @Composable (MultiReddit) -> Unit = { feed ->
                ListingRow(
                    feed.displayName, feed.iconUrl,
                    onLongClick = if (selecting) null else ({ showOptions(feed) }),
                    onClick = { openFeed(host, feed, selecting) },
                ) {
                    FavoriteButton(feed.isFavorite) { toggleFavorite(host, feed, followed) }
                }
            }
            host.SubscriptionList(
                listing, feeds == null, rows.isEmpty(), R.string.no_multi_reddits, multi = true,
                refreshLocal = if (followed) ({ mMultiRedditViewModel.setSearchQuery(query) }) else null,
            ) {
                if (followed) {
                    groups.forEach { (owner, group) ->
                        item("owner:$owner", "header") { ListingHeader(owner) }
                        items(group, key = { it.path }, contentType = { "feed" }) { row(it) }
                    }
                } else {
                    favoriteSections(favorites, rows, { it.path }, row)
                }
            }
        }
    }

    private fun openFeed(host: BaseActivity, feed: MultiReddit, selecting: Boolean) {
        if (selecting) {
            host.setResult(Activity.RESULT_OK, Intent().apply {
                putExtra(SelectThingReturnKey.RETRUN_EXTRA_MULTIREDDIT, feed)
                putExtra(SelectThingReturnKey.RETURN_EXTRA_THING_TYPE, SelectThingReturnKey.THING_TYPE.MULTIREDDIT)
            })
            host.finish()
        } else {
            host.startActivity(Intent(host, ViewMultiRedditDetailActivity::class.java).apply {
                putExtra(ViewMultiRedditDetailActivity.EXTRA_MULTIREDDIT_DATA, feed)
                putExtra(ViewMultiRedditDetailActivity.EXTRA_IS_ANONYMOUS_MULTIREDDIT, host.accountName == Account.ANONYMOUS_ACCOUNT)
            })
        }
    }

    private fun showOptions(feed: MultiReddit) {
        if (parentFragmentManager.isStateSaved) return
        MultiRedditOptionsBottomSheetFragment().apply {
            arguments = Bundle().apply { putParcelable(MultiRedditOptionsBottomSheetFragment.EXTRA_MULTI_REDDIT, feed) }
        }.show(parentFragmentManager, null)
    }

    private fun toggleFavorite(host: BaseActivity, feed: MultiReddit, followed: Boolean) {
        val favorite = !feed.isFavorite
        if (followed || host.accountName == Account.ANONYMOUS_ACCOUNT) {
            feed.isFavorite = favorite
            InsertMultireddit.insertMultireddit(mExecutor, host.mHandler, mRedditDataRoomDatabase, feed) {}
            return
        }
        FavoriteMultiReddit.favoriteMultiReddit(
            mExecutor, host.mHandler, mOauthRetrofit, mRedditDataRoomDatabase, host.accessToken, favorite, feed,
            object : FavoriteMultiReddit.FavoriteMultiRedditListener {
                override fun success() = Unit
                override fun failed() {
                    host.toast(if (favorite) R.string.thing_favorite_failed else R.string.thing_unfavorite_failed)
                }
            },
        )
    }

    fun changeSearchQuery(searchQuery: String) {
        query = searchQuery
        if (::mMultiRedditViewModel.isInitialized) mMultiRedditViewModel.setSearchQuery(searchQuery)
    }

    fun goBackToTop() = listing.goBackToTop()
    override fun stopRefreshProgressbar() { listing.refreshing = false }
    override fun applyTheme() = listing.applyTheme()
}
