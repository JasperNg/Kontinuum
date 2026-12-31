package ml.docilealligator.infinityforreddit.multireddit

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class MultiRedditViewModel @JvmOverloads constructor(database: RedditDataRoomDatabase, accountName: String, followed: Boolean = false) : ViewModel() {
    private val repository = MultiRedditRepository(database, accountName, followed)
    private val search = MutableLiveData("%")
    val allMultiReddits = search.switchMap(repository::getAllMultiRedditsWithSearchQuery)
    val allFavoriteMultiReddits = search.switchMap(repository::getAllFavoriteMultiRedditsWithSearchQuery)

    fun setSearchQuery(searchQuery: String) = search.postValue(searchQuery)

    class Factory @JvmOverloads constructor(
        private val database: RedditDataRoomDatabase,
        private val accountName: String,
        private val followed: Boolean = false,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MultiRedditViewModel(database, accountName, followed) as T
    }
}
