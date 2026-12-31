package ml.docilealligator.infinityforreddit.network

import android.content.SharedPreferences
import android.util.Log
import java.io.IOException
import ml.docilealligator.infinityforreddit.apis.RedgifsAPI
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Interceptor
import okhttp3.Response
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory

class RedgifsAccessTokenAuthenticator(
    private val currentAccountSharedPreferences: SharedPreferences,
) : Interceptor {
    private val api by lazy {
        Retrofit.Builder()
            .client(NetworkModule.clientBuilder().build())
            .baseUrl(APIUtils.REDGIFS_API_BASE_URI)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(RedgifsAPI::class.java)
    }

    private fun refreshAccessToken(): String? {
        val current = APIUtils.REDGIFS_TOKEN.get()
        if (current.isValid) return current.token

        try {
            val response = api.getRedgifsTemporaryToken().execute()
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                return null
            }
            val token = JSONObject(response.body() ?: return null).tokenOrNull("token") ?: return null
            APIUtils.REDGIFS_TOKEN.set(APIUtils.RedgifsAuthToken.expireIn1day(token))
            currentAccountSharedPreferences.edit().putString(SharedPreferencesUtils.REDGIFS_ACCESS_TOKEN, token).apply()
            return token
        } catch (e: IOException) {
            Log.e("RedgifsAccessTokenAuthenticator", "Token refresh failed", e)
        } catch (e: JSONException) {
            Log.e("RedgifsAccessTokenAuthenticator", "Invalid token response", e)
        }
        return null
    }

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code != 401 && response.code != 400) return response
        val header = response.request.header(APIUtils.AUTHORIZATION_KEY) ?: return response
        // The first request has no token yet. OkHttp trims the trailing space from "bearer ".
        val rejected = when {
            header.equals(APIUtils.AUTHORIZATION_BASE.trimEnd(), ignoreCase = true) -> ""
            header.startsWith(APIUtils.AUTHORIZATION_BASE, ignoreCase = true) ->
                header.substring(APIUtils.AUTHORIZATION_BASE.length).trim()
            else -> return response
        }
        val token = synchronized(this) {
            val stored = currentAccountSharedPreferences.getString(SharedPreferencesUtils.REDGIFS_ACCESS_TOKEN, "")
            if (rejected == stored) refreshAccessToken() else stored
        } ?: return response

        response.close()
        val request = response.request.newBuilder()
            .headers(APIUtils.getRedgifsOAuthHeader(token).toHeaders())
            .build()
        return chain.proceed(request)
    }
}
