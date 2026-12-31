package ml.docilealligator.infinityforreddit.thing

import android.os.Handler
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object ReplyNotificationsToggle {
    interface SendNotificationListener {
        fun onSuccess()
        fun onError()
    }

    @JvmStatic
    fun toggleEnableNotification(
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        comment: Comment,
        listener: SendNotificationListener,
    ) {
        val params = mapOf(
            APIUtils.ID_KEY to comment.fullName,
            APIUtils.STATE_KEY to (!comment.isSendReplies).toString(),
        )
        oauthRetrofit.create(RedditAPI::class.java)
            .toggleRepliesNotification(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess({ handler.post(listener::onError) }) { handler.post(listener::onSuccess) }
    }
}
