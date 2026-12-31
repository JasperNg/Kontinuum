package ml.docilealligator.infinityforreddit.post

import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.asynctasks.TaskRunner
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

suspend fun hidePost(oauthRetrofit: Retrofit, accessToken: String?, fullname: String): Boolean =
    requestOrNull {
        oauthRetrofit.create(RedditAPIKt::class.java)
            .hide(APIUtils.getOAuthHeader(accessToken), mapOf(APIUtils.ID_KEY to fullname)).isSuccessful
    } == true

suspend fun unhidePost(oauthRetrofit: Retrofit, accessToken: String?, fullname: String): Boolean =
    requestOrNull {
        oauthRetrofit.create(RedditAPIKt::class.java)
            .unhide(APIUtils.getOAuthHeader(accessToken), mapOf(APIUtils.ID_KEY to fullname)).isSuccessful
    } == true

object HidePost {
    @JvmStatic
    fun hidePost(oauthRetrofit: Retrofit, accessToken: String?, fullname: String, listener: HidePostListener) {
        TaskRunner.launch(work = { hidePost(oauthRetrofit, accessToken, fullname) }) {
            if (it) listener.success() else listener.failed()
        }
    }

    @JvmStatic
    fun unhidePost(oauthRetrofit: Retrofit, accessToken: String?, fullname: String, listener: HidePostListener) {
        TaskRunner.launch(work = { unhidePost(oauthRetrofit, accessToken, fullname) }) {
            if (it) listener.success() else listener.failed()
        }
    }

    interface HidePostListener {
        fun success()
        fun failed()
    }
}
