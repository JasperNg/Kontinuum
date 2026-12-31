package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import android.util.Log
import androidx.annotation.WorkerThread
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueResult
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.FlairUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONArray
import org.json.JSONException
import retrofit2.Retrofit

object FetchFlairs {
    interface FetchFlairsInSubredditListener {
        fun fetchSuccessful(flairs: List<Flair>?)
        fun fetchFailed()
    }

    @JvmStatic
    fun fetchFlairsInSubreddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        subredditName: String,
        listener: FetchFlairsInSubredditListener,
    ) {
        oauthRetrofit.create(RedditAPI::class.java).getFlairs(APIUtils.getOAuthHeader(accessToken), subredditName)
            .enqueueResult({ listener.fetchFailed() }) { response ->
                when {
                    response.isSuccessful -> executor.deliver(handler, { listener.fetchFailed() }, listener::fetchSuccessful) {
                        parseFlairs(requireNotNull(response.body()))
                    }
                    response.code() == 403 -> listener.fetchSuccessful(null)
                    else -> listener.fetchFailed()
                }
            }
    }

    @WorkerThread
    private fun parseFlairs(body: String): ArrayList<Flair> {
        val items = JSONArray(body)
        val result = ArrayList<Flair>(items.length())
        for (i in 0 until items.length()) {
            try {
                val item = items.getJSONObject(i)
                result.add(Flair(
                    item.getString(JSONUtils.ID_KEY), item.getString(JSONUtils.TEXT_KEY),
                    FlairUtils.richtextToHtml(item.optJSONArray(JSONUtils.RICHTEXT_KEY)),
                    item.getBoolean(JSONUtils.TEXT_EDITABLE_KEY),
                ))
            } catch (e: JSONException) {
                Log.e("FetchFlairs", "Skipping invalid flair", e)
            }
        }
        return result
    }
}
