package ml.docilealligator.infinityforreddit.account

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import androidx.core.content.edit
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.network.WebLogin
import ml.docilealligator.infinityforreddit.network.WebViewRedditWebTokenSource
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

object AccountManagement {
    fun interface SwitchToAnonymousAccountAsyncTaskListener {
        fun logoutSuccess()
    }

    fun interface SwitchAccountListener {
        fun switched(account: Account)
    }

    @JvmStatic
    fun switchAccount(
        database: RedditDataRoomDatabase,
        preferences: SharedPreferences,
        executor: Executor,
        handler: Handler,
        newAccountName: String,
        listener: SwitchAccountListener,
    ) {
        executor.execute {
            val dao = database.accountDao()
            dao.markAllAccountsNonCurrent()
            dao.markAccountCurrent(newAccountName)
            val account = dao.getCurrentAccount() ?: return@execute
            preferences.edit {
                putString(SharedPreferencesUtils.ACCESS_TOKEN, account.accessToken)
                putString(SharedPreferencesUtils.ACCOUNT_NAME, account.accountName)
                putString(SharedPreferencesUtils.ACCOUNT_IMAGE_URL, account.profileImageUrl)
                remove(SharedPreferencesUtils.SUBSCRIBED_THINGS_SYNC_TIME)
                remove(SharedPreferencesUtils.INBOX_COUNT)
            }
            handler.post { listener.switched(account) }
        }
    }

    @JvmStatic
    fun switchToAnonymousMode(
        context: Context,
        database: RedditDataRoomDatabase,
        preferences: SharedPreferences,
        executor: Executor,
        handler: Handler,
        removeCurrentAccount: Boolean,
        listener: SwitchToAnonymousAccountAsyncTaskListener,
    ) {
        val appContext = context.applicationContext
        executor.execute {
            val dao = database.accountDao()
            if (removeCurrentAccount) {
                // Preserve the saved screen stack when the user is only switching accounts.
                val name = preferences.getString(SharedPreferencesUtils.ACCOUNT_NAME, Account.ANONYMOUS_ACCOUNT)
                clearAccountState(appContext, name)
                dao.deleteCurrentAccount()
            }
            dao.markAllAccountsNonCurrent()
            val redgifsToken = preferences.getString(SharedPreferencesUtils.REDGIFS_ACCESS_TOKEN, "")
            preferences.edit { clear() }
            // Before API 30 clear() does not notify preference listeners. Reset the badge explicitly.
            preferences.edit {
                putString(SharedPreferencesUtils.REDGIFS_ACCESS_TOKEN, redgifsToken)
                putInt(SharedPreferencesUtils.INBOX_COUNT, 0)
            }
            handler.post { listener.logoutSuccess() }
        }
    }

    @JvmStatic
    fun removeAccount(context: Context, database: RedditDataRoomDatabase, executor: Executor, accountName: String) {
        val appContext = context.applicationContext
        executor.execute {
            database.accountDao().deleteAccount(accountName)
            clearAccountState(appContext, accountName)
        }
    }

    private fun clearAccountState(appContext: Context, accountName: String?) {
        ResumeState.clearAccount(appContext, accountName)
        if (accountName != null && !Account.isAnonymous(accountName)) {
            WebLogin.setLoggedIn(appContext, accountName, false)
            WebViewRedditWebTokenSource.forgetAccount(accountName)
        }
    }
}
