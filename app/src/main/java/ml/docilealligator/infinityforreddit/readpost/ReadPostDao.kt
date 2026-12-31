package ml.docilealligator.infinityforreddit.readpost

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.google.common.util.concurrent.ListenableFuture

@Dao
interface ReadPostDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(readPost: ReadPost)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(readPosts: List<ReadPost>)

    @Query("SELECT * FROM read_posts")
    fun getAllReadPostsForBackup(): List<ReadPost>

    @Query("SELECT * FROM read_posts WHERE username = :username AND (:before IS NULL OR time < :before) AND read_post_type = :readPostType ORDER BY time DESC LIMIT 25")
    fun getAllReadPostsListenableFuture(
        username: String,
        before: Long?,
        @ReadPostType readPostType: Int,
    ): ListenableFuture<List<ReadPost>>

    @Query("SELECT * FROM read_posts WHERE username = :username AND (:before IS NULL OR time < :before) AND read_post_type = :readPostType ORDER BY time DESC LIMIT 25")
    fun getAllReadPosts(username: String, before: Long?, @ReadPostType readPostType: Int): List<ReadPost>

    @Query("SELECT * FROM read_posts WHERE username = :username AND read_post_type != :excludedReadPostType AND read_post_type != 0 AND id IN (:postIds)")
    fun getAllReadPostsForMetadata(
        username: String,
        @ReadPostType excludedReadPostType: Int,
        postIds: List<String>,
    ): List<ReadPost>

    @Query("SELECT * FROM read_posts WHERE username = :username AND read_post_type != 0 AND id IN (:postIds)")
    fun getAllReadPostsForMetadata(username: String, postIds: List<String>): List<ReadPost>

    @Query("SELECT * FROM read_posts WHERE id = :id AND read_post_type = :readPostType LIMIT 1")
    fun getReadPost(id: String, @ReadPostType readPostType: Int): ReadPost?

    @Query("SELECT COUNT(id) FROM read_posts WHERE username = :username AND read_post_type = :readPostType")
    fun getReadPostsCount(username: String, @ReadPostType readPostType: Int): Int

    @Query("DELETE FROM read_posts WHERE username = :username AND id = :postId AND read_post_type = :readPostType")
    fun deleteReadPost(username: String, postId: String, @ReadPostType readPostType: Int)

    @Query("DELETE FROM read_posts WHERE rowid IN (SELECT rowid FROM read_posts WHERE username = :username AND read_post_type = :readPostType ORDER BY time ASC LIMIT 100)")
    fun deleteOldestReadPosts(username: String, @ReadPostType readPostType: Int)

    /**
     * Every row of one kind belonging to one account. The type matters: anonymous browsing keeps
     * its upvoted, downvoted, hidden and saved lists in this same table, and clearing a read
     * history must not take those with it.
     */
    @Query("DELETE FROM read_posts WHERE username = :username AND read_post_type = :readPostType")
    fun deleteAllReadPosts(username: String, @ReadPostType readPostType: Int)

    @Query("SELECT id FROM read_posts WHERE id IN (:ids) AND username = :username AND read_post_type = 0")
    fun getReadPostsIdsByIds(ids: List<String>, username: String): List<String>

    // Maximum bytes for the username, post ID and timestamp respectively.
    val maxReadPostEntrySize: Int
        get() = 20 + 10 + 8
}
