package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

object LoadSubredditIcon {

    @JvmStatic
    fun loadSubredditIcon(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        subredditName: String,
        accessToken: String?,
        accountName: String,
        oauthRetrofit: Retrofit?,
        retrofit: Retrofit,
        loadSubredditIconListener: LoadSubredditIconListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            loadSubredditIcon(
                redditDataRoomDatabase, subredditName, accessToken, accountName, oauthRetrofit, retrofit, dispatcher)
        }) { result ->
            loadSubredditIconListener.loadIconSuccess(result)
        }
    }

    suspend fun loadSubredditIcon(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        subredditName: String,
        accessToken: String?,
        accountName: String,
        oauthRetrofit: Retrofit?,
        retrofit: Retrofit,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): String? = withContext(dispatcher) {
        val cached: SubredditData? = redditDataRoomDatabase.subredditDao().getSubredditData(subredditName)
        if (cached != null) return@withContext cached.iconUrl
        val subreddit = requestOrNull {
            val call = if (accountName == Account.ANONYMOUS_ACCOUNT || oauthRetrofit == null) {
                retrofit.create(RedditAPI::class.java).getSubredditData(subredditName)
            } else {
                oauthRetrofit.create(RedditAPI::class.java)
                    .getSubredditDataOauth(subredditName, APIUtils.getOAuthHeader(accessToken))
            }
            val json = JSONObject(call.awaitResponse().successBody() ?: return@requestOrNull null)
            ParseSubredditData.parseSubredditDataSync(json.getJSONObject(JSONUtils.DATA_KEY), true)
        } ?: return@withContext null
        InsertSubscribedThings.insertSubscribedThings(
            redditDataRoomDatabase, accountName, null, null, listOf(subreddit), dispatcher,
        )
        subreddit.iconUrl
    }

    fun interface LoadSubredditIconListener {
        fun loadIconSuccess(iconImageUrl: String?)
    }
}
