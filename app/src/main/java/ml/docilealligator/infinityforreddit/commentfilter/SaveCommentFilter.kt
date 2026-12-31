package ml.docilealligator.infinityforreddit.commentfilter

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object SaveCommentFilter {
    interface SaveCommentFilterListener {
        fun success()
        fun duplicate()
    }

    @JvmStatic
    fun saveCommentFilter(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        commentFilter: CommentFilter,
        originalName: String,
        listener: SaveCommentFilterListener,
    ) {
        executor.execute {
            val filters = database.commentFilterDao()
            val name = commentFilter.name
            val username = commentFilter.username
            if (originalName != name && filters.getCommentFilter(name, username) != null) {
                handler.post { listener.duplicate() }
                return@execute
            }

            // Both deletion and REPLACE cascade, so read and re-key the usages in one transaction.
            database.runInTransaction {
                val dao = database.commentFilterUsageDao()
                val usages = dao.getAllCommentFilterUsage(originalName, username)
                if (originalName != name) filters.deleteCommentFilter(originalName, username)
                filters.insert(commentFilter)
                for (usage in usages) {
                    usage.name = name
                    usage.username = username
                    dao.insert(usage)
                }
            }
            handler.post { listener.success() }
        }
    }
}
