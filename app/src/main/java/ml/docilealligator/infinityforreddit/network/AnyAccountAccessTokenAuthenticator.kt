package ml.docilealligator.infinityforreddit.network

import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit

class AnyAccountAccessTokenAuthenticator(
    clientId: String,
    retrofit: Retrofit,
    accountRoomDatabase: RedditDataRoomDatabase,
    private val account: Account,
    currentAccountSharedPreferences: SharedPreferences,
) : Authenticator {
    private val tokens = RedditTokenRefresher(
        clientId, retrofit, accountRoomDatabase, currentAccountSharedPreferences,
    )

    override fun authenticate(route: Route?, response: Response): Request? {
        val token = response.rejectedToken() ?: return null
        return synchronized(this) {
            tokens.retry(response.request, token, account, requireCurrentAccount = true)
        }
    }
}
