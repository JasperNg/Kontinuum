package ml.docilealligator.infinityforreddit.thing

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.InsertSubscribedThings
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object FavoriteThing {
    interface FavoriteThingListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun favoriteSubreddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        subscribedSubredditData: SubscribedSubredditData,
        listener: FavoriteThingListener,
    ) {
        val name = subscribedSubredditData.name ?: return listener.failed()
        update(oauthRetrofit, accessToken, name, true, accountName == Account.ANONYMOUS_ACCOUNT, listener) {
            InsertSubscribedThings.insertSubscribedThings(executor, handler, database, subscribedSubredditData, listener::success)
        }
    }

    @JvmStatic
    fun unfavoriteSubreddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        subscribedSubredditData: SubscribedSubredditData,
        listener: FavoriteThingListener,
    ) {
        val name = subscribedSubredditData.name ?: return listener.failed()
        update(oauthRetrofit, accessToken, name, false, accountName == Account.ANONYMOUS_ACCOUNT, listener) {
            InsertSubscribedThings.insertSubscribedThings(executor, handler, database, subscribedSubredditData, listener::success)
        }
    }

    @JvmStatic
    fun favoriteUser(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        subscribedUserData: SubscribedUserData,
        listener: FavoriteThingListener,
    ) {
        val name = subscribedUserData.name
        val local = accountName == Account.ANONYMOUS_ACCOUNT || !subscribedUserData.isFollowed
        update(oauthRetrofit, accessToken, "u_$name", true, local, listener) {
            executor.execute {
                database.subscribedUserDao().updateFavorite(name, accountName, true)
                handler.post(listener::success)
            }
        }
    }

    @JvmStatic
    fun unfavoriteUser(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        subscribedUserData: SubscribedUserData,
        listener: FavoriteThingListener,
    ) {
        val name = subscribedUserData.name
        val local = accountName == Account.ANONYMOUS_ACCOUNT || !subscribedUserData.isFollowed
        update(oauthRetrofit, accessToken, "u_$name", false, local, listener) {
            executor.execute {
                database.subscribedUserDao().updateFavorite(name, accountName, false)
                handler.post(listener::success)
            }
        }
    }

    private fun update(
        retrofit: Retrofit, token: String?, name: String, favorite: Boolean, local: Boolean,
        listener: FavoriteThingListener, persist: () -> Unit,
    ) {
        if (local) return persist()
        val params = mapOf(APIUtils.SR_NAME_KEY to name, APIUtils.MAKE_FAVORITE_KEY to favorite.toString())
        retrofit.create(RedditAPI::class.java).favoriteThing(APIUtils.getOAuthHeader(token), params)
            .enqueueSuccess(listener::failed) { persist() }
    }
}
