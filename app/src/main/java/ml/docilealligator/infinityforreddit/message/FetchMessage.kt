package ml.docilealligator.infinityforreddit.message

import android.os.Handler
import java.util.Locale
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONObject
import retrofit2.Retrofit

object FetchMessage {
    const val WHERE_INBOX = "inbox"
    const val WHERE_UNREAD = "unread"
    const val WHERE_SENT = "sent"
    const val WHERE_COMMENTS = "comments"
    const val WHERE_MESSAGES = "messages"
    const val WHERE_MESSAGES_DETAIL = "messages_detail"
    const val MESSAGE_TYPE_INBOX = 0
    const val MESSAGE_TYPE_PRIVATE_MESSAGE = 1
    const val MESSAGE_TYPE_NOTIFICATION = 2

    interface FetchMessagesListener {
        fun fetchSuccess(messages: List<Message>, after: String?)
        fun fetchFailed()
    }

    interface FetchUnreadMessagesCountListener {
        fun fetchSuccess(unreadCount: Int)
        fun fetchFailed()
    }

    @JvmStatic
    fun fetchInbox(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        locale: Locale,
        accessToken: String?,
        where: String,
        after: String?,
        messageType: Int,
        listener: FetchMessagesListener,
    ) {
        oauthRetrofit.create(RedditAPI::class.java).getMessages(APIUtils.getOAuthHeader(accessToken), where, after)
            .enqueueSuccess(listener::fetchFailed) { body ->
                executor.deliver(handler, { listener.fetchFailed() }, { (messages, next) ->
                    listener.fetchSuccess(messages, next)
                }) {
                    val data = JSONObject(requireNotNull(body)).getJSONObject(JSONUtils.DATA_KEY)
                    ParseMessage.parseMessages(data.getJSONArray(JSONUtils.CHILDREN_KEY), locale, messageType) to
                        data.getString(JSONUtils.AFTER_KEY)
                }
            }
    }

    @JvmStatic
    fun fetchUnreadMessagesCount(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String,
        listener: FetchUnreadMessagesCountListener,
    ) {
        // Reddit's inbox_count can be stale. Count the first unread page (up to 100 items).
        oauthRetrofit.create(RedditAPI::class.java).getMessages(APIUtils.getOAuthHeader(accessToken), WHERE_UNREAD, null)
            .enqueueSuccess(listener::fetchFailed) { body ->
                executor.deliver(handler, { listener.fetchFailed() }, listener::fetchSuccess) {
                    JSONObject(requireNotNull(body)).getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY).length()
                }
            }
    }
}
