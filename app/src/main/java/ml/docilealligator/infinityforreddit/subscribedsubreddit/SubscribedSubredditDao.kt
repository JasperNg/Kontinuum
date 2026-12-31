package ml.docilealligator.infinityforreddit.subscribedsubreddit

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SubscribedSubredditDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(subscribedSubredditData: SubscribedSubredditData)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(subscribedSubredditDataList: List<SubscribedSubredditData>)

    /**
     * One account's subscription list. For a signed-in account it is a copy of what Reddit holds --
     * favourites included, which come from user_has_favorited -- so it comes back on the
     * next sync. Anonymous subscriptions are written locally and never synced, so for anonymous
     * this is the only copy.
     */
    @Query("DELETE FROM subscribed_subreddits WHERE username = :accountName COLLATE NOCASE")
    fun deleteAllSubscribedSubreddits(accountName: String)

    @Query("SELECT * from subscribed_subreddits WHERE username = :accountName AND name LIKE :searchQuery ORDER BY name COLLATE NOCASE ASC")
    fun getAllSubscribedSubredditsWithSearchQuery(
        accountName: String,
        searchQuery: String,
    ): LiveData<List<SubscribedSubredditData>>

    @Query("SELECT * from subscribed_subreddits WHERE username = :accountName COLLATE NOCASE ORDER BY name COLLATE NOCASE ASC")
    fun getAllSubscribedSubredditsList(accountName: String): List<SubscribedSubredditData>

    @Query("SELECT * from subscribed_subreddits WHERE username = :accountName AND name LIKE :searchQuery COLLATE NOCASE AND is_favorite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getAllFavoriteSubscribedSubredditsWithSearchQuery(
        accountName: String,
        searchQuery: String,
    ): LiveData<List<SubscribedSubredditData>>

    @Query("SELECT * from subscribed_subreddits WHERE name = :subredditName COLLATE NOCASE AND username = :accountName COLLATE NOCASE LIMIT 1")
    fun getSubscribedSubreddit(subredditName: String, accountName: String): SubscribedSubredditData?

    @Query("DELETE FROM subscribed_subreddits WHERE name = :subredditName COLLATE NOCASE AND username = :accountName COLLATE NOCASE")
    fun deleteSubscribedSubreddit(subredditName: String, accountName: String)

    /** Names only: Recently Visited needs the set to decide which rows still offer a subscribe. */
    @Query("SELECT name FROM subscribed_subreddits WHERE username = :accountName")
    fun getSubscribedSubredditNames(accountName: String): LiveData<List<String>>
}
