package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.ArrayList
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit

object InsertMultireddit {

    @JvmStatic
    fun insertMultireddits(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        multiReddits: ArrayList<MultiReddit>,
        accountName: String,
        insertMultiRedditListener: InsertMultiRedditListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertMultireddits(redditDataRoomDatabase, multiReddits, accountName, dispatcher)
        }) { _ ->
            insertMultiRedditListener.success()
        }
    }

    suspend fun insertMultireddits(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        multiReddits: ArrayList<MultiReddit>,
        accountName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        val multiRedditDao = redditDataRoomDatabase.multiRedditDao()
        val existingMultiReddits = multiRedditDao.getAllMultiRedditsList(accountName)
        val deletedMultiredditNames = missingNames(existingMultiReddits, multiReddits) { it.name }

        for (deleted in deletedMultiredditNames) {
            multiRedditDao.deleteMultiReddit(deleted, accountName)
        }

        for (multiReddit in multiReddits) {
            multiRedditDao.insert(multiReddit)
        }
    }

    @JvmStatic
    fun insertMultireddit(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        multiReddit: MultiReddit,
        insertMultiRedditListener: InsertMultiRedditListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertMultireddit(redditDataRoomDatabase, multiReddit, dispatcher)
        }) { _ ->
            insertMultiRedditListener.success()
        }
    }

    suspend fun insertMultireddit(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        multiReddit: MultiReddit,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        if (multiReddit.owner == Account.ANONYMOUS_ACCOUNT) {
            val allAnonymousMultiRedditSubreddits = redditDataRoomDatabase.anonymousMultiredditSubredditDao().getAllAnonymousMultiRedditSubreddits(multiReddit.path)
            redditDataRoomDatabase.multiRedditDao().insert(multiReddit)
            redditDataRoomDatabase.anonymousMultiredditSubredditDao().insertAll(allAnonymousMultiRedditSubreddits)
        } else {
            redditDataRoomDatabase.multiRedditDao().insert(multiReddit)
        }
    }

    fun interface InsertMultiRedditListener {
        fun success()
    }
}
