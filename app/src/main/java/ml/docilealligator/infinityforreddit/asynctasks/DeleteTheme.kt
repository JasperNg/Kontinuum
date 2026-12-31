package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeleteTheme {
    data class DeletedTheme(val light: Boolean, val dark: Boolean, val amoled: Boolean)

    @JvmStatic
    fun deleteTheme(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        themeName: String,
        deleteThemeListener: DeleteThemeListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            deleteTheme(redditDataRoomDatabase, themeName, dispatcher)
        }) { result ->
            deleteThemeListener.success(result.light, result.dark, result.amoled)
        }
    }

    suspend fun deleteTheme(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        themeName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): DeletedTheme = withContext(dispatcher) {
        val customTheme = redditDataRoomDatabase.customThemeDao().getCustomTheme(themeName)
        if (customTheme != null) {
            val isLightTheme = customTheme.isLightTheme
            val isDarkTheme = customTheme.isDarkTheme
            val isAmoledTheme = customTheme.isAmoledTheme
            redditDataRoomDatabase.customThemeDao().deleteCustomTheme(themeName)
            DeletedTheme(isLightTheme, isDarkTheme, isAmoledTheme)
        } else {
            DeletedTheme(false, false, false)
        }
    }

    fun interface DeleteThemeListener {
        fun success(isLightTheme: Boolean, isDarkTheme: Boolean, isAmoledTheme: Boolean)
    }
}
