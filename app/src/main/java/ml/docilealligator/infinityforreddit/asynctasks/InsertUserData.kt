package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.user.UserData

object InsertUserData {

    @JvmStatic
    fun insertUserData(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        userData: UserData,
        insertUserDataListener: InsertUserDataListener?,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertUserData(redditDataRoomDatabase, userData, dispatcher)
        }) { _ ->
            insertUserDataListener?.insertSuccess()
        }
    }

    suspend fun insertUserData(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        userData: UserData,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        if (redditDataRoomDatabase.userDao().getNUsers() > 10000) {
            redditDataRoomDatabase.userDao().deleteAllUsers()
        }
        redditDataRoomDatabase.userDao().insert(userData)
    }

    fun interface InsertUserDataListener {
        fun insertSuccess()
    }
}
