package ml.docilealligator.infinityforreddit.commentfilter

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CommentFilterUsageDao {
    @Query("SELECT * FROM comment_filter_usage WHERE name = :name AND username = :username")
    fun getAllCommentFilterUsageLiveData(name: String, username: String): LiveData<List<CommentFilterUsage>>

    @Query("SELECT * FROM comment_filter_usage WHERE name = :name AND username = :username")
    fun getAllCommentFilterUsage(name: String, username: String): List<CommentFilterUsage>

    /** Every account's usages, for the backup. */
    @Query("SELECT * FROM comment_filter_usage")
    fun getAllCommentFilterUsageForBackup(): List<CommentFilterUsage>

    @Query("SELECT * FROM comment_filter_usage WHERE username = :username")
    fun getAllCommentFilterUsageForAccount(username: String): List<CommentFilterUsage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(commentFilterUsage: CommentFilterUsage)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(commentFilterUsageList: List<CommentFilterUsage>)

    @Delete
    fun deleteCommentFilterUsage(commentFilterUsage: CommentFilterUsage)
}
