package ml.docilealligator.infinityforreddit.multireddit

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AnonymousMultiredditSubredditDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(anonymousMultiredditSubreddit: AnonymousMultiredditSubreddit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(anonymousMultiredditSubreddits: List<AnonymousMultiredditSubreddit>)

    @Query("SELECT * FROM anonymous_multireddit_subreddits WHERE path = :path ORDER BY subreddit_name COLLATE NOCASE ASC")
    fun getAllAnonymousMultiRedditSubreddits(path: String?): List<AnonymousMultiredditSubreddit>

    @Query("SELECT * FROM anonymous_multireddit_subreddits")
    fun getAllSubreddits(): List<AnonymousMultiredditSubreddit>
}
