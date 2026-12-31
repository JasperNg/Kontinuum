package ml.docilealligator.infinityforreddit.user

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
class UserListingViewModel(
    executor: Executor,
    handler: Handler,
    retrofit: Retrofit,
    query: String,
    sortType: SortType,
    nsfw: Boolean,
) : ViewModel() {
    private val factory = UserListingDataSourceFactory(
        executor, handler, retrofit, query, sortType, nsfw,
    )
    private val sources = factory.userListingDataSourceMutableLiveData
    private val selection = MutableLiveData(sortType)
    private val config = PagedList.Config.Builder()
        .setEnablePlaceholders(false)
        .setPageSize(25)
        .build()

    val initialLoadingState = sources.switchMap { it.initialLoadStateLiveData }
    val paginationNetworkState = sources.switchMap { it.paginationNetworkStateLiveData }
    private val hasItems = sources.switchMap { it.hasUserLiveData() }
    val users: LiveData<PagedList<UserData>> = selection.switchMap {
        factory.changeSortType(it)
        LivePagedListBuilder(factory, config).build()
    }

    fun hasUser(): LiveData<Boolean> = hasItems

    fun refresh() {
        factory.userListingDataSource?.invalidate()
    }

    fun retryLoadingMore() {
        factory.userListingDataSource?.retryLoadingMore()
    }

    fun changeSortType(value: SortType) {
        selection.postValue(value)
    }

    class Factory(
        private val executor: Executor,
        private val handler: Handler,
        private val retrofit: Retrofit,
        private val query: String,
        private val sortType: SortType,
        private val nsfw: Boolean,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            UserListingViewModel(
                executor, handler, retrofit, query, sortType, nsfw,
            ) as T
    }
}
