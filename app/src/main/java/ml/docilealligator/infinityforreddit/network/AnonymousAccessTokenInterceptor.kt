package ml.docilealligator.infinityforreddit.network

import android.content.Context
import android.util.Log
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.utils.APIUtils
import okhttp3.Interceptor
import okhttp3.Response
import org.json.JSONObject
import retrofit2.Retrofit
import java.util.concurrent.atomic.AtomicReference

class AnonymousAccessTokenInterceptor(
    context: Context,
    private val retrofit: Retrofit,
    private val redditDataRoomDatabase: RedditDataRoomDatabase
) : Interceptor {
    private val context = context.applicationContext ?: context
    private val processToken = AtomicReference<String?>(null)
    // The singleton can outlive multiple instrumented sessions and their Room data.
    private val cachedAccessToken: AtomicReference<String?>
        get() = if (BuildConfig.DEBUG) NetworkModule.testRouting?.anonymousToken ?: processToken else processToken
    private val refreshLock = Any()

    private companion object {
        const val TAG = "AnonymousAccessTokenInterceptor"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath
        if (path.contains("/api/v1/access_token")
            || path.contains("/api/v1/authorize")
            || !originalRequest.url.host.equals("www.reddit.com")) {
            return chain.proceed(originalRequest)
        }

        val newUrl = originalRequest.url.newBuilder().host("oauth.reddit.com").build()

        val token = getOrFetchToken() ?: return chain.proceed(originalRequest)

        val authenticatedRequest = originalRequest.newBuilder()
            .url(newUrl)
            .header("Authorization", "bearer $token")
            .build()

        val response = chain.proceed(authenticatedRequest)
        if (response.code != 401 && response.code != 403) return response
        response.close()

        // Serialize refresh only. Retrying while holding the lock stalls every other request.
        val newToken = synchronized(refreshLock) {
            val current = getOrFetchToken()
            if (current != null && current != token) current else refreshToken()
        }
        val retry = if (newToken == null) response.request else authenticatedRequest.newBuilder()
            .header("Authorization", "Bearer $newToken")
            .build()
        return chain.proceed(retry)
    }

    private fun getOrFetchToken(): String? {
        return cachedAccessToken.get() ?: synchronized(refreshLock) {
            cachedAccessToken.get() ?: redditDataRoomDatabase.accountDaoKt().getAnonymousAccessToken()
                ?.takeIf { it.isNotBlank() }
                ?.also { cachedAccessToken.set(it) }
                ?: refreshToken()
        }
    }

    private fun refreshToken(): String? {
        return try {
            val params = mutableMapOf<String, String>()
            params[APIUtils.GRANT_TYPE_KEY] = "https://oauth.reddit.com/grants/installed_client"
            params["device_id"] = "DO_NOT_TRACK_THIS_DEVICE"

            val response = retrofit.create(RedditAPIKt::class.java).getAnonymousAccessToken(
                APIUtils.getHttpBasicAuthHeader(context), params
            ).execute()
            if (response.isSuccessful) {
                val newAccessToken = response.body()?.let {
                    JSONObject(it).tokenOrNull(APIUtils.ACCESS_TOKEN_KEY)
                }
                if (newAccessToken == null) {
                    Log.w(TAG, "Anonymous token refresh succeeded but returned an empty body")
                } else {
                    redditDataRoomDatabase.accountDaoKt().setAnonymousAccessToken(newAccessToken)
                    cachedAccessToken.set(newAccessToken)
                }

                newAccessToken
            } else {
                response.errorBody()?.close()
                null
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            e.printStackTrace()
            null
        }
    }
}
