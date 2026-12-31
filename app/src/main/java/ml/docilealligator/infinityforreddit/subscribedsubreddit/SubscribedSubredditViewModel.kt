package ml.docilealligator.infinityforreddit.subscribedsubreddit

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class SubscribedSubredditViewModel(
    database: RedditDataRoomDatabase,
    accountName: String,
) : ViewModel() {
    private val repository = SubscribedSubredditRepository(database, accountName)
    private val query = MutableLiveData("%")

    val allSubscribedSubreddits = query.switchMap(repository::getAllSubscribedSubredditsWithSearchQuery)
    val allFavoriteSubscribedSubreddits = query.switchMap(repository::getAllFavoriteSubscribedSubredditsWithSearchQuery)

    fun setSearchQuery(searchQuery: String) {
        query.postValue(searchQuery)
    }

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val accountName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SubscribedSubredditViewModel(database, accountName) as T
    }
}
