package ml.docilealligator.infinityforreddit.commentfilter

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object FetchCommentFilter {
    fun interface FetchCommentFilterListener {
        fun success(commentFilter: CommentFilter)
    }

    @JvmStatic
    fun fetchCommentFilter(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        subreddit: String,
        accountName: String,
        listener: FetchCommentFilterListener,
    ) {
        executor.execute {
            val filters = database.commentFilterDao()
                .getValidCommentFilters(CommentFilterUsage.SUBREDDIT_TYPE, subreddit, accountName)
            val merged = CommentFilter.mergeCommentFilter(filters)
            handler.post { listener.success(merged) }
        }
    }
}
