package ml.docilealligator.infinityforreddit.network

import android.content.SharedPreferences
import android.util.Base64
import android.util.Log
import java.io.IOException
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import okhttp3.Authenticator
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

class AccessTokenAuthenticator(
    clientId: String,
    retrofit: Retrofit,
    private val redditDataRoomDatabase: RedditDataRoomDatabase,
    currentAccountSharedPreferences: SharedPreferences,
) : Authenticator {
    private val tokens = RedditTokenRefresher(
        clientId, retrofit, redditDataRoomDatabase, currentAccountSharedPreferences,
    )

    override fun authenticate(route: Route?, response: Response): Request? {
        val token = response.rejectedToken() ?: return null
        return synchronized(this) {
            val account = redditDataRoomDatabase.accountDao().getCurrentAccount() ?: return null
            tokens.retry(response.request, token, account, requireCurrentAccount = false)
        }
    }
}

internal fun Response.rejectedToken(): String? {
    if (code != 401) return null
    val header = request.header(APIUtils.AUTHORIZATION_KEY) ?: return null
    if (!header.startsWith(APIUtils.AUTHORIZATION_BASE, ignoreCase = true)) return null
    return header.substring(APIUtils.AUTHORIZATION_BASE.length).takeIf { it.isNotBlank() }
}

internal fun Request.withAccessToken(token: String): Request =
    newBuilder().headers(APIUtils.getOAuthHeader(token).toHeaders()).build()

/** Called under the requesting authenticator's lock so concurrent failures share a refresh. */
internal class RedditTokenRefresher(
    private val clientId: String,
    private val retrofit: Retrofit,
    private val database: RedditDataRoomDatabase,
    private val preferences: SharedPreferences,
) {
    fun retry(request: Request, rejected: String, account: Account, requireCurrentAccount: Boolean): Request? {
        val stored = account.accessToken
        val token = if (rejected == stored) {
            refresh(account, requireCurrentAccount)
        } else {
            stored
        }
        return token?.takeIf { it.isNotBlank() }?.let { request.withAccessToken(it) }
    }

    private fun refresh(account: Account, requireCurrentAccount: Boolean): String? {
        val refreshToken = account.refreshToken?.takeIf { it.isNotBlank() } ?: return null
        val params = mapOf(
            APIUtils.GRANT_TYPE_KEY to APIUtils.GRANT_TYPE_REFRESH_TOKEN,
            APIUtils.REFRESH_TOKEN_KEY to refreshToken,
        )
        val credentials = Base64.encodeToString("$clientId:".toByteArray(), Base64.NO_WRAP)
        val headers = mapOf(APIUtils.AUTHORIZATION_KEY to "Basic $credentials")
        val api = retrofit.create(RedditAPI::class.java)
        try {
            val response = api.getAccessToken(headers, params).execute()
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                return null
            }
            val json = JSONObject(response.body() ?: return null)
            val token = json.tokenOrNull(APIUtils.ACCESS_TOKEN_KEY) ?: return null
            val replacement = json.tokenOrNull(APIUtils.REFRESH_TOKEN_KEY)
            val dao = database.accountDao()
            val name = account.accountName
            if (replacement == null) {
                dao.updateAccessToken(name, token)
            } else {
                dao.updateAccessTokenAndRefreshToken(name, token, replacement)
            }

            // A background request for another account must not overwrite the active token.
            if ((!requireCurrentAccount || dao.getCurrentAccount()?.accountName == name) &&
                preferences.getString(SharedPreferencesUtils.ACCOUNT_NAME, Account.ANONYMOUS_ACCOUNT) == name
            ) {
                preferences.edit().putString(SharedPreferencesUtils.ACCESS_TOKEN, token).apply()
            }
            return token
        } catch (e: IOException) {
            Log.e("AccessTokenAuthenticator", "Token refresh failed", e)
        } catch (e: JSONException) {
            Log.e("AccessTokenAuthenticator", "Invalid token response", e)
        }
        return null
    }
}

internal fun JSONObject.tokenOrNull(key: String): String? =
    (opt(key) as? String)?.takeIf { it.isNotBlank() }
