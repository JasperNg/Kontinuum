package ml.docilealligator.infinityforreddit.user

import android.os.Handler
import androidx.lifecycle.MutableLiveData
import androidx.paging.DataSource
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class UserListingDataSourceFactory(
    private val executor: Executor,
    private val handler: Handler,
    private val retrofit: Retrofit,
    private val query: String,
    @Volatile private var sortType: SortType,
    private val nsfw: Boolean,
) : DataSource.Factory<String, UserData>() {
    val userListingDataSourceMutableLiveData = MutableLiveData<UserListingDataSource>()
    @Volatile var userListingDataSource: UserListingDataSource? = null
        private set

    override fun create(): UserListingDataSource {
        val source = UserListingDataSource(
            executor, handler, retrofit, query, sortType, nsfw,
        )
        userListingDataSource = source
        userListingDataSourceMutableLiveData.postValue(source)
        return source
    }

    fun changeSortType(value: SortType) {
        sortType = value
    }
}
