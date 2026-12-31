package ml.docilealligator.infinityforreddit.thing

import android.content.SharedPreferences
import android.os.Handler
import androidx.annotation.WorkerThread
import java.io.IOException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedgifsAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.video.FetchVideoLinkListener
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Response
import retrofit2.Retrofit

object FetchRedgifsVideoLinks {
    @JvmStatic
    fun fetchRedgifsVideoLinks(
        executor: Executor,
        handler: Handler,
        redgifsRetrofit: Retrofit,
        currentAccountSharedPreferences: SharedPreferences,
        redgifsId: String?,
        listener: FetchVideoLinkListener,
    ) {
        executor.deliver(handler, { listener.failed(null) }, { deliverVideo(it, listener) }) {
            fetchRedgifsVideoLinkSync(redgifsRetrofit, currentAccountSharedPreferences, redgifsId)
        }
    }

    @JvmStatic
    fun fetchRedgifsVideoLinksInRecyclerViewAdapter(
        executor: Executor,
        handler: Handler,
        redgifsCall: Call<String>,
        listener: FetchVideoLinkListener,
    ) {
        executor.deliver(handler, { listener.failed(null) }, { deliverVideo(it, listener) }) {
            parse(redgifsCall.execute())
        }
    }

    @JvmStatic
    @WorkerThread
    fun fetchRedgifsVideoLinkSync(
        redgifsRetrofit: Retrofit, currentAccountSharedPreferences: SharedPreferences, redgifsId: String?,
    ): String? {
        if (redgifsId.isNullOrEmpty()) return null
        val api = redgifsRetrofit.create(RedgifsAPI::class.java)
        fun request(token: String) =
            api.getRedgifsData(APIUtils.getRedgifsOAuthHeader(token), redgifsId, APIUtils.USER_AGENT).execute()

        return try {
            val token = APIUtils.REDGIFS_TOKEN.get().takeIf { it.isValid }?.token
                ?: refresh(api, currentAccountSharedPreferences) ?: return null
            val response = request(token)
            if (response.code() == 401) {
                parse(request(refresh(api, currentAccountSharedPreferences) ?: return null))
            } else parse(response)
        } catch (e: IOException) {
            null
        } catch (e: JSONException) {
            null
        }
    }

    private fun refresh(api: RedgifsAPI, preferences: SharedPreferences): String? {
        val response = api.getRedgifsTemporaryToken().execute()
        if (!response.isSuccessful) return null
        val token = JSONObject(response.body() ?: return null).getString("token")
        if (token.isBlank() || token == "null") return null
        APIUtils.REDGIFS_TOKEN.set(APIUtils.RedgifsAuthToken.expireIn1day(token))
        preferences.edit().putString(SharedPreferencesUtils.REDGIFS_ACCESS_TOKEN, token).apply()
        return token
    }

    private fun parse(response: Response<String>): String? {
        if (!response.isSuccessful) return null
        val urls = JSONObject(response.body() ?: return null).getJSONObject(JSONUtils.GIF_KEY)
            .getJSONObject(JSONUtils.URLS_KEY)
        return when {
            !urls.isNull(JSONUtils.HD_KEY) -> urls.getString(JSONUtils.HD_KEY)
            !urls.isNull("sd") -> urls.getString("sd")
            else -> null
        }
    }

    private fun deliverVideo(url: String?, listener: FetchVideoLinkListener) {
        if (url == null) return listener.failed(null)
        val video = if ("-silent" in url) url.substringBefore("-silent") + ".mp4" else url
        listener.onFetchRedgifsVideoLinkSuccess(video, video)
    }
}
