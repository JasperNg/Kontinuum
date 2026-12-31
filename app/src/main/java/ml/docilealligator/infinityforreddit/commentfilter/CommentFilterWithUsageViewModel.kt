package ml.docilealligator.infinityforreddit.commentfilter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.map
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class CommentFilterWithUsageViewModel(
    database: RedditDataRoomDatabase,
    accountName: String,
) : ViewModel() {
    // Room joins on the name alone. A same-named filter on another account can share the join.
    val commentFilterWithUsageListLiveData =
        database.commentFilterDao().getAllCommentFilterWithUsageLiveData(accountName).map { filters ->
            filters.forEach { row -> row.commentFilterUsageList.removeAll { it.username != accountName } }
            filters
        }

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val accountName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CommentFilterWithUsageViewModel(database, accountName) as T
    }
}
