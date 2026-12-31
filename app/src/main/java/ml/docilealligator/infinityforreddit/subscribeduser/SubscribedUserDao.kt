package ml.docilealligator.infinityforreddit.subscribeduser

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SubscribedUserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(subscribedUserData: SubscribedUserData)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(subscribedUserDataList: List<SubscribedUserData>)

    @Query("SELECT * FROM subscribed_users WHERE username = :accountName AND name LIKE :searchQuery COLLATE NOCASE ORDER BY name COLLATE NOCASE ASC")
    fun getAllSubscribedUsersWithSearchQuery(
        accountName: String,
        searchQuery: String,
    ): LiveData<List<SubscribedUserData>>

    @Query("SELECT * FROM subscribed_users WHERE username = :accountName COLLATE NOCASE ORDER BY name COLLATE NOCASE ASC")
    fun getAllSubscribedUsersList(accountName: String): List<SubscribedUserData>

    @Query("SELECT * FROM subscribed_users WHERE username = :accountName AND name LIKE :searchQuery COLLATE NOCASE AND is_favorite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getAllFavoriteSubscribedUsersWithSearchQuery(
        accountName: String,
        searchQuery: String,
    ): LiveData<List<SubscribedUserData>>

    @Query("SELECT * FROM subscribed_users WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE LIMIT 1")
    fun getSubscribedUser(name: String, accountName: String): SubscribedUserData?

    @Query("DELETE FROM subscribed_users WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE")
    fun deleteSubscribedUser(name: String, accountName: String)

    /**
     * One account's followed and saved users. A row means followed <em>or</em> saved, so this takes
     * both. Only a signed-in account's follows sync back; saving a user is local, and so is
     * following one while logged out.
     */
    @Query("DELETE FROM subscribed_users WHERE username = :accountName COLLATE NOCASE")
    fun deleteAllSubscribedUsers(accountName: String)

    /**
     * Creates the row only if it is not there yet, with both reasons cleared; the caller then sets
     * its own flag. Following and saving run on a shared thread pool and can therefore race, and a
     * read-then-REPLACE would let the later writer drop the other's flag -- this cannot.
     */
    @Query("INSERT OR IGNORE INTO subscribed_users (name, icon, username, is_favorite, is_followed, is_saved) " +
            "VALUES (:name, :iconUrl, :accountName, 0, 0, 0)")
    fun insertIfAbsent(name: String, iconUrl: String?, accountName: String)

    @Query("UPDATE subscribed_users SET is_followed = :followed WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE")
    fun updateFollowed(name: String, accountName: String, followed: Boolean)

    @Query("UPDATE subscribed_users SET is_saved = :saved WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE")
    fun updateSaved(name: String, accountName: String, saved: Boolean)

    @Query("UPDATE subscribed_users SET is_favorite = :favorite WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE")
    fun updateFavorite(name: String, accountName: String, favorite: Boolean)

    /**
     * Writes back the columns the Reddit subscription sync owns, leaving is_saved -- which
     * only exists locally -- alone. A REPLACE here would drop a save made while the sync ran.
     */
    @Query("UPDATE subscribed_users SET icon = :iconUrl, is_favorite = :favorite, is_followed = 1 " +
            "WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE")
    fun updateFromSync(name: String, accountName: String, iconUrl: String?, favorite: Boolean)

    /**
     * Drops the row once it is neither followed nor saved -- a user is in the list because of one
     * of those two, so clearing both removes them.
     */
    @Query("DELETE FROM subscribed_users WHERE name = :name COLLATE NOCASE AND username = :accountName COLLATE NOCASE AND is_followed = 0 AND is_saved = 0")
    fun deleteIfNeitherFollowedNorSaved(name: String, accountName: String)

    /**
     * Names only: Recently Visited needs the set to decide which rows still offer a follow. Saved
     * users are deliberately excluded -- saving someone does not follow them, so their follow
     * control must stay.
     */
    @Query("SELECT name FROM subscribed_users WHERE username = :accountName AND is_followed = 1")
    fun getFollowedUserNames(accountName: String): LiveData<List<String>>

    @Query("SELECT name FROM subscribed_users WHERE username = :accountName AND is_saved = 1")
    fun getSavedUserNames(accountName: String): LiveData<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM subscribed_users WHERE name = :name COLLATE NOCASE " +
            "AND username = :accountName COLLATE NOCASE AND is_saved = 1)")
    fun isUserSavedLiveData(name: String, accountName: String): LiveData<Boolean>

    /**
     * Every user on one account's list, live. The marker drawn beside an author's name needs all
     * three reasons a user can be listed -- followed, saved, favourited -- so this takes the rows
     * rather than the names [getFollowedUserNames] and [getSavedUserNames] answer
     * with.
     */
    @Query("SELECT * FROM subscribed_users WHERE username = :accountName COLLATE NOCASE")
    fun getSubscribedUsersLiveData(accountName: String): LiveData<List<SubscribedUserData>>

    /**
     * One user's row, live, or null while they are on neither list. For a screen about that user
     * alone -- their profile -- which has no use for the rest of the account's list.
     */
    @Query("SELECT * FROM subscribed_users WHERE name = :name COLLATE NOCASE " +
            "AND username = :accountName COLLATE NOCASE LIMIT 1")
    fun getSubscribedUserLiveData(name: String, accountName: String): LiveData<SubscribedUserData>
}
