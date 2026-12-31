package ml.docilealligator.infinityforreddit.asynctasks

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

object FetchPostRequirements {

    @JvmStatic
    fun fetch(
        oauthRetrofit: Retrofit,
        accessToken: String,
        subredditName: String,
        listener: FetchPostRequirementsListener,
    ) {
        TaskRunner.launch(work = { dispatcher ->
            fetch(oauthRetrofit, accessToken, subredditName, dispatcher)
        }) { result ->
            if (result != null) listener.onSuccess(result) else listener.onFail()
        }
    }

    suspend fun fetch(
        oauthRetrofit: Retrofit,
        accessToken: String,
        subredditName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Boolean? = withContext(dispatcher) {
        requestOrNull {
            val response = oauthRetrofit.create(RedditAPI::class.java)
                .getPostRequirements(APIUtils.getOAuthHeader(accessToken), subredditName).awaitResponse()
            val json = JSONObject(response.successBody() ?: return@requestOrNull null)
            !json.isNull("is_flair_required") && json.getBoolean("is_flair_required")
        }
    }

    interface FetchPostRequirementsListener {
        fun onSuccess(isFlairRequired: Boolean)
        fun onFail()
    }
}
