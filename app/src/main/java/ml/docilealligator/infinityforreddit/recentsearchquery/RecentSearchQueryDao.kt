package ml.docilealligator.infinityforreddit.recentsearchquery

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RecentSearchQueryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(recentSearchQuery: RecentSearchQuery)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(recentSearchQueries: List<RecentSearchQuery>)

    @Query("SELECT * FROM recent_search_queries WHERE username = :username ORDER BY time DESC")
    fun getAllRecentSearchQueriesLiveData(username: String): LiveData<List<RecentSearchQuery>>

    @Query("SELECT * FROM recent_search_queries WHERE username = :username ORDER BY time DESC LIMIT :limit")
    fun getRecentSearchQueriesLiveData(username: String, limit: Int): LiveData<List<RecentSearchQuery>>

    @Query("SELECT * FROM recent_search_queries WHERE username = :username ORDER BY time DESC")
    fun getAllRecentSearchQueries(username: String): List<RecentSearchQuery>

    // Every account's rows, for Settings backup. Search history is local-only and cannot be
    // re-synced, and restoring deletes the accounts it hangs off, so it has to travel in the backup
    // or it is gone -- the same reason read_posts and local_saved are in there.
    @Query("SELECT * FROM recent_search_queries")
    fun getAllForBackup(): List<RecentSearchQuery>

    @Query("DELETE FROM recent_search_queries WHERE username = :username")
    fun deleteAllRecentSearchQueries(username: String)

    @Delete
    fun deleteRecentSearchQueries(recentSearchQuery: RecentSearchQuery)
}
