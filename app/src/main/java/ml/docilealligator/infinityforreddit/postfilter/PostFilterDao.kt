package ml.docilealligator.infinityforreddit.postfilter

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * A filter belongs to one account, so every query but the two the backup uses is asked about one.
 */
@Dao
interface PostFilterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(postFilter: PostFilter)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(postFilters: List<PostFilter>)

    @Query("DELETE FROM post_filter WHERE username = :username")
    fun deleteAllPostFilters(username: String)

    @Delete
    fun deletePostFilter(postFilter: PostFilter)

    @Query("DELETE FROM post_filter WHERE name = :name AND username = :username")
    fun deletePostFilter(name: String, username: String)

    @Query("SELECT * FROM post_filter WHERE name = :name AND username = :username LIMIT 1")
    fun getPostFilter(name: String, username: String): PostFilter?

    @Query("SELECT * FROM post_filter WHERE username = :username ORDER BY name")
    fun getAllPostFiltersLiveData(username: String): LiveData<List<PostFilter>>

    /** Every account's filters, for the backup. Everything else asks about one account. */
    @Query("SELECT * FROM post_filter")
    fun getAllPostFiltersForBackup(): List<PostFilter>

    @Query("SELECT * FROM post_filter WHERE username = :username")
    fun getAllPostFilters(username: String): List<PostFilter>

    @Query("SELECT * FROM post_filter WHERE post_filter.username = :username AND post_filter.name IN " +
            "(SELECT post_filter_usage.name FROM post_filter_usage WHERE post_filter_usage.username = :username " +
            "AND ((usage = :usage AND name_of_usage = :nameOfUsage COLLATE NOCASE) " +
            "OR (usage = :usage AND name_of_usage = '--')))")
    fun getValidPostFilters(usage: Int, nameOfUsage: String?, username: String): List<PostFilter>

    @Transaction
    @Query("SELECT * FROM post_filter WHERE username = :username ORDER BY name")
    fun getAllPostFilterWithUsageLiveData(username: String): LiveData<List<PostFilterWithUsage>>
}
