package ml.docilealligator.infinityforreddit.asynctasks

import java.util.HashSet
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import org.json.JSONArray
import retrofit2.Retrofit
import retrofit2.awaitResponse

object FetchCrosspostableSubreddits {

    @JvmStatic
    fun fetch(
        oauthRetrofit: Retrofit,
        accessToken: String,
        sourceSubredditName: String,
        listener: FetchCrosspostableSubredditsListener,
    ) {
        TaskRunner.launch(work = { dispatcher ->
            fetch(oauthRetrofit, accessToken, sourceSubredditName, dispatcher)
        }) { result ->
            if (result != null) listener.onSuccess(result) else listener.onFail()
        }
    }

    suspend fun fetch(
        oauthRetrofit: Retrofit,
        accessToken: String,
        sourceSubredditName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Set<String>? = withContext(dispatcher) {
        requestOrNull {
            val response = oauthRetrofit.create(RedditAPI::class.java)
                .getCrosspostableSubreddits(APIUtils.getOAuthHeader(accessToken), sourceSubredditName).awaitResponse()
            val names = JSONArray(response.successBody() ?: return@requestOrNull null)
            HashSet<String>(names.length()).apply {
                for (i in 0 until names.length()) add(names.getString(i).lowercase(Locale.US))
            }
        }
    }

    interface FetchCrosspostableSubredditsListener {
        fun onSuccess(allowedSubreddits: Set<String>)
        fun onFail()
    }
}
