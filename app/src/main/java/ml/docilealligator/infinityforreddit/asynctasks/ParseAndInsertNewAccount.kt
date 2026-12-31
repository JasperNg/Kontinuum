package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountDao

object ParseAndInsertNewAccount {

    @JvmStatic
    fun parseAndInsertNewAccount(
        executor: Executor,
        handler: Handler,
        username: String,
        accessToken: String,
        refreshToken: String,
        profileImageUrl: String,
        bannerImageUrl: String?,
        karma: Int,
        isMod: Boolean,
        code: String,
        accountDao: AccountDao,
        parseAndInsertAccountListener: ParseAndInsertAccountListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            parseAndInsertNewAccount(
                username, accessToken, refreshToken, profileImageUrl, bannerImageUrl, karma, isMod, code,
                accountDao, dispatcher)
        }) { _ ->
            parseAndInsertAccountListener.success()
        }
    }

    suspend fun parseAndInsertNewAccount(
        username: String,
        accessToken: String,
        refreshToken: String,
        profileImageUrl: String,
        bannerImageUrl: String?,
        karma: Int,
        isMod: Boolean,
        code: String,
        accountDao: AccountDao,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Unit = withContext(dispatcher) {
        val account = Account(username, accessToken, refreshToken, code, profileImageUrl,
                bannerImageUrl, karma, true, isMod)
        accountDao.markAllAccountsNonCurrent()
        accountDao.insert(account)
    }

    fun interface ParseAndInsertAccountListener {
        fun success()
    }
}
