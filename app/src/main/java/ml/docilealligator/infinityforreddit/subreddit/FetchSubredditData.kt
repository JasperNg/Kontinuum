package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import java.io.IOException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object FetchSubredditData {
    interface FetchSubredditDataListener {
        fun onFetchSubredditDataSuccess(subredditData: SubredditData, nCurrentOnlineSubscribers: Int)
        fun onFetchSubredditDataFail(isQuarantined: Boolean)
    }

    interface FetchSubredditListingDataListener {
        fun onFetchSubredditListingDataSuccess(subredditData: ArrayList<SubredditData>, after: String)
        fun onFetchSubredditListingDataFail()
    }

    @JvmStatic
    fun fetchSubredditData(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit?,
        retrofit: Retrofit,
        subredditName: String,
        accessToken: String?,
        listener: FetchSubredditDataListener,
    ) {
        executor.execute {
            try {
                val request = if (oauthRetrofit == null) {
                    retrofit.create(RedditAPI::class.java).getSubredditData(subredditName)
                } else {
                    oauthRetrofit.create(RedditAPI::class.java)
                        .getSubredditDataOauth(subredditName, APIUtils.getOAuthHeader(accessToken))
                }
                val response = request.execute()
                if (response.isSuccessful) ParseSubredditData.parseSubredditDataSync(handler, response.body(), listener)
                else handler.post { listener.onFetchSubredditDataFail(response.code() == 403) }
            } catch (e: IOException) {
                handler.post { listener.onFetchSubredditDataFail(false) }
            }
        }
    }

    @JvmStatic
    fun fetchSubredditListingData(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        oauthRetrofit: Retrofit,
        query: String?,
        after: String?,
        sortType: SortType.Type,
        accessToken: String?,
        accountName: String,
        nsfw: Boolean,
        listener: FetchSubredditListingDataListener,
    ) {
        executor.execute {
            val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
            val api = (if (anonymous) retrofit else oauthRetrofit).create(RedditAPI::class.java)
            val headers = if (anonymous) emptyMap() else APIUtils.getOAuthHeader(accessToken)
            try {
                val response = api.searchSubreddits(query, after, sortType, if (nsfw) 1 else 0, headers).execute()
                if (response.isSuccessful) ParseSubredditData.parseSubredditListingDataSync(handler, response.body(), nsfw, listener)
                else handler.post(listener::onFetchSubredditListingDataFail)
            } catch (e: IOException) {
                handler.post(listener::onFetchSubredditListingDataFail)
            }
        }
    }
}
