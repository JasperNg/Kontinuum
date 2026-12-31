package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.DeleteMultiredditInDatabase
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object DeleteMultiReddit {
    interface DeleteMultiRedditListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun deleteMultiReddit(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        database: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        multipath: String,
        listener: DeleteMultiRedditListener,
    ) {
        oauthRetrofit.create(RedditAPI::class.java)
            .deleteMultiReddit(APIUtils.getOAuthHeader(accessToken), multipath)
            .enqueueSuccess(listener::failed) {
                DeleteMultiredditInDatabase.deleteMultiredditInDatabase(
                    executor, handler, database, accountName, multipath, listener::success,
                )
            }
    }
}
