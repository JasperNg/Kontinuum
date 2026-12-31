package ml.docilealligator.infinityforreddit.message

import android.os.Handler
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import androidx.paging.LivePagedListBuilder
import androidx.paging.PagedList
import java.util.Locale
import java.util.concurrent.Executor
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class MessageViewModel(
    executor: Executor,
    handler: Handler,
    retrofit: Retrofit,
    locale: Locale,
    accessToken: String?,
    where: String,
) : ViewModel() {
    private val factory = MessageDataSourceFactory(
        executor, handler, retrofit, locale, accessToken, where,
    )
    private val sources = factory.messageDataSourceLiveData
    private val selection = MutableLiveData(where)
    private val config = PagedList.Config.Builder()
        .setEnablePlaceholders(false)
        .setPageSize(25)
        .build()

    val initialLoadingState = sources.switchMap { it.initialLoadStateLiveData }
    val paginationNetworkState = sources.switchMap { it.paginationNetworkStateLiveData }
    private val hasItems = sources.switchMap { it.hasPostLiveData() }
    val messages: LiveData<PagedList<Message>> = selection.switchMap {
        factory.changeWhere(it)
        LivePagedListBuilder(factory, config).build()
    }

    fun hasMessage(): LiveData<Boolean> = hasItems

    fun refresh() {
        factory.messageDataSource?.invalidate()
    }

    fun retryLoadingMore() {
        factory.messageDataSource?.retryLoadingMore()
    }

    fun changeWhere(value: String) {
        selection.postValue(value)
    }

    class Factory(
        private val executor: Executor,
        private val handler: Handler,
        private val retrofit: Retrofit,
        private val locale: Locale,
        private val accessToken: String?,
        private val where: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MessageViewModel(
                executor, handler, retrofit, locale, accessToken, where,
            ) as T
    }
}
