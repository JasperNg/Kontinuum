package ml.docilealligator.infinityforreddit.thing

import androidx.lifecycle.MutableLiveData
import androidx.paging.PageKeyedDataSource
import ml.docilealligator.infinityforreddit.state.NetworkState

/** Shared forward-only paging for screens whose adapters still consume PagedList. */
@Suppress("DEPRECATION")
abstract class RedditListingSource<T : Any> : PageKeyedDataSource<String, T>() {
    val initialLoadStateLiveData = MutableLiveData<NetworkState>()
    val paginationNetworkStateLiveData = MutableLiveData<NetworkState>()
    protected val hasItems = MutableLiveData<Boolean>()

    @Volatile private var retry: (() -> Unit)? = null

    protected abstract fun fetch(
        cursor: String?, success: (List<T>, String?) -> Unit, failure: () -> Unit,
    )

    protected abstract fun errorMessage(initial: Boolean): String

    override fun loadInitial(params: LoadInitialParams<String>, callback: LoadInitialCallback<String, T>) {
        initialLoadStateLiveData.postValue(NetworkState.LOADING)
        fetch(null, { items, next ->
            hasItems.postValue(items.isNotEmpty())
            callback.onResult(items, null, next.normalized())
            initialLoadStateLiveData.postValue(NetworkState.LOADED)
        }, {
            initialLoadStateLiveData.postValue(NetworkState(NetworkState.Status.FAILED, errorMessage(true)))
        })
    }

    override fun loadBefore(params: LoadParams<String>, callback: LoadCallback<String, T>) = Unit

    override fun loadAfter(params: LoadParams<String>, callback: LoadCallback<String, T>) {
        retry = null
        paginationNetworkStateLiveData.postValue(NetworkState.LOADING)
        fetch(params.key, { items, next ->
            callback.onResult(items, next.normalized()?.takeUnless { it == params.key })
            paginationNetworkStateLiveData.postValue(NetworkState.LOADED)
        }, {
            retry = { loadAfter(params, callback) }
            paginationNetworkStateLiveData.postValue(NetworkState(NetworkState.Status.FAILED, errorMessage(false)))
        })
    }

    fun retryLoadingMore() {
        if (!isInvalid) retry?.invoke()
    }

    protected fun String?.normalized() = this?.takeUnless { it.isEmpty() || it == "null" }
}
