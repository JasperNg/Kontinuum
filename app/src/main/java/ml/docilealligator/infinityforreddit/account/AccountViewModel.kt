package ml.docilealligator.infinityforreddit.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class AccountViewModel(
    executor: Executor,
    database: RedditDataRoomDatabase,
) : ViewModel() {
    private val repository = AccountRepository(executor, database)

    val accountsExceptCurrentAccountLiveData = repository.accountsExceptCurrentAccountLiveData
    val currentAccountLiveData = repository.currentAccountLiveData
    val allAccountsLiveData = repository.allAccountsLiveData

    fun insert(userData: Account) = repository.insert(userData)

    class Factory(
        private val executor: Executor,
        private val database: RedditDataRoomDatabase,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AccountViewModel(executor, database) as T
    }
}
