package ml.docilealligator.infinityforreddit.message

import android.os.Handler
import java.util.Locale
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

object ReplyMessage {
    interface ReplyMessageListener {
        fun replyMessageSuccess(message: Message?)
        fun replyMessageFailed(errorMessage: String?)
    }

    @JvmStatic
    fun replyMessage(
        executor: Executor,
        handler: Handler,
        messageMarkdown: String,
        thingFullname: String,
        locale: Locale,
        oauthRetrofit: Retrofit,
        accessToken: String,
        listener: ReplyMessageListener,
    ) {
        executor.execute {
            val params = mapOf(
                APIUtils.API_TYPE_KEY to "json", APIUtils.RETURN_RTJSON_KEY to "true",
                APIUtils.TEXT_KEY to messageMarkdown, APIUtils.THING_ID_KEY to thingFullname,
            )
            try {
                val response = oauthRetrofit.create(RedditAPI::class.java)
                    .sendCommentOrReplyToMessage(APIUtils.getOAuthHeader(accessToken), params).execute()
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    handler.post { listener.replyMessageFailed(response.message()) }
                    return@execute
                }
                try {
                    val item = JSONObject(body).getJSONObject(JSONUtils.JSON_KEY).getJSONObject(JSONUtils.DATA_KEY)
                        .getJSONArray(JSONUtils.THINGS_KEY).getJSONObject(0)
                    val message = ParseMessage.parseSingleMessage(item, locale, FetchMessage.MESSAGE_TYPE_PRIVATE_MESSAGE)
                    handler.post { listener.replyMessageSuccess(message) }
                } catch (e: JSONException) {
                    val error = ParseMessage.parseRepliedMessageErrorMessage(body)
                    handler.post { listener.replyMessageFailed(error) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handler.post { listener.replyMessageFailed(e.message) }
            }
        }
    }
}
