package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

/**
 * Every theme the name reaches case-insensitively, for callers that have to tell "this theme under a
 * different capitalisation" from "a second theme whose name differs from it in case alone".
 */
object GetThemesWithName {
    @JvmStatic
    fun getThemesWithName(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        themeName: String,
        listener: GetThemesWithNameListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            getThemesWithName(redditDataRoomDatabase, themeName, dispatcher)
        }) { result ->
            listener.success(result)
        }
    }

    suspend fun getThemesWithName(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        themeName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): List<CustomTheme> = withContext(dispatcher) {
        redditDataRoomDatabase.customThemeDao().getCustomThemesWithName(themeName)
    }

    fun interface GetThemesWithNameListener {
        fun success(themes: List<CustomTheme>)
    }
}
