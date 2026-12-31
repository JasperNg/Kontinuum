package ml.docilealligator.infinityforreddit.asynctasks

import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object ChangeThemeName {
    @JvmStatic
    fun changeThemeName(
        executor: Executor,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        oldName: String,
        newName: String,
    ) {
        TaskRunner.launch(executor, work = { dispatcher ->
            changeThemeName(redditDataRoomDatabase, oldName, newName, dispatcher)
        }) { _ ->
            Unit
        }
    }

    suspend fun changeThemeName(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        oldName: String,
        newName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        redditDataRoomDatabase.customThemeDao().updateName(oldName, newName)
    }
}
