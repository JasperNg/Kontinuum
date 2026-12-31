package ml.docilealligator.infinityforreddit.asynctasks

import android.content.SharedPreferences
import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils

object InsertCustomTheme {

    @JvmStatic
    fun insertCustomTheme(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        customTheme: CustomTheme,
        checkDuplicate: Boolean,
        insertCustomThemeListener: InsertCustomThemeListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            insertCustomTheme(
                redditDataRoomDatabase, lightThemeSharedPreferences, darkThemeSharedPreferences,
                amoledThemeSharedPreferences, customTheme, checkDuplicate, dispatcher)
        }) { result ->
            if (result) insertCustomThemeListener.success() else insertCustomThemeListener.duplicate()
        }
    }

    suspend fun insertCustomTheme(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        customTheme: CustomTheme,
        checkDuplicate: Boolean,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Boolean = withContext(dispatcher) {
        val previousTheme = redditDataRoomDatabase.customThemeDao().getCustomTheme(customTheme.name)

        if (checkDuplicate && previousTheme != null) {
            false
        } else {
            if (customTheme.isLightTheme) {
                redditDataRoomDatabase.customThemeDao().unsetLightTheme()
                CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(customTheme, lightThemeSharedPreferences)
            } else if (previousTheme != null && previousTheme.isLightTheme) {
                lightThemeSharedPreferences.edit().clear().apply()
            }
            if (customTheme.isDarkTheme) {
                redditDataRoomDatabase.customThemeDao().unsetDarkTheme()
                CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(customTheme, darkThemeSharedPreferences)
            } else if (previousTheme != null && previousTheme.isDarkTheme) {
                darkThemeSharedPreferences.edit().clear().apply()
            }
            if (customTheme.isAmoledTheme) {
                redditDataRoomDatabase.customThemeDao().unsetAmoledTheme()
                CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(customTheme, amoledThemeSharedPreferences)
            } else if (previousTheme != null && previousTheme.isAmoledTheme) {
                amoledThemeSharedPreferences.edit().clear().apply()
            }
            redditDataRoomDatabase.customThemeDao().insert(customTheme)

            true
        }
    }

    fun interface InsertCustomThemeListener {
        fun success()
        fun duplicate() {}
    }
}
