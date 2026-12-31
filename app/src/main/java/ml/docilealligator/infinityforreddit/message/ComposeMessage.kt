package ml.docilealligator.infinityforreddit.message

import android.os.Handler
import java.util.Locale
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object ComposeMessage {
    interface ComposeMessageListener {
        fun composeMessageSuccess()
        fun composeMessageFailed(errorMessage: String?)
    }

    @JvmStatic
    fun composeMessage(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String,
        locale: Locale,
        username: String,
        subject: String,
        message: String,
        listener: ComposeMessageListener,
    ) {
        executor.deliver(handler, { listener.composeMessageFailed(it.message) }, { error: String? ->
            if (error == null) listener.composeMessageSuccess() else listener.composeMessageFailed(error)
        }) {
            val params = mapOf(
                APIUtils.API_TYPE_KEY to "json", APIUtils.RETURN_RTJSON_KEY to "true",
                APIUtils.SUBJECT_KEY to subject, APIUtils.TEXT_KEY to message, APIUtils.TO_KEY to username,
            )
            val response = oauthRetrofit.create(RedditAPI::class.java)
                .composePrivateMessage(APIUtils.getOAuthHeader(accessToken), params).execute()
            if (response.isSuccessful) ParseMessage.parseRepliedMessageErrorMessage(response.body()) else response.message()
        }
    }
}
