package ml.docilealligator.infinityforreddit.account

import android.os.Handler
import androidx.core.text.HtmlCompat
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit

object FetchMyInfo {
    interface FetchMyInfoListener {
        fun onFetchMyInfoSuccess(name: String, profileImageUrl: String, bannerImageUrl: String?, karma: Int, isMod: Boolean)
        fun onFetchMyInfoFailed(parseFailed: Boolean)
    }

    @JvmStatic
    fun fetchAccountInfo(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String,
        listener: FetchMyInfoListener,
    ) {
        val call = oauthRetrofit.create(RedditAPI::class.java).getMyInfo(APIUtils.getOAuthHeader(accessToken))
        call.enqueue(object : Callback<String> {
            override fun onResponse(call: Call<String>, response: Response<String>) {
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    listener.onFetchMyInfoFailed(false)
                    return
                }
                executor.execute {
                    try {
                        val json = JSONObject(body)
                        val name = json.getString(JSONUtils.NAME_KEY)
                        val profile = json.imageUrl(JSONUtils.ICON_IMG_KEY)
                        val banner = if (json.isNull(JSONUtils.SUBREDDIT_KEY)) null else {
                            json.getJSONObject(JSONUtils.SUBREDDIT_KEY).imageUrl(JSONUtils.BANNER_IMG_KEY)
                        }
                        val karma = json.getInt(JSONUtils.TOTAL_KARMA_KEY)
                        val isMod = json.getBoolean(JSONUtils.IS_MOD_KEY)
                        database.accountDao().updateAccountInfo(name, profile, banner, karma, isMod)
                        handler.post { listener.onFetchMyInfoSuccess(name, profile, banner, karma, isMod) }
                    } catch (_: JSONException) {
                        handler.post { listener.onFetchMyInfoFailed(true) }
                    }
                }
            }

            override fun onFailure(call: Call<String>, t: Throwable) {
                listener.onFetchMyInfoFailed(false)
            }
        })
    }

    private fun JSONObject.imageUrl(key: String) =
        HtmlCompat.fromHtml(getString(key), HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
}
