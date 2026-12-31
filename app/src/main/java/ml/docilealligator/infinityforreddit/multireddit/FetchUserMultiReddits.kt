package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object FetchUserMultiReddits {
    interface FetchUserMultiRedditsListener : ParseMultiReddit.ParseMultiRedditsListListener

    @JvmStatic
    fun fetchUserMultiReddits(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        username: String,
        listener: FetchUserMultiRedditsListener,
    ) {
        val api = oauthRetrofit.create(RedditAPI::class.java)
        val call = if (accountName == Account.ANONYMOUS_ACCOUNT) api.getPublicUserMultiReddits(username)
            else api.getUserMultiReddits(APIUtils.getOAuthHeader(accessToken), username)
        call.enqueueSuccess(listener::failed) { body ->
            ParseMultiReddit.parseMultiRedditsList(executor, handler, body, listener)
        }
    }
}
