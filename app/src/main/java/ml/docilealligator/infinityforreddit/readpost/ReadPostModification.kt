package ml.docilealligator.infinityforreddit.readpost

import java.util.concurrent.Executor
import kotlin.math.max
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

suspend fun insertReadPost(
    redditDataRoomDatabase: RedditDataRoomDatabase,
    username: String?,
    postId: String,
    @ReadPostType readPostType: Int,
    readPostsLimit: Int
) {
    if (!username.isNullOrEmpty()) {
        val readPostDaoKt = redditDataRoomDatabase.readPostDaoKt()
        val limit = max(readPostsLimit, 100)
        val isReadPostLimit = readPostsLimit != -1
        while (isReadPostLimit && readPostDaoKt.getReadPostsCount(username, readPostType) > limit) {
            readPostDaoKt.deleteOldestReadPosts(username, readPostType)
        }

        readPostDaoKt.insert(ReadPost(username, postId, readPostType))
        if (readPostType == ReadPostType.ANONYMOUS_UPVOTED_POSTS) {
            readPostDaoKt.deleteReadPost(username, postId, ReadPostType.ANONYMOUS_DOWNVOTED_POSTS)
        } else if (readPostType == ReadPostType.ANONYMOUS_DOWNVOTED_POSTS) {
            readPostDaoKt.deleteReadPost(username, postId, ReadPostType.ANONYMOUS_UPVOTED_POSTS)
        }
    }
}

suspend fun deleteReadPost(
    redditDataRoomDatabase: RedditDataRoomDatabase,
    username: String?,
    postId: String,
    @ReadPostType readPostType: Int
) {
    if (!username.isNullOrEmpty()) {
        redditDataRoomDatabase.readPostDaoKt().deleteReadPost(username, postId, readPostType)
    }
}

/** Executor-based entry points used by the synchronous DAO callers. */
object ReadPostModification {
    @JvmStatic
    fun insertReadPost(
        database: RedditDataRoomDatabase,
        executor: Executor,
        username: String?,
        postId: String,
        @ReadPostType readPostType: Int,
        readPostsLimit: Int,
    ) {
        if (username.isNullOrEmpty()) return
        executor.execute {
            val dao = database.readPostDao()
            if (readPostsLimit != -1) {
                val limit = readPostsLimit.coerceAtLeast(100)
                while (dao.getReadPostsCount(username, readPostType) > limit) {
                    dao.deleteOldestReadPosts(username, readPostType)
                }
            }
            dao.insert(ReadPost(username, postId, readPostType))
            when (readPostType) {
                ReadPostType.ANONYMOUS_UPVOTED_POSTS ->
                    dao.deleteReadPost(username, postId, ReadPostType.ANONYMOUS_DOWNVOTED_POSTS)
                ReadPostType.ANONYMOUS_DOWNVOTED_POSTS ->
                    dao.deleteReadPost(username, postId, ReadPostType.ANONYMOUS_UPVOTED_POSTS)
            }
        }
    }

    @JvmStatic
    fun deleteReadPost(
        database: RedditDataRoomDatabase,
        executor: Executor,
        username: String?,
        postId: String,
        @ReadPostType readPostType: Int,
    ) {
        if (username.isNullOrEmpty()) return
        executor.execute { database.readPostDao().deleteReadPost(username, postId, readPostType) }
    }
}
