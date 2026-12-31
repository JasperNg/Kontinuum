package ml.docilealligator.infinityforreddit.user

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueResult
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONObject
import retrofit2.Retrofit

object SelectUserFlair {
    interface SelectUserFlairListener {
        fun success()
        fun failed(errorMessage: String?)
    }

    @JvmStatic
    fun selectUserFlair(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        userFlair: UserFlair?,
        subredditName: String,
        accountName: String,
        listener: SelectUserFlairListener,
    ) {
        val params = mutableMapOf(APIUtils.API_TYPE_KEY to APIUtils.API_TYPE_JSON, APIUtils.NAME_KEY to accountName)
        if (userFlair != null) {
            params[APIUtils.FLAIR_TEMPLATE_ID_KEY] = userFlair.id
            params[APIUtils.TEXT_KEY] = userFlair.text
        }
        oauthRetrofit.create(RedditAPI::class.java).selectUserFlair(APIUtils.getOAuthHeader(accessToken), params, subredditName)
            .enqueueResult({ listener.failed(it.message) }) { response ->
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    listener.failed(response.message())
                    return@enqueueResult
                }
                executor.deliver(handler, { listener.failed(it.message) }, { message: String? ->
                    if (message == null) listener.success() else listener.failed(message)
                }) {
                    val errors = JSONObject(body).getJSONObject(JSONUtils.JSON_KEY).getJSONArray(JSONUtils.ERRORS_KEY)
                    val error = errors.optJSONArray(errors.length() - 1)
                    if (error == null || error.length() == 0) null
                    else Utils.capitalizeFirstLetter(error.getString(if (error.length() >= 2) 1 else 0))
                }
            }
    }
}
