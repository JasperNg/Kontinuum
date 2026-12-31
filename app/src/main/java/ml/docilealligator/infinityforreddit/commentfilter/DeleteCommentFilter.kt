package ml.docilealligator.infinityforreddit.commentfilter

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object DeleteCommentFilter {
    @JvmStatic
    fun deleteCommentFilter(
        database: RedditDataRoomDatabase,
        executor: Executor,
        commentFilter: CommentFilter,
    ) {
        executor.execute { database.commentFilterDao().deleteCommentFilter(commentFilter) }
    }
}
