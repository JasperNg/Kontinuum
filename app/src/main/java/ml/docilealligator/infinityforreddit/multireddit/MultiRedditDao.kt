package ml.docilealligator.infinityforreddit.multireddit

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MultiRedditDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(multiReddit: MultiReddit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(multiReddits: List<MultiReddit>)

    @Query("SELECT * FROM multi_reddits WHERE username = :username AND is_followed = :followed AND display_name LIKE :searchQuery ORDER BY name COLLATE NOCASE ASC")
    fun getAllMultiRedditsWithSearchQuery(username: String, followed: Boolean, searchQuery: String): LiveData<List<MultiReddit>>

    @Query("SELECT * FROM multi_reddits WHERE username = :username AND is_followed = 0 ORDER BY name COLLATE NOCASE ASC")
    fun getAllMultiRedditsList(username: String): List<MultiReddit>

    @Query("SELECT * FROM multi_reddits WHERE username = :username AND is_followed = :followed AND is_favorite AND display_name LIKE :searchQuery ORDER BY name COLLATE NOCASE ASC")
    fun getAllFavoriteMultiRedditsWithSearchQuery(username: String, followed: Boolean, searchQuery: String): LiveData<List<MultiReddit>>

    @Query("SELECT * FROM multi_reddits WHERE path = :path AND username = :username COLLATE NOCASE LIMIT 1")
    fun getMultiReddit(path: String, username: String): MultiReddit?

    @Query("DELETE FROM multi_reddits WHERE name = :name AND username = :username AND is_followed = 0")
    fun deleteMultiReddit(name: String, username: String)

    @Query("DELETE FROM multi_reddits WHERE path = :path AND username = :username")
    fun deleteFollowedMultiReddit(path: String, username: String)

    @Query("SELECT path FROM multi_reddits WHERE username = :username AND is_followed = 1")
    fun getFollowedMultiRedditPaths(username: String): List<String>

    @Query("DELETE FROM multi_reddits WHERE path = :path")
    fun anonymousDeleteMultiReddit(path: String)

    @Query("DELETE FROM multi_reddits WHERE username = :username")
    fun deleteAllUserMultiReddits(username: String)
}
