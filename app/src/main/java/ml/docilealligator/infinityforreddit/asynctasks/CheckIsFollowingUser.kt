package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object CheckIsFollowingUser {
    @JvmStatic
    fun checkIsFollowingUser(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        username: String,
        accountName: String,
        checkIsFollowingUserListener: CheckIsFollowingUserListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            checkIsFollowingUser(redditDataRoomDatabase, username, accountName, dispatcher)
        }) { result ->
            if (result) checkIsFollowingUserListener.isSubscribed() else checkIsFollowingUserListener.isNotSubscribed()
        }
    }

    suspend fun checkIsFollowingUser(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        username: String,
        accountName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Boolean = withContext(dispatcher) {
        redditDataRoomDatabase.subscribedUserDao().getSubscribedUser(username, accountName) != null
    }

    interface CheckIsFollowingUserListener {
        fun isSubscribed()

        fun isNotSubscribed()
    }
}
