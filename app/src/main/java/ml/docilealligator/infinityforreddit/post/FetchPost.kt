package ml.docilealligator.infinityforreddit.post

import android.os.Handler
import androidx.annotation.WorkerThread
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.TaskRunner
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.asynctasks.successBody
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.awaitResponse

object FetchPost {
    @JvmStatic
    fun fetchPost(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        id: String,
        accessToken: String?,
        accountName: String,
        fetchPostListener: FetchPostListener,
    ) {
        TaskRunner.launch(executor, handler, work = {
            requestOrNull {
                val response = postCall(retrofit, id, accessToken, accountName).awaitResponse()
                ParsePost.parsePostSync(response.successBody())
            }
        }) { post ->
            if (post == null) fetchPostListener.fetchPostFailed() else fetchPostListener.fetchPostSuccess(post)
        }
    }

    private fun postCall(retrofit: Retrofit, id: String, accessToken: String?, accountName: String): Call<String> {
        val api = retrofit.create(RedditAPI::class.java)
        return if (accountName == Account.ANONYMOUS_ACCOUNT) {
            api.getPost(id)
        } else {
            api.getPostOauth(id, APIUtils.getOAuthHeader(accessToken))
        }
    }

    @WorkerThread
    @JvmStatic
    fun fetchPostSync(retrofit: Retrofit, id: String, accessToken: String?, accountName: String): Post? =
        requestOrNull {
            ParsePost.parsePostSync(postCall(retrofit, id, accessToken, accountName).execute().successBody())
        }

    interface FetchPostListener {
        fun fetchPostSuccess(post: Post)

        fun fetchPostFailed()
    }
}
