package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueResult
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object CreateMultiReddit {
    interface CreateMultiRedditListener {
        fun success()
        fun failed(errorType: Int)
    }

    @JvmStatic
    fun createMultiReddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String,
        multipath: String,
        model: String,
        listener: CreateMultiRedditListener,
    ) {
        val params = mapOf(APIUtils.MULTIPATH_KEY to multipath, APIUtils.MODEL_KEY to model)
        oauthRetrofit.create(RedditAPI::class.java).createMultiReddit(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueResult({ listener.failed(0) }) { response ->
                if (!response.isSuccessful) {
                    listener.failed(response.code())
                    return@enqueueResult
                }
                ParseMultiReddit.parseAndSaveMultiReddit(executor, handler, response.body(), database,
                    object : ParseMultiReddit.ParseMultiRedditListener {
                        override fun success() = listener.success()
                        override fun failed() = listener.failed(1)
                    })
            }
    }

    @JvmStatic
    fun anonymousCreateMultiReddit(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase,
        multipath: String,
        name: String,
        description: String,
        subreddits: List<ExpandedSubredditInMultiReddit>,
        listener: CreateMultiRedditListener,
    ) {
        executor.deliver(handler, { listener.failed(0) }, { listener.success() }) {
            database.runInTransaction(Runnable {
                val dao = database.multiRedditDao()
                check(dao.getMultiReddit(multipath, Account.ANONYMOUS_ACCOUNT) == null)
                dao.insert(MultiReddit(
                    multipath, name, name, description, null, null, "private", Account.ANONYMOUS_ACCOUNT,
                    0, System.currentTimeMillis(), true, false, false,
                ))
                database.anonymousMultiredditSubredditDao().insertAll(subreddits.map {
                    AnonymousMultiredditSubreddit(multipath, it.name, it.iconUrl)
                })
            })
        }
    }
}
