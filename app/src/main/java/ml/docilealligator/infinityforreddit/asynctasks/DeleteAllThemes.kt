package ml.docilealligator.infinityforreddit.asynctasks

import android.content.SharedPreferences
import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeleteAllThemes {

    @JvmStatic
    fun deleteAllThemes(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        deleteAllThemesListener: DeleteAllThemesListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            deleteAllThemes(
                redditDataRoomDatabase, lightThemeSharedPreferences, darkThemeSharedPreferences,
                amoledThemeSharedPreferences, dispatcher)
        }) { _ ->
            deleteAllThemesListener.success()
        }
    }

    suspend fun deleteAllThemes(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        redditDataRoomDatabase.customThemeDao().deleteAllCustomThemes()
        lightThemeSharedPreferences.edit().clear().apply()
        darkThemeSharedPreferences.edit().clear().apply()
        amoledThemeSharedPreferences.edit().clear().apply()
    }

    fun interface DeleteAllThemesListener {
        fun success()
    }
}
