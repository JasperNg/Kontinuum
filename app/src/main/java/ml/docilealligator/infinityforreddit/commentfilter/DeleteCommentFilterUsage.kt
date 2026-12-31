package ml.docilealligator.infinityforreddit.commentfilter

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeleteCommentFilterUsage {
    @JvmStatic
    fun deleteCommentFilterUsage(
        database: RedditDataRoomDatabase,
        executor: Executor,
        commentFilterUsage: CommentFilterUsage,
    ) {
        executor.execute { database.commentFilterUsageDao().deleteCommentFilterUsage(commentFilterUsage) }
    }
}
