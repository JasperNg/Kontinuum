package ml.docilealligator.infinityforreddit.postfilter

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeletePostFilterUsage {
    @JvmStatic
    fun deletePostFilterUsage(
        database: RedditDataRoomDatabase,
        executor: Executor,
        postFilterUsage: PostFilterUsage,
    ) {
        executor.execute { database.postFilterUsageDao().deletePostFilterUsage(postFilterUsage) }
    }
}
