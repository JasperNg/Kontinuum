package ml.docilealligator.infinityforreddit.recentsearchquery

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit

object InsertRecentSearchQuery {
    fun interface InsertRecentSearchQueryListener {
        fun success()
    }

    @JvmStatic
    fun insertRecentSearchQueryListener(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        username: String,
        recentSearchQuery: String,
        searchInSubredditOrUserName: String?,
        searchInMultiReddit: MultiReddit?,
        searchInThingType: Int,
        listener: InsertRecentSearchQueryListener,
    ) {
        executor.execute {
            database.recentSearchQueryDao().insert(
                RecentSearchQuery(
                    username,
                    recentSearchQuery,
                    searchInSubredditOrUserName,
                    searchInMultiReddit?.path,
                    searchInMultiReddit?.displayName,
                    searchInThingType,
                )
            )
            handler.post { listener.success() }
        }
    }
}
