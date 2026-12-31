package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object EditMultiReddit {
    interface EditMultiRedditListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun editMultiReddit(
        oauthRetrofit: Retrofit,
        accessToken: String,
        multipath: String,
        model: String,
        listener: EditMultiRedditListener,
    ) {
        val params = mapOf(APIUtils.MULTIPATH_KEY to multipath, APIUtils.MODEL_KEY to model)
        oauthRetrofit.create(RedditAPI::class.java)
            .updateMultiReddit(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::failed) { listener.success() }
    }

    @JvmStatic
    fun anonymousEditMultiReddit(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        multiReddit: MultiReddit,
        listener: EditMultiRedditListener,
    ) {
        executor.deliver(handler, { listener.failed() }, { listener.success() }) {
            // Replacing the parent cascades to its children, so restore membership in the same transaction.
            database.runInTransaction(Runnable {
                database.multiRedditDao().insert(multiReddit)
                multiReddit.subreddits?.let { items ->
                    database.anonymousMultiredditSubredditDao().insertAll(items.map {
                        AnonymousMultiredditSubreddit(multiReddit.path, it.name, it.iconUrl)
                    })
                }
            })
        }
    }
}
