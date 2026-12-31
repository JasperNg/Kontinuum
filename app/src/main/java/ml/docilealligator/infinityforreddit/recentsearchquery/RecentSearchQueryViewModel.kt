package ml.docilealligator.infinityforreddit.recentsearchquery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class RecentSearchQueryViewModel(
    database: RedditDataRoomDatabase,
    username: String,
    limit: Int,
) : ViewModel() {
    private val repository = RecentSearchQueryRepository(database, username, limit)

    val allRecentSearchQueries = repository.allRecentSearchQueries
    val limitedRecentSearchQueries = repository.limitedRecentSearchQueries

    companion object {
        const val DEFAULT_DISPLAY_LIMIT = 5
    }

    class Factory @JvmOverloads constructor(
        private val database: RedditDataRoomDatabase,
        private val username: String,
        private val limit: Int = DEFAULT_DISPLAY_LIMIT,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RecentSearchQueryViewModel(database, username, limit) as T
    }
}
