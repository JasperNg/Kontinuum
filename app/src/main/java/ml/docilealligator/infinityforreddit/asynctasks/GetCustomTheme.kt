package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils

object GetCustomTheme {
    @JvmStatic
    fun getCustomTheme(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        customThemeName: String,
        getCustomThemeListener: GetCustomThemeListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            getCustomTheme(redditDataRoomDatabase, customThemeName, dispatcher)
        }) { result ->
            getCustomThemeListener.success(result)
        }
    }

    suspend fun getCustomTheme(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        customThemeName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): CustomTheme? = withContext(dispatcher) {
        redditDataRoomDatabase.customThemeDao().getCustomTheme(customThemeName)
    }

    @JvmStatic
    fun getCustomTheme(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        themeType: Int,
        getCustomThemeListener: GetCustomThemeListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            getCustomTheme(redditDataRoomDatabase, themeType, dispatcher)
        }) { result ->
            getCustomThemeListener.success(result)
        }
    }

    suspend fun getCustomTheme(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        themeType: Int,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): CustomTheme? = withContext(dispatcher) {
        val dao = redditDataRoomDatabase.customThemeDao()
        when (themeType) {
            CustomThemeSharedPreferencesUtils.DARK -> dao.getDarkCustomTheme()
            CustomThemeSharedPreferencesUtils.AMOLED -> dao.getAmoledCustomTheme()
            else -> dao.getLightCustomTheme()
        }
    }

    fun interface GetCustomThemeListener {
        // Null whenever no theme of that name or type is stored.
        fun success(customTheme: CustomTheme?)
    }
}
