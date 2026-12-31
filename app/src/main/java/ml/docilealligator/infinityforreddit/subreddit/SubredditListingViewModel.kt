package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import androidx.paging.LivePagedListBuilder
import androidx.paging.PagedList
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class SubredditListingViewModel(
    executor: Executor,
    handler: Handler,
    retrofit: Retrofit,
    oauthRetrofit: Retrofit,
    query: String?,
    sortType: SortType,
    accessToken: String?,
    accountName: String,
    nsfw: Boolean,
    excludedSubreddits: ExcludedSubreddits,
) : ViewModel() {
    private val factory = SubredditListingDataSourceFactory(
        executor, handler, retrofit, oauthRetrofit, query, sortType, accessToken, accountName, nsfw, excludedSubreddits,
    )
    private val sources = factory.subredditListingDataSourceMutableLiveData
    private val selection = MutableLiveData(sortType)
    private val config = PagedList.Config.Builder()
        .setEnablePlaceholders(false)
        .setPageSize(25)
        .build()

    val initialLoadingState = sources.switchMap { it.initialLoadStateLiveData }
    val paginationNetworkState = sources.switchMap { it.paginationNetworkStateLiveData }
    private val hasItems = sources.switchMap { it.hasSubredditLiveData() }
    val subreddits: LiveData<PagedList<SubredditData>> = selection.switchMap {
        factory.changeSortType(it)
        LivePagedListBuilder(factory, config).build()
    }

    fun hasSubredditLiveData(): LiveData<Boolean> = hasItems

    fun refresh() {
        factory.subredditListingDataSource?.invalidate()
    }

    fun retryLoadingMore() {
        factory.subredditListingDataSource?.retryLoadingMore()
    }

    fun changeSortType(value: SortType) {
        selection.postValue(value)
    }

    class Factory(
        private val executor: Executor,
        private val handler: Handler,
        private val retrofit: Retrofit,
        private val oauthRetrofit: Retrofit,
        private val query: String?,
        private val sortType: SortType,
        private val accessToken: String?,
        private val accountName: String,
        private val nsfw: Boolean,
        private val excludedSubreddits: ExcludedSubreddits,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SubredditListingViewModel(
                executor, handler, retrofit, oauthRetrofit, query, sortType, accessToken, accountName, nsfw, excludedSubreddits,
            ) as T
    }
}
