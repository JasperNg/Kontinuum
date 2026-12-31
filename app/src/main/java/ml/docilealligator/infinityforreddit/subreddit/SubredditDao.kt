package ml.docilealligator.infinityforreddit.subreddit

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SubredditDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(subredditData: SubredditData)

    @Query("SELECT * from subreddits WHERE name = :namePrefixed COLLATE NOCASE LIMIT 1")
    fun getSubredditLiveDataByName(namePrefixed: String): LiveData<SubredditData>

    @Query("SELECT * from subreddits WHERE name = :namePrefixed COLLATE NOCASE LIMIT 1")
    fun getSubredditData(namePrefixed: String): SubredditData
}
