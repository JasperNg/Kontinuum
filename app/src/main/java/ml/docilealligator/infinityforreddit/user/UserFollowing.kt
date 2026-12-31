package ml.docilealligator.infinityforreddit.user

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object UserFollowing {
    interface UserFollowingListener {
        fun onUserFollowingSuccess()
        fun onUserFollowingFail()
    }

    @JvmStatic
    fun followUser(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        retrofit: Retrofit,
        accessToken: String?,
        username: String,
        accountName: String,
        database: RedditDataRoomDatabase,
        listener: UserFollowingListener,
    ) {
        update(oauthRetrofit, accessToken, username, "sub", listener) {
            fetchAndSave(executor, handler, oauthRetrofit, retrofit, accessToken, username, database, accountName, listener)
            listener.onUserFollowingSuccess()
        }
    }

    @JvmStatic
    fun anonymousFollowUser(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        username: String,
        database: RedditDataRoomDatabase,
        listener: UserFollowingListener,
    ) {
        fetchAndSave(executor, handler, null, retrofit, null, username, database, Account.ANONYMOUS_ACCOUNT, listener)
    }

    @JvmStatic
    fun unfollowUser(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        retrofit: Retrofit,
        accessToken: String?,
        username: String,
        accountName: String,
        database: RedditDataRoomDatabase,
        listener: UserFollowingListener,
    ) {
        update(oauthRetrofit, accessToken, username, "unsub", listener) {
            clear(executor, handler, database, username, accountName, listener)
        }
    }

    @JvmStatic
    fun anonymousUnfollowUser(
        executor: Executor,
        handler: Handler,
        username: String,
        database: RedditDataRoomDatabase,
        listener: UserFollowingListener,
    ) {
        clear(executor, handler, database, username, Account.ANONYMOUS_ACCOUNT, listener)
    }

    private fun update(
        retrofit: Retrofit, token: String?, username: String, action: String,
        listener: UserFollowingListener, success: () -> Unit,
    ) {
        val params = mapOf(APIUtils.ACTION_KEY to action, APIUtils.SR_NAME_KEY to "u_$username")
        retrofit.create(RedditAPI::class.java).subredditSubscription(APIUtils.getOAuthHeader(token), params)
            .enqueueSuccess(listener::onUserFollowingFail) { success() }
    }

    private fun fetchAndSave(
        executor: Executor, handler: Handler, oauth: Retrofit?, retrofit: Retrofit, token: String?,
        username: String, database: RedditDataRoomDatabase, account: String, listener: UserFollowingListener,
    ) {
        // For signed-in users the server response already delivered success.
        FetchUserData.fetchUserData(executor, handler, null, oauth, retrofit, token, username,
            object : FetchUserData.FetchUserDataListener {
                override fun onFetchUserDataSuccess(userData: UserData) {
                    executor.deliver(handler, { onFetchUserDataFailed() }, {
                        if (oauth == null) listener.onUserFollowingSuccess()
                    }) {
                        val dao = database.subscribedUserDao()
                        dao.insertIfAbsent(userData.name, userData.iconUrl, account)
                        dao.updateFollowed(userData.name, account, true)
                    }
                }

                override fun onFetchUserDataFailed() {
                    if (oauth == null) listener.onUserFollowingFail()
                }
            })
    }

    private fun clear(
        executor: Executor, handler: Handler, database: RedditDataRoomDatabase,
        username: String, account: String, listener: UserFollowingListener,
    ) {
        // Followed and saved users share a row. Preserve a saved user's other flags.
        executor.deliver(handler, { listener.onUserFollowingFail() }, { listener.onUserFollowingSuccess() }) {
            val dao = database.subscribedUserDao()
            dao.updateFollowed(username, account, false)
            dao.deleteIfNeitherFollowedNorSaved(username, account)
        }
    }
}
