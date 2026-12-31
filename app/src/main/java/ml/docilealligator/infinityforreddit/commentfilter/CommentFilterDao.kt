package ml.docilealligator.infinityforreddit.commentfilter

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * A filter belongs to one account, so every query but the one the backup uses is asked about one.
 */
@Dao
interface CommentFilterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(commentFilter: CommentFilter)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(commentFilters: List<CommentFilter>)

    @Query("DELETE FROM comment_filter WHERE username = :username")
    fun deleteAllCommentFilters(username: String)

    @Delete
    fun deleteCommentFilter(commentFilter: CommentFilter)

    @Query("DELETE FROM comment_filter WHERE name = :name AND username = :username")
    fun deleteCommentFilter(name: String, username: String)

    @Query("SELECT * FROM comment_filter WHERE name = :name AND username = :username LIMIT 1")
    fun getCommentFilter(name: String, username: String): CommentFilter?

    @Query("SELECT * FROM comment_filter WHERE username = :username ORDER BY name")
    fun getAllCommentFiltersLiveData(username: String): LiveData<List<CommentFilter>>

    /** Every account's filters, for the backup. Everything else asks about one account. */
    @Query("SELECT * FROM comment_filter")
    fun getAllCommentFiltersForBackup(): List<CommentFilter>

    @Query("SELECT * FROM comment_filter WHERE username = :username")
    fun getAllCommentFilters(username: String): List<CommentFilter>

    @Query("SELECT * FROM comment_filter WHERE comment_filter.username = :username AND " +
            "((comment_filter.name IN (SELECT comment_filter_usage.name FROM comment_filter_usage " +
            "WHERE comment_filter_usage.username = :username " +
            "AND (usage = :usage AND name_of_usage = :nameOfUsage COLLATE NOCASE))) " +
            "OR (comment_filter.name NOT IN (SELECT comment_filter_usage.name FROM comment_filter_usage " +
            "WHERE comment_filter_usage.username = :username)))")
    fun getValidCommentFilters(usage: Int, nameOfUsage: String, username: String): List<CommentFilter>

    @Transaction
    @Query("SELECT * FROM comment_filter WHERE username = :username ORDER BY name")
    fun getAllCommentFilterWithUsageLiveData(username: String): LiveData<List<CommentFilterWithUsage>>
}
