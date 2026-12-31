package ml.docilealligator.infinityforreddit.postfilter

import android.os.Handler
import android.util.Log
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

object SavePostFilter {
    interface SavePostFilterListener {
        fun success()
        fun duplicate()
        fun failed()
    }

    /** Passing usages replaces the entire set. Omitting them preserves the current assignments. */
    @JvmStatic
    @JvmOverloads
    fun savePostFilter(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        postFilter: PostFilter,
        originalName: String,
        usages: List<PostFilterUsage>? = null,
        listener: SavePostFilterListener,
    ) {
        executor.execute {
            try {
                val filters = database.postFilterDao()
                val name = postFilter.name
                val username = postFilter.username
                if (originalName != name && filters.getPostFilter(name, username) != null) {
                    handler.post { listener.duplicate() }
                    return@execute
                }

                database.runInTransaction {
                    // Both deletion and REPLACE cascade. Snapshot children before writing the parent.
                    val usageDao = database.postFilterUsageDao()
                    val blockedDao = database.postFilterBlockedSubredditDao()
                    val assignments = usages ?: usageDao.getAllPostFilterUsage(originalName, username)
                    val blocked = blockedDao.getAllForFilter(originalName, username)
                    if (originalName != name) {
                        filters.deletePostFilter(originalName, username)
                    } else if (usages != null) {
                        usageDao.deleteAllPostFilterUsage(originalName, username)
                    }
                    filters.insert(postFilter)
                    for (usage in assignments) {
                        usage.name = name
                        usage.username = username
                        usageDao.insert(usage)
                    }
                    saveBlockedSubreddits(blockedDao, postFilter, blocked)
                }
                handler.post { listener.success() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Release the ViewModel's in-flight guard even if Room rolled back the transaction.
                Log.e("SavePostFilter", "Could not save post filter", error)
                handler.post { listener.failed() }
            }
        }
    }

    /** Re-key on rename, discarding the history of terms that were edited or removed. */
    private fun saveBlockedSubreddits(
        dao: PostFilterBlockedSubredditDao,
        filter: PostFilter,
        blocked: List<PostFilterBlockedSubreddit>,
    ) {
        if (blocked.isEmpty()) return
        val terms = filter.excludeSubreddits.orEmpty().splitToSequence(',')
            .map { it.trim { char -> char <= ' ' }.lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        val kept = blocked.mapNotNull { row ->
            if (row.ruleValue.lowercase() in terms) {
                row.copy(filterName = filter.name, username = filter.username)
            } else null
        }
        dao.deleteAllForFilter(filter.name, filter.username)
        dao.insertAll(kept)
    }
}
