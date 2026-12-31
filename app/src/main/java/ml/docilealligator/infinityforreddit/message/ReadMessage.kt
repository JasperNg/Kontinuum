package ml.docilealligator.infinityforreddit.message

import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object ReadMessage {
    interface ReadMessageListener {
        fun readSuccess()
        fun readFailed()
    }

    @JvmStatic
    fun readMessage(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        commaSeparatedFullnames: String,
        listener: ReadMessageListener,
    ) {
        val params = mapOf(APIUtils.ID_KEY to commaSeparatedFullnames)
        oauthRetrofit.create(RedditAPI::class.java)
            .readMessage(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::readFailed) { listener.readSuccess() }
    }
}
