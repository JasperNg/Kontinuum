package ml.docilealligator.infinityforreddit.user

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(userData: UserData)

    @Query("SELECT COUNT(*) FROM users")
    fun getNUsers(): Int

    @Query("DELETE FROM users")
    fun deleteAllUsers()

    @Query("SELECT * FROM users WHERE name = :userName COLLATE NOCASE LIMIT 1")
    fun getUserLiveData(userName: String): LiveData<UserData>

    @Query("SELECT * FROM users WHERE name = :userName COLLATE NOCASE LIMIT 1")
    fun getUserData(userName: String): UserData?
}
