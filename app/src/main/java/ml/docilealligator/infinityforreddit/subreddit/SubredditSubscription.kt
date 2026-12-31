package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object SubredditSubscription {
    interface SubredditSubscriptionListener {
        fun onSubredditSubscriptionSuccess()
        fun onSubredditSubscriptionFail()
        fun onSubredditSubscriptionNSFWBlocked() = onSubredditSubscriptionFail()
    }

    @JvmStatic
    fun subscribeToSubreddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        retrofit: Retrofit,
        accessToken: String?,
        subredditName: String,
        accountName: String,
        database: RedditDataRoomDatabase,
        listener: SubredditSubscriptionListener,
    ) {
        update(oauthRetrofit, accessToken, subredditName, "sub", listener) {
            fetchAndSave(executor, handler, oauthRetrofit, retrofit, accessToken, database, subredditName, accountName, listener)
        }
    }

    @JvmStatic
    fun anonymousSubscribeToSubreddit(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        database: RedditDataRoomDatabase,
        subredditName: String,
        listener: SubredditSubscriptionListener,
    ) {
        fetchAndSave(executor, handler, null, retrofit, "", database, subredditName, Account.ANONYMOUS_ACCOUNT, listener)
    }

    @JvmStatic
    fun unsubscribeToSubreddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        subredditName: String,
        accountName: String,
        database: RedditDataRoomDatabase,
        listener: SubredditSubscriptionListener,
    ) {
        update(oauthRetrofit, accessToken, subredditName, "unsub", listener) {
            remove(executor, handler, database, subredditName, accountName, listener)
        }
    }

    @JvmStatic
    fun anonymousUnsubscribeToSubreddit(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        subredditName: String,
        listener: SubredditSubscriptionListener,
    ) {
        remove(executor, handler, database, subredditName, Account.ANONYMOUS_ACCOUNT, listener)
    }

    private fun update(
        retrofit: Retrofit, token: String?, name: String, action: String,
        listener: SubredditSubscriptionListener, success: () -> Unit,
    ) {
        val params = mapOf(APIUtils.ACTION_KEY to action, APIUtils.SR_NAME_KEY to name)
        retrofit.create(RedditAPI::class.java).subredditSubscription(APIUtils.getOAuthHeader(token), params)
            .enqueueSuccess(listener::onSubredditSubscriptionFail) { success() }
    }

    private fun fetchAndSave(
        executor: Executor, handler: Handler, oauth: Retrofit?, retrofit: Retrofit, token: String?,
        database: RedditDataRoomDatabase, name: String, account: String, listener: SubredditSubscriptionListener,
    ) {
        FetchSubredditData.fetchSubredditData(executor, handler, oauth, retrofit, name, token,
            object : FetchSubredditData.FetchSubredditDataListener {
                override fun onFetchSubredditDataSuccess(subredditData: SubredditData, nCurrentOnlineSubscribers: Int) {
                    // Anonymous OAuth has no account that can opt in to adult content.
                    if (oauth == null && subredditData.isNSFW) return listener.onSubredditSubscriptionNSFWBlocked()
                    executor.deliver(handler, { listener.onSubredditSubscriptionFail() }, {
                        listener.onSubredditSubscriptionSuccess()
                    }) {
                        database.subscribedSubredditDao().insert(SubscribedSubredditData(
                            subredditData.id, subredditData.name, subredditData.iconUrl, account, false,
                        ))
                    }
                }

                override fun onFetchSubredditDataFail(isQuarantined: Boolean) = listener.onSubredditSubscriptionFail()
            })
    }

    private fun remove(
        executor: Executor, handler: Handler, database: RedditDataRoomDatabase,
        name: String, account: String, listener: SubredditSubscriptionListener,
    ) {
        executor.deliver(handler, { listener.onSubredditSubscriptionFail() }, { listener.onSubredditSubscriptionSuccess() }) {
            database.subscribedSubredditDao().deleteSubscribedSubreddit(name, account)
        }
    }
}
