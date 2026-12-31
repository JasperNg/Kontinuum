package ml.docilealligator.infinityforreddit.subreddit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class SubredditViewModel(database: RedditDataRoomDatabase, subredditName: String) : ViewModel() {
    private val repository = SubredditRepository(database, subredditName)
    val subredditLiveData = repository.subredditLiveData

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val subredditName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SubredditViewModel(database, subredditName) as T
    }
}
