package ml.docilealligator.infinityforreddit.comment

import android.os.Handler
import androidx.lifecycle.MutableLiveData
import androidx.paging.DataSource
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class CommentDataSourceFactory(
    private val executor: Executor,
    private val handler: Handler,
    private val retrofit: Retrofit,
    private val accessToken: String?,
    private val accountName: String,
    private val username: String,
    @Volatile private var sortType: SortType,
    private val areSavedComments: Boolean,
    private val areLocalSavedComments: Boolean,
    private val savedSearchCache: SavedSearchCache<Comment>,
    private val database: RedditDataRoomDatabase,
) : DataSource.Factory<String, Comment>() {
    val commentDataSourceLiveData = MutableLiveData<CommentDataSource>()
    @Volatile var commentDataSource: CommentDataSource? = null
        private set
    @Volatile private var query: String? = null

    override fun create(): CommentDataSource {
        val source = CommentDataSource(
            executor, handler, retrofit, accessToken, accountName, username, sortType,
            areSavedComments, areLocalSavedComments, query, savedSearchCache, database,
        )
        commentDataSource = source
        commentDataSourceLiveData.postValue(source)
        return source
    }

    fun changeSortType(value: SortType) {
        sortType = value
    }

    fun changeQuery(query: String?) {
        this.query = query
        commentDataSource?.invalidate()
    }
}
