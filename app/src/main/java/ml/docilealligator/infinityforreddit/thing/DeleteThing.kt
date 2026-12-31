package ml.docilealligator.infinityforreddit.thing

import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object DeleteThing {
    interface DeleteThingListener {
        fun deleteSuccess()
        fun deleteFailed()
    }

    @JvmStatic
    fun delete(
        oauthRetrofit: Retrofit,
        fullname: String,
        accessToken: String,
        listener: DeleteThingListener,
    ) {
        val params = mapOf(APIUtils.ID_KEY to fullname)
        oauthRetrofit.create(RedditAPI::class.java)
            .delete(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::deleteFailed) { listener.deleteSuccess() }
    }
}
