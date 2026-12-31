package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subreddit.SubredditData

object InsertSubredditData {

    @JvmStatic
    fun insertSubredditData(
        executor: Executor,
        handler: Handler,
        db: RedditDataRoomDatabase,
        subredditData: SubredditData,
        insertSubredditDataAsyncTaskListener: InsertSubredditDataAsyncTaskListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertSubredditData(db, subredditData, dispatcher)
        }) { _ ->
            insertSubredditDataAsyncTaskListener.insertSuccess()
        }
    }

    suspend fun insertSubredditData(
        db: RedditDataRoomDatabase,
        subredditData: SubredditData,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        db.subredditDao().insert(subredditData)
    }

    fun interface InsertSubredditDataAsyncTaskListener {
        fun insertSuccess()
    }
}
