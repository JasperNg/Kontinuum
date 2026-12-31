package ml.docilealligator.infinityforreddit.network

import android.content.SharedPreferences
import android.util.Log
import java.io.IOException
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.ServerAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory

class ServerAccessTokenAuthenticator(
    private val redditDataRoomDatabase: RedditDataRoomDatabase,
    private val currentAccountSharedPreferences: SharedPreferences,
) : Authenticator {
    private val api by lazy {
        Retrofit.Builder()
            .client(NetworkModule.clientBuilder().build())
            .baseUrl(APIUtils.SERVER_API_BASE_URI)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(ServerAPI::class.java)
    }

    @Throws(IOException::class)
    override fun authenticate(route: Route?, response: Response): Request? {
        val rejected = response.rejectedToken() ?: return null
        return synchronized(this) {
            val account = redditDataRoomDatabase.accountDao().getCurrentAccount() ?: return null
            val stored = account.accessToken
            val token = if (rejected == stored) refreshAccessToken(account) else stored
            token?.takeIf { it.isNotBlank() }?.let { response.request.withAccessToken(it) }
        }
    }

    private fun refreshAccessToken(account: Account): String? {
        val name = account.accountName
        try {
            val response = api.refreshAccessToken(name, account.refreshToken).execute()
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                return null
            }
            val token = JSONObject(response.body() ?: return null).tokenOrNull(APIUtils.ACCESS_TOKEN_KEY)
                ?: return null
            redditDataRoomDatabase.accountDao().updateAccessToken(name, token)
            if (currentAccountSharedPreferences.getString(
                    SharedPreferencesUtils.ACCOUNT_NAME, Account.ANONYMOUS_ACCOUNT,
                ) == name
            ) {
                currentAccountSharedPreferences.edit().putString(SharedPreferencesUtils.ACCESS_TOKEN, token).apply()
            }
            return token
        } catch (e: IOException) {
            Log.e("ServerAccessTokenAuthenticator", "Token refresh failed", e)
        } catch (e: JSONException) {
            Log.e("ServerAccessTokenAuthenticator", "Invalid token response", e)
        }
        return null
    }
}
