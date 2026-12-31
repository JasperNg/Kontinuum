package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData

object InsertSubscribedThings {

    @JvmStatic
    fun insertSubscribedThings(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accountName: String,
        subscribedSubredditDataList: List<SubscribedSubredditData>?,
        subscribedUserDataList: List<SubscribedUserData>?,
        subredditDataList: List<SubredditData>?,
        insertSubscribedThingListener: InsertSubscribedThingListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertSubscribedThings(
                redditDataRoomDatabase, accountName, subscribedSubredditDataList, subscribedUserDataList,
                subredditDataList, dispatcher)
        }) { _ ->
            insertSubscribedThingListener.insertSuccess()
        }
    }

    suspend fun insertSubscribedThings(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accountName: String,
        subscribedSubredditDataList: List<SubscribedSubredditData>?,
        subscribedUserDataList: List<SubscribedUserData>?,
        subredditDataList: List<SubredditData>?,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        if (!accountName.equals(Account.ANONYMOUS_ACCOUNT) && !redditDataRoomDatabase.hasAccount(accountName)) {
            return@withContext
        }

        val subscribedSubredditDao = redditDataRoomDatabase.subscribedSubredditDao()
        val subscribedUserDao = redditDataRoomDatabase.subscribedUserDao()
        val subredditDao = redditDataRoomDatabase.subredditDao()

        if (subscribedSubredditDataList != null) {
            val existingSubscribedSubredditDataList = subscribedSubredditDao.getAllSubscribedSubredditsList(accountName)
            val unsubscribedSubreddits = missingNames(existingSubscribedSubredditDataList, subscribedSubredditDataList) { it.name }

            for (unsubscribed in unsubscribedSubreddits) {
                subscribedSubredditDao.deleteSubscribedSubreddit(unsubscribed, accountName)
            }

            for (s in subscribedSubredditDataList) {
                subscribedSubredditDao.insert(s)
            }
        }

        if (subscribedUserDataList != null) {
            val existingSubscribedUserDataList = subscribedUserDao.getAllSubscribedUsersList(accountName)
            val unsubscribedUsers = missingNames(existingSubscribedUserDataList, subscribedUserDataList) { it.name }

            for (unsubscribed in unsubscribedUsers) {
                // A row can also exist because the user was saved locally, so a Reddit-side
                // unfollow clears the follow flag and only then drops the row.
                subscribedUserDao.updateFollowed(unsubscribed, accountName, false)
                subscribedUserDao.deleteIfNeitherFollowedNorSaved(unsubscribed, accountName)
            }

            for (s in subscribedUserDataList) {
                // Create-then-update rather than REPLACE: the synced record carries no
                // is_saved, and replacing the row would wipe a locally saved user.
                subscribedUserDao.insertIfAbsent(s.name, s.iconUrl, accountName)
                subscribedUserDao.updateFromSync(s.name, accountName, s.iconUrl, s.isFavorite)
            }
        }

        if (subredditDataList != null) {
            for (s in subredditDataList) {
                subredditDao.insert(s)
            }
        }
    }

    @JvmStatic
    fun insertSubscribedThings(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        singleSubscribedSubredditData: SubscribedSubredditData,
        insertSubscribedThingListener: InsertSubscribedThingListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertSubscribedThings(redditDataRoomDatabase, singleSubscribedSubredditData, dispatcher)
        }) { _ ->
            insertSubscribedThingListener.insertSuccess()
        }
    }

    suspend fun insertSubscribedThings(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        singleSubscribedSubredditData: SubscribedSubredditData,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        val accountName = singleSubscribedSubredditData.username
        if (!redditDataRoomDatabase.hasAccount(accountName)) {
            return@withContext
        }

        redditDataRoomDatabase.subscribedSubredditDao().insert(singleSubscribedSubredditData)
    }

    @JvmStatic
    fun insertSubscribedThings(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        singleSubscribedUserData: SubscribedUserData,
        insertSubscribedThingListener: InsertSubscribedThingListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertSubscribedThings(redditDataRoomDatabase, singleSubscribedUserData, dispatcher)
        }) { _ ->
            insertSubscribedThingListener.insertSuccess()
        }
    }

    suspend fun insertSubscribedThings(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        singleSubscribedUserData: SubscribedUserData,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        val accountName = singleSubscribedUserData.username
        if (!redditDataRoomDatabase.hasAccount(accountName)) {
            return@withContext
        }

        redditDataRoomDatabase.subscribedUserDao().insert(singleSubscribedUserData)
    }

    // Room can return null here when an account is deleted during a sync.
    private fun RedditDataRoomDatabase.hasAccount(username: String): Boolean {
        val account: Account? = accountDao().getAccountData(username)
        return account != null
    }

    fun interface InsertSubscribedThingListener {
        fun insertSuccess()
    }
}
