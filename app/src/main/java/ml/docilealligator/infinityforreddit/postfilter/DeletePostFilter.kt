package ml.docilealligator.infinityforreddit.postfilter

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeletePostFilter {
    @JvmStatic
    fun deletePostFilter(
        database: RedditDataRoomDatabase,
        executor: Executor,
        postFilter: PostFilter,
    ) {
        executor.execute { database.postFilterDao().deletePostFilter(postFilter) }
    }
}
