package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import androidx.annotation.WorkerThread
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

object FetchMultiRedditInfo {
    interface FetchMultiRedditInfoListener {
        fun success(multiReddit: MultiReddit)
        fun failed()
    }

    @JvmStatic
    fun fetchMultiRedditInfo(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        accessToken: String,
        multipath: String,
        listener: FetchMultiRedditInfoListener,
    ) {
        retrofit.create(RedditAPI::class.java).getMultiRedditInfo(APIUtils.getOAuthHeader(accessToken), multipath)
            .enqueueSuccess(listener::failed) { body ->
                executor.deliver(handler, { listener.failed() }, listener::success) {
                    requireNotNull(parseMultiRedditInfo(body))
                }
            }
    }

    @JvmStatic
    fun publicFetchMultiRedditInfo(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        multipath: String,
        listener: FetchMultiRedditInfoListener,
    ) {
        retrofit.create(RedditAPI::class.java).getPublicMultiRedditInfo(multipath)
            .enqueueSuccess(listener::failed) { body ->
                executor.deliver(handler, { listener.failed() }, listener::success) {
                    requireNotNull(parseMultiRedditInfo(body))
                }
            }
    }

    @JvmStatic
    fun anonymousFetchMultiRedditInfo(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        multipath: String,
        listener: FetchMultiRedditInfoListener,
    ) {
        executor.deliver(handler, { listener.failed() }, listener::success) {
            val multi = requireNotNull(database.multiRedditDao().getMultiReddit(multipath, Account.ANONYMOUS_ACCOUNT))
            multi.subreddits = database.anonymousMultiredditSubredditDao().getAllAnonymousMultiRedditSubreddits(multipath)
                .mapTo(ArrayList()) { ExpandedSubredditInMultiReddit(it.subredditName, it.iconUrl) }
            multi
        }
    }

    @JvmStatic
    @WorkerThread
    fun parseMultiRedditInfo(response: String?): MultiReddit? {
        if (response == null) return null
        return try {
            ParseMultiReddit.parseMultiReddit(JSONObject(response).getJSONObject(JSONUtils.DATA_KEY))
        } catch (e: JSONException) {
            null
        }
    }
}
