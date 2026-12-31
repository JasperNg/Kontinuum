package ml.docilealligator.infinityforreddit.postfilter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.map
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class PostFilterWithUsageViewModel(
    database: RedditDataRoomDatabase,
    accountName: String,
) : ViewModel() {
    // Room joins on the name alone. A same-named filter on another account can share the join.
    val postFilterWithUsageListLiveData =
        database.postFilterDao().getAllPostFilterWithUsageLiveData(accountName).map { filters ->
            filters.forEach { row -> row.postFilterUsages.removeAll { it.username != accountName } }
            filters
        }

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val accountName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PostFilterWithUsageViewModel(database, accountName) as T
    }
}
