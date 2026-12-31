package ml.docilealligator.infinityforreddit.thing

import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object SaveThing {
    interface SaveThingListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun saveThing(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        fullname: String,
        listener: SaveThingListener,
    ) {
        val params = mapOf(APIUtils.ID_KEY to fullname)
        oauthRetrofit.create(RedditAPI::class.java)
            .save(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::failed) { listener.success() }
    }

    @JvmStatic
    fun unsaveThing(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        fullname: String,
        listener: SaveThingListener,
    ) {
        val params = mapOf(APIUtils.ID_KEY to fullname)
        oauthRetrofit.create(RedditAPI::class.java)
            .unsave(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::failed) { listener.success() }
    }
}
