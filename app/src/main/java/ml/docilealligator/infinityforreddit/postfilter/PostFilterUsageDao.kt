package ml.docilealligator.infinityforreddit.postfilter

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PostFilterUsageDao {
    @Query("SELECT * FROM post_filter_usage WHERE name = :name AND username = :username")
    fun getAllPostFilterUsageLiveData(name: String, username: String): LiveData<List<PostFilterUsage>>

    @Query("SELECT * FROM post_filter_usage WHERE name = :name AND username = :username")
    fun getAllPostFilterUsage(name: String, username: String): List<PostFilterUsage>

    /** Every account's usages, for the backup. */
    @Query("SELECT * FROM post_filter_usage")
    fun getAllPostFilterUsageForBackup(): List<PostFilterUsage>

    @Query("SELECT * FROM post_filter_usage WHERE username = :username")
    fun getAllPostFilterUsageForAccount(username: String): List<PostFilterUsage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(postFilterUsage: PostFilterUsage)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(postFilterUsageList: List<PostFilterUsage>)

    @Delete
    fun deletePostFilterUsage(postFilterUsage: PostFilterUsage)

    @Query("DELETE FROM post_filter_usage WHERE name = :name AND username = :username")
    fun deleteAllPostFilterUsage(name: String, username: String)
}
