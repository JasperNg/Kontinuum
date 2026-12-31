package ml.docilealligator.infinityforreddit.postfilter

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object SavePostFilterUsage {
    @JvmStatic
    fun savePostFilterUsage(
        database: RedditDataRoomDatabase,
        executor: Executor,
        postFilterUsage: PostFilterUsage,
    ) {
        executor.execute { database.postFilterUsageDao().insert(postFilterUsage) }
    }
}
