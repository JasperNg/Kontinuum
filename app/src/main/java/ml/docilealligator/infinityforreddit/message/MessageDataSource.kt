package ml.docilealligator.infinityforreddit.message

import android.os.Handler
import java.util.Locale
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.RedditListingSource
import retrofit2.Retrofit

class MessageDataSource(
    private val executor: Executor,
    private val handler: Handler,
    private val oauthRetrofit: Retrofit,
    private val locale: Locale,
    private val accessToken: String?,
    private val where: String,
) : RedditListingSource<Message>() {
    fun hasPostLiveData() = hasItems

    override fun fetch(
        cursor: String?, success: (List<Message>, String?) -> Unit, failure: () -> Unit,
    ) {
        val type = if (where == FetchMessage.WHERE_MESSAGES) FetchMessage.MESSAGE_TYPE_PRIVATE_MESSAGE
            else FetchMessage.MESSAGE_TYPE_INBOX
        FetchMessage.fetchInbox(executor, handler, oauthRetrofit, locale, accessToken, where, cursor, type,
            object : FetchMessage.FetchMessagesListener {
                override fun fetchSuccess(messages: List<Message>, after: String?) = success(messages, after)
                override fun fetchFailed() = failure()
            })
    }

    override fun errorMessage(initial: Boolean) = if (initial) "Error fetch messages" else "Error fetching data"
}
