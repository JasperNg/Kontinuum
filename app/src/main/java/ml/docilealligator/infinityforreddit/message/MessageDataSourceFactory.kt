package ml.docilealligator.infinityforreddit.message

import android.os.Handler
import androidx.lifecycle.MutableLiveData
import androidx.paging.DataSource
import java.util.Locale
import java.util.concurrent.Executor
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class MessageDataSourceFactory(
    private val executor: Executor,
    private val handler: Handler,
    private val oauthRetrofit: Retrofit,
    private val locale: Locale,
    private val accessToken: String?,
    @Volatile private var where: String,
) : DataSource.Factory<String, Message>() {
    val messageDataSourceLiveData = MutableLiveData<MessageDataSource>()
    @Volatile var messageDataSource: MessageDataSource? = null
        private set

    override fun create(): MessageDataSource {
        val source = MessageDataSource(
            executor, handler, oauthRetrofit, locale, accessToken, where,
        )
        messageDataSource = source
        messageDataSourceLiveData.postValue(source)
        return source
    }

    fun changeWhere(value: String) {
        where = value
    }
}
