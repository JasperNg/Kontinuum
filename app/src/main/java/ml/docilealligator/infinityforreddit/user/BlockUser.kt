package ml.docilealligator.infinityforreddit.user

import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object BlockUser {
    interface BlockUserListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun blockUser(
        oauthRetrofit: Retrofit,
        accessToken: String,
        username: String,
        listener: BlockUserListener,
    ) {
        val params = mapOf(APIUtils.NAME_KEY to username)
        oauthRetrofit.create(RedditAPI::class.java)
            .blockUser(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::failed) { listener.success() }
    }
}
