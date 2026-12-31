package ml.docilealligator.infinityforreddit.account

import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class AccountRepository(private val executor: Executor, database: RedditDataRoomDatabase) {
    private val dao = database.accountDao()

    val accountsExceptCurrentAccountLiveData = dao.getAccountsExceptCurrentAccountLiveData()
    val currentAccountLiveData = dao.getCurrentAccountLiveData()
    val allAccountsLiveData = dao.getAllAccountsLiveData()

    fun insert(account: Account) {
        executor.execute { dao.insert(account) }
    }
}
