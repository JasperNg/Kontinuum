package ml.docilealligator.infinityforreddit.customtheme

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CustomThemeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun insert(customTheme: CustomTheme)

    @Insert(onConflict = OnConflictStrategy.REPLACE) fun insertAll(customThemes: List<CustomTheme>)

    @Query("SELECT * FROM custom_themes") fun getAllCustomThemes(): LiveData<List<CustomTheme>>

    @Query("SELECT * FROM custom_themes") fun getAllCustomThemesList(): List<CustomTheme>

    @Query("SELECT * FROM custom_themes WHERE is_light_theme = 1 LIMIT 1")
    fun getLightCustomTheme(): CustomTheme?

    @Query("SELECT * FROM custom_themes WHERE is_dark_theme = 1 LIMIT 1")
    fun getDarkCustomTheme(): CustomTheme?

    @Query("SELECT * FROM custom_themes WHERE is_amoled_theme = 1 LIMIT 1")
    fun getAmoledCustomTheme(): CustomTheme?

    @Query("SELECT * FROM custom_themes WHERE is_light_theme = 1 LIMIT 1")
    fun getLightCustomThemeLiveData(): LiveData<CustomTheme>

    @Query("SELECT * FROM custom_themes WHERE is_dark_theme = 1 LIMIT 1")
    fun getDarkCustomThemeLiveData(): LiveData<CustomTheme>

    @Query("SELECT * FROM custom_themes WHERE is_amoled_theme = 1 LIMIT 1")
    fun getAmoledCustomThemeLiveData(): LiveData<CustomTheme>

    @Query("SELECT * FROM custom_themes WHERE name = :name COLLATE NOCASE LIMIT 1")
    fun getCustomTheme(name: String): CustomTheme?

    // Every row the name reaches case-insensitively, for callers that have to tell "this theme
    // under a
    // different capitalisation" from "a second theme whose name differs from it in case alone".
    @Query("SELECT * FROM custom_themes WHERE name = :name COLLATE NOCASE")
    fun getCustomThemesWithName(name: String): List<CustomTheme>

    @Query("UPDATE custom_themes SET is_light_theme = 0 WHERE is_light_theme = 1")
    fun unsetLightTheme()

    @Query("UPDATE custom_themes SET is_dark_theme = 0 WHERE is_dark_theme = 1")
    fun unsetDarkTheme()

    @Query("UPDATE custom_themes SET is_amoled_theme = 0 WHERE is_amoled_theme = 1")
    fun unsetAmoledTheme()

    // Exact match: names differing only in case are separate rows, and a delete must take only the
    // one it was given. Callers that looked their row up case-insensitively pass back its stored
    // name.
    @Query("DELETE FROM custom_themes WHERE name = :name") fun deleteCustomTheme(name: String)

    @Query("UPDATE custom_themes SET name = :newName WHERE name = :oldName")
    fun updateName(oldName: String, newName: String)

    @Query("DELETE FROM custom_themes") fun deleteAllCustomThemes()
}
