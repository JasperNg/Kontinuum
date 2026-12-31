package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object FavoriteMultiReddit {
    interface FavoriteMultiRedditListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun favoriteMultiReddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String?,
        makeFavorite: Boolean,
        multiReddit: MultiReddit,
        listener: FavoriteMultiRedditListener,
    ) {
        val params = mapOf(
            APIUtils.MULTIPATH_KEY to multiReddit.path,
            APIUtils.MAKE_FAVORITE_KEY to makeFavorite.toString(),
            APIUtils.API_TYPE_KEY to APIUtils.API_TYPE_JSON,
        )
        oauthRetrofit.create(RedditAPI::class.java)
            .favoriteMultiReddit(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::failed) {
                multiReddit.isFavorite = makeFavorite
                InsertMultireddit.insertMultireddit(executor, handler, database, multiReddit, listener::success)
            }
    }
}
