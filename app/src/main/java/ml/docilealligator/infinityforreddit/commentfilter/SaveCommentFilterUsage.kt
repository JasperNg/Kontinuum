package ml.docilealligator.infinityforreddit.commentfilter

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object SaveCommentFilterUsage {
    @JvmStatic
    fun saveCommentFilterUsage(
        database: RedditDataRoomDatabase,
        executor: Executor,
        commentFilterUsage: CommentFilterUsage,
    ) {
        executor.execute { database.commentFilterUsageDao().insert(commentFilterUsage) }
    }
}
