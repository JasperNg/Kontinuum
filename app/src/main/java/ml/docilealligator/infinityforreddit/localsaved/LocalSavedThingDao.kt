package ml.docilealligator.infinityforreddit.localsaved

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.google.common.util.concurrent.ListenableFuture

@Dao
interface LocalSavedThingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(localSavedThing: LocalSavedThing)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(localSavedThings: List<LocalSavedThing>)

    @Query("SELECT * FROM local_saved")
    fun getAllForBackup(): List<LocalSavedThing>

    @Query("SELECT * FROM local_saved WHERE username = :username AND state = :state")
    fun getByState(username: String, @LocalSavedState state: Int): List<LocalSavedThing>

    // Promoted posts (t3_) newest-first, paginated by time (25/page). The '_' in the prefix is
    // escaped so it is matched literally rather than as a single-character LIKE wildcard.
    @Query("SELECT * FROM local_saved WHERE username = :username AND state = 1 " +
            "AND full_name LIKE 't3\\_%' ESCAPE '\\' " +
            "AND (:before IS NULL OR time < :before) ORDER BY time DESC LIMIT 25")
    fun getPromotedPosts(username: String, before: Long?): ListenableFuture<List<LocalSavedThing>>

    // All promoted posts (t3_) newest-first, no limit. Used by the Local Saved posts tab's search,
    // which loads the whole list up front so it can filter and present every match at once. Runs on
    // a background executor.
    @Query("SELECT * FROM local_saved WHERE username = :username AND state = 1 " +
            "AND full_name LIKE 't3\\_%' ESCAPE '\\' ORDER BY time DESC")
    fun getAllPromotedPostsSync(username: String): List<LocalSavedThing>

    // Promoted comments (t1_) newest-first, paginated by time (25/page). Synchronous variant used
    // by the comment PageKeyedDataSource, which already runs on a background executor.
    @Query("SELECT * FROM local_saved WHERE username = :username AND state = 1 " +
            "AND full_name LIKE 't1\\_%' ESCAPE '\\' " +
            "AND (:before IS NULL OR time < :before) ORDER BY time DESC LIMIT 25")
    fun getPromotedCommentsSync(username: String, before: Long?): List<LocalSavedThing>

    @Query("UPDATE local_saved SET state = :state WHERE username = :username AND full_name = :fullName")
    fun setState(username: String, fullName: String, @LocalSavedState state: Int)

    @Query("DELETE FROM local_saved WHERE username = :username AND full_name = :fullName")
    fun delete(username: String, fullName: String)

    @Query("DELETE FROM local_saved")
    fun deleteAll()
}
