package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import androidx.lifecycle.MutableLiveData
import androidx.paging.DataSource
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class SubredditListingDataSourceFactory(
    private val executor: Executor,
    private val handler: Handler,
    private val retrofit: Retrofit,
    private val oauthRetrofit: Retrofit,
    private val query: String?,
    @Volatile private var sortType: SortType,
    private val accessToken: String?,
    private val accountName: String,
    private val nsfw: Boolean,
    private val excludedSubreddits: ExcludedSubreddits,
) : DataSource.Factory<String, SubredditData>() {
    val subredditListingDataSourceMutableLiveData = MutableLiveData<SubredditListingDataSource>()
    @Volatile var subredditListingDataSource: SubredditListingDataSource? = null
        private set

    override fun create(): SubredditListingDataSource {
        val source = SubredditListingDataSource(
            executor, handler, retrofit, oauthRetrofit, query, sortType, accessToken, accountName, nsfw, excludedSubreddits,
        )
        subredditListingDataSource = source
        subredditListingDataSourceMutableLiveData.postValue(source)
        return source
    }

    fun changeSortType(value: SortType) {
        sortType = value
    }
}
