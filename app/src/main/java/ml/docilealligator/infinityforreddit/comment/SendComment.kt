package ml.docilealligator.infinityforreddit.comment

import android.content.Context
import android.os.Handler
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.markdown.RichTextJSONConverter
import ml.docilealligator.infinityforreddit.thing.GiphyGif
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.thing.enqueueResult
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object SendComment {
    interface SendCommentListener {
        fun sendCommentSuccess(comment: Comment)
        fun sendCommentFailed(errorMessage: String?)
    }

    @JvmStatic
    fun sendComment(
        context: Context,
        executor: Executor,
        handler: Handler,
        commentMarkdown: String,
        thingFullname: String,
        parentDepth: Int,
        uploadedImages: List<UploadedImage>,
        giphyGif: GiphyGif?,
        newAuthenticatorOauthRetrofit: Retrofit,
        account: Account,
        listener: SendCommentListener,
    ) {
        val app = context.applicationContext
        executor.execute {
            val params = mutableMapOf(
                APIUtils.API_TYPE_KEY to "json",
                APIUtils.RETURN_RTJSON_KEY to "true",
                APIUtils.THING_ID_KEY to thingFullname,
            )
            if (uploadedImages.isNotEmpty() || giphyGif != null) {
                try {
                    params[APIUtils.RICHTEXT_JSON_KEY] = RichTextJSONConverter().constructRichTextJSON(
                        app, commentMarkdown, uploadedImages, giphyGif,
                    )
                    params[APIUtils.TEXT_KEY] = ""
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handler.post { listener.sendCommentFailed(app.getString(R.string.convert_to_richtext_json_failed)) }
                    return@execute
                }
            } else {
                params[APIUtils.TEXT_KEY] = commentMarkdown
            }
            newAuthenticatorOauthRetrofit.create(RedditAPI::class.java)
                .sendCommentOrReplyToMessage(APIUtils.getOAuthHeader(account.accessToken), params)
                .enqueueResult({ listener.sendCommentFailed(it.message) }) { response ->
                    if (!response.isSuccessful) {
                        listener.sendCommentFailed(response.message())
                        return@enqueueResult
                    }
                    ParseComment.parseSentComment(executor, handler, response.body(), parentDepth,
                        object : ParseComment.ParseSentCommentListener {
                            override fun onParseSentCommentSuccess(comment: Comment) = listener.sendCommentSuccess(comment)
                            override fun onParseSentCommentFailed(errorMessage: String?) = listener.sendCommentFailed(errorMessage)
                        })
                }
        }
    }
}
