package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeleteMultiredditInDatabase {

    @JvmStatic
    fun deleteMultiredditInDatabase(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accountName: String,
        multipath: String,
        deleteMultiredditInDatabaseListener: DeleteMultiredditInDatabaseListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            deleteMultiredditInDatabase(redditDataRoomDatabase, accountName, multipath, dispatcher)
        }) { _ ->
            deleteMultiredditInDatabaseListener.success()
        }
    }

    suspend fun deleteMultiredditInDatabase(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accountName: String,
        multipath: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
            redditDataRoomDatabase.multiRedditDao().anonymousDeleteMultiReddit(multipath)
        } else {
            redditDataRoomDatabase.multiRedditDao().deleteMultiReddit(multipath, accountName)
        }
    }
    fun interface DeleteMultiredditInDatabaseListener {
        fun success()
    }
}
