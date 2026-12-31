package ml.docilealligator.infinityforreddit.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class UserViewModel(database: RedditDataRoomDatabase, userName: String) : ViewModel() {
    private val repository = UserRepository(database, userName)
    val userLiveData = repository.userLiveData

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val userName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            UserViewModel(database, userName) as T
    }
}
