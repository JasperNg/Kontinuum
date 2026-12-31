package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object CheckIsSubscribedToSubreddit {

    @JvmStatic
    fun checkIsSubscribedToSubreddit(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        subredditName: String,
        accountName: String,
        checkIsSubscribedToSubredditListener: CheckIsSubscribedToSubredditListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            checkIsSubscribedToSubreddit(redditDataRoomDatabase, subredditName, accountName, dispatcher)
        }) { result ->
            if (result) checkIsSubscribedToSubredditListener.isSubscribed() else checkIsSubscribedToSubredditListener.isNotSubscribed()
        }
    }

    suspend fun checkIsSubscribedToSubreddit(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        subredditName: String,
        accountName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Boolean = withContext(dispatcher) {
        redditDataRoomDatabase.subscribedSubredditDao().getSubscribedSubreddit(subredditName, accountName) != null
    }

    interface CheckIsSubscribedToSubredditListener {
        fun isSubscribed()

        fun isNotSubscribed()
    }
}
