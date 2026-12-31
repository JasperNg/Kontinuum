package ml.docilealligator.infinityforreddit.account

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * The anonymous row supplies a parent for per-account foreign keys. The database creates it
 * on open. Exclude it from signed-in account lists, the settings copy chooser and current-account
 * queries because the UI presents anonymous browsing separately.
 */
@Dao
interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(account: Account)

    // REPLACE would delete the existing row first, taking every ON DELETE CASCADE child (read posts,
    // subscriptions, search history) and the stored anonymous access token with it. Use this when the
    // row is only needed to satisfy a foreign key and an existing one must be left alone.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfNotExists(account: Account)

    // Ordered so the account chooser's rows keep a stable, predictable position across re-emissions
    // of this LiveData, and match the order the navigation drawer already uses.
    @Query("SELECT * FROM accounts WHERE username != '.anonymous' ORDER BY username COLLATE NOCASE ASC")
    fun getAllAccountsLiveData(): LiveData<List<Account>>

    @get:Query("SELECT * FROM accounts WHERE username != '.anonymous'")
    val allAccounts: List<Account>

    @Query("SELECT * FROM accounts WHERE is_current_user = 0 AND username != '.anonymous'")
    fun getAllNonCurrentAccounts(): List<Account>

    @Query("UPDATE accounts SET is_current_user = 0 WHERE is_current_user = 1 AND username != '.anonymous'")
    fun markAllAccountsNonCurrent()

    @Query("DELETE FROM accounts WHERE is_current_user = 1 AND username != '.anonymous'")
    fun deleteCurrentAccount()

    @Query("DELETE FROM accounts WHERE username = :accountName")
    fun deleteAccount(accountName: String)

    /**
     * Every signed-in account. Used by a restore, to clear the local accounts before the backed-up
     * ones go in.
     *
     * Spares '-' as well as the current spelling: a restore of a backup taken before the
     * rename lands its anonymous rows on a row of that name, and this runs in the middle of it.
     * Deleting it there would take those rows with it through ON DELETE CASCADE.
     */
    @Query("DELETE FROM accounts WHERE username != '.anonymous' AND username != '-'")
    fun deleteAllAccounts()

    @Query("SELECT * FROM accounts WHERE username = :username COLLATE NOCASE LIMIT 1")
    fun getAccountLiveData(username: String): LiveData<Account>

    @Query("SELECT * FROM accounts WHERE username = :username COLLATE NOCASE LIMIT 1")
    fun getAccountData(username: String): Account?

    @Query("SELECT * FROM accounts WHERE is_current_user = 1 AND username != '.anonymous' LIMIT 1")
    fun getCurrentAccount(): Account?

    @Query("SELECT * FROM accounts WHERE is_current_user = 1 AND username != '.anonymous' LIMIT 1")
    fun getCurrentAccountLiveData(): LiveData<Account>

    @Query("UPDATE accounts SET profile_image_url = :profileImageUrl, banner_image_url = :bannerImageUrl, " +
            "karma = :karma, is_mod = :isMod WHERE username = :username")
    fun updateAccountInfo(
        username: String,
        profileImageUrl: String,
        bannerImageUrl: String?,
        karma: Int,
        isMod: Boolean,
    )

    @Query("SELECT * FROM accounts WHERE is_current_user = 0 AND username != '.anonymous' ORDER BY username COLLATE NOCASE ASC")
    fun getAccountsExceptCurrentAccountLiveData(): LiveData<List<Account>>

    @Query("UPDATE accounts SET is_current_user = 1 WHERE username = :username")
    fun markAccountCurrent(username: String)

    @Query("UPDATE accounts SET access_token = :accessToken, refresh_token = :refreshToken WHERE username = :username")
    fun updateAccessTokenAndRefreshToken(username: String, accessToken: String, refreshToken: String)

    @Query("UPDATE accounts SET access_token = :accessToken WHERE username = :username")
    fun updateAccessToken(username: String, accessToken: String)
}
