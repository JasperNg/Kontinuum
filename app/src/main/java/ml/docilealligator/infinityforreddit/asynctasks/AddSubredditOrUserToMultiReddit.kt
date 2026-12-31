package ml.docilealligator.infinityforreddit.asynctasks

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

object AddSubredditOrUserToMultiReddit {
    interface AddSubredditOrUserToMultiRedditListener {
        fun success()
        fun failed(code: Int)
    }

    @JvmStatic
    fun addSubredditOrUserToMultiReddit(
        oauthRetrofit: Retrofit,
        accessToken: String,
        multipath: String,
        subredditName: String,
        addSubredditOrUserToMultiRedditListener: AddSubredditOrUserToMultiRedditListener,
    ) {
        TaskRunner.launch(work = { dispatcher ->
            addSubredditOrUserToMultiReddit(oauthRetrofit, accessToken, multipath, subredditName, dispatcher)
        }) { result ->
            if (result == null) addSubredditOrUserToMultiRedditListener.success()
            else addSubredditOrUserToMultiRedditListener.failed(result)
        }
    }

    suspend fun addSubredditOrUserToMultiReddit(
        oauthRetrofit: Retrofit,
        accessToken: String,
        multipath: String,
        subredditName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Int? = withContext(dispatcher) {
        val params = mapOf(APIUtils.MODEL_KEY to JSONObject().put("name", subredditName).toString())
        try {
            val response = oauthRetrofit.create(RedditAPI::class.java)
                .addSubredditToMultiReddit(APIUtils.getOAuthHeader(accessToken), params, multipath, subredditName)
                .awaitResponse()
            if (response.isSuccessful) null else response.code()
        } catch (e: IOException) {
            -1
        }
    }
}
