package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object FetchMyMultiReddits {
    interface FetchMyMultiRedditsListener : ParseMultiReddit.ParseMultiRedditsListListener

    @JvmStatic
    fun fetchMyMultiReddits(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        listener: FetchMyMultiRedditsListener,
    ) {
        val api = oauthRetrofit.create(RedditAPI::class.java)
        val call = api.getMyMultiReddits(APIUtils.getOAuthHeader(accessToken))
        call.enqueueSuccess(listener::failed) { body ->
            ParseMultiReddit.parseMultiRedditsList(executor, handler, body, listener)
        }
    }
}
