package ml.docilealligator.infinityforreddit.customtheme

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.liveData
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineScope
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import retrofit2.Retrofit

class OnlineCustomThemeRepository(
    executor: Executor,
    retrofit: Retrofit,
    database: RedditDataRoomDatabase,
    viewModelScope: CoroutineScope,
) {
    private val filter = MutableLiveData(OnlineCustomThemeFilter())
    private val pager =
        Pager(PagingConfig(25, 4, false, 10)) {
            OnlineCustomThemePagingSource(executor, retrofit, database)
        }
    val onlineCustomThemeMetadata = filter.switchMap { pager.liveData }.cachedIn(viewModelScope)

    fun changeOnlineCustomThemeFilter(onlineCustomThemeFilter: OnlineCustomThemeFilter) {
        filter.postValue(onlineCustomThemeFilter)
    }
}
