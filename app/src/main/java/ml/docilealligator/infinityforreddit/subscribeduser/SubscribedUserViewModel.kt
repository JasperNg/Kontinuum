package ml.docilealligator.infinityforreddit.subscribeduser

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class SubscribedUserViewModel(
    database: RedditDataRoomDatabase,
    accountName: String,
) : ViewModel() {
    private val repository = SubscribedUserRepository(database, accountName)
    private val query = MutableLiveData("%")

    val allSubscribedUsers = query.switchMap(repository::getAllSubscribedUsersWithSearchQuery)
    val allFavoriteSubscribedUsers = query.switchMap(repository::getAllFavoriteSubscribedUsersWithSearchQuery)

    fun setSearchQuery(searchQuery: String) {
        query.postValue(searchQuery)
    }

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val accountName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SubscribedUserViewModel(database, accountName) as T
    }
}
