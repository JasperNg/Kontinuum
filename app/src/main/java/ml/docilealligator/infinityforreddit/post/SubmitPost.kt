package ml.docilealligator.infinityforreddit.post

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import java.io.File
import java.io.IOException
import java.util.HashMap
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.MediaUploadException
import ml.docilealligator.infinityforreddit.utils.UploadImageUtils
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

object SubmitPost {
    @JvmStatic
    fun submitTextOrLinkPost(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        subredditName: String?,
        title: String?,
        content: String?,
        url: String?,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
        isRichTextJSON: Boolean,
        kind: String?,
        submitPostListener: SubmitPostListener,
    ) {
        submitPost(executor, handler, oauthRetrofit, accessToken, subredditName, title, content, url,
                flair, isSpoiler, isNSFW, receivePostReplyNotifications, isRichTextJSON, kind, null, submitPostListener)
    }

    @JvmStatic
    fun submitImagePost(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        uploadMediaRetrofit: Retrofit,
        contentResolver: ContentResolver,
        accessToken: String?,
        subredditName: String?,
        title: String?,
        content: String?,
        imageUri: Uri,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
        submitPostListener: SubmitPostListener,
    ) {
        try {
            val imageUrl = UploadImageUtils.uploadImage(oauthRetrofit, uploadMediaRetrofit,
                    contentResolver, accessToken, imageUri)
            submitPost(executor, handler, oauthRetrofit, accessToken,
                    subredditName, title, content, imageUrl, flair, isSpoiler, isNSFW,
                    receivePostReplyNotifications, false, APIUtils.KIND_IMAGE, null, submitPostListener)
        } catch (e: MediaUploadException) {
            // Only Reddit's own status line is fit to show; the rest of this exception is an English
            // log line, and the screen has a translated message for when it is handed nothing.
            e.printStackTrace()
            submitPostListener.submitFailed(e.serverStatus)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            e.printStackTrace()
            submitPostListener.submitFailed(e.message)
        }
    }

    @JvmStatic
    fun submitVideoPost(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        uploadMediaRetrofit: Retrofit,
        uploadVideoRetrofit: Retrofit,
        accessToken: String?,
        subredditName: String?,
        title: String?,
        content: String?,
        buffer: File,
        mimeType: String,
        posterBitmap: Bitmap,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
        submitPostListener: SubmitPostListener,
    ) {
        val api = oauthRetrofit.create(RedditAPI::class.java)

        val fileType = mimeType.substring(mimeType.indexOf("/") + 1)

        val uploadImageParams = HashMap<String, String>()
        uploadImageParams[APIUtils.FILEPATH_KEY] = "post_video." + fileType
        uploadImageParams[APIUtils.MIMETYPE_KEY] = mimeType

        val uploadImageCall = api.uploadImage(APIUtils.getOAuthHeader(accessToken), uploadImageParams)
        try {
            val uploadImageResponse = uploadImageCall.execute()
            if (uploadImageResponse.isSuccessful) {
                val nameValuePairsMap = UploadImageUtils.parseJSONResponseFromAWS(uploadImageResponse.body())

                val fileBody = buffer.asRequestBody("application/octet-stream".toMediaType())
                val fileToUpload = MultipartBody.Part.createFormData("file", "post_video." + fileType, fileBody)

                var uploadVideoToAWSApi: RedditAPI
                if (fileType.equals("gif")) {
                    uploadVideoToAWSApi = uploadMediaRetrofit.create(RedditAPI::class.java)
                } else {
                    uploadVideoToAWSApi = uploadVideoRetrofit.create(RedditAPI::class.java)
                }
                val uploadMediaToAWS = uploadVideoToAWSApi.uploadMediaToAWS(nameValuePairsMap, fileToUpload)
                val uploadMediaToAWSResponse = uploadMediaToAWS.execute()
                if (uploadMediaToAWSResponse.isSuccessful) {
                    val url = UploadImageUtils.parseImageFromXMLResponseFromAWS(uploadMediaToAWSResponse.body())
                    if (url == null) {
                        submitPostListener.submitFailed(null)
                        return
                    }
                    val posterUrl = UploadImageUtils.uploadVideoPosterImage(oauthRetrofit, uploadMediaRetrofit, accessToken, posterBitmap)
                    if (fileType.equals("gif")) {
                        submitPost(executor, handler, oauthRetrofit, accessToken,
                                subredditName, title, content, url, flair, isSpoiler, isNSFW,
                                receivePostReplyNotifications, false, APIUtils.KIND_VIDEOGIF, posterUrl,
                                submitPostListener)
                    } else {
                        submitPost(executor, handler, oauthRetrofit, accessToken,
                                subredditName, title, content, url, flair, isSpoiler, isNSFW,
                                receivePostReplyNotifications, false, APIUtils.KIND_VIDEO, posterUrl,
                                submitPostListener)
                    }
                } else {
                    submitPostListener.submitFailed(uploadMediaToAWSResponse.code().toString() + " " + uploadMediaToAWSResponse.message())
                }
            } else {
                submitPostListener.submitFailed(uploadImageResponse.code().toString() + " " + uploadImageResponse.message())
            }
        } catch (e: MediaUploadException) {
            // As in submitImagePost: the poster upload's own diagnostics are not for the screen.
            e.printStackTrace()
            submitPostListener.submitFailed(e.serverStatus)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            e.printStackTrace()
            submitPostListener.submitFailed(e.message)
        }
    }

    @JvmStatic
    fun submitCrosspost(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        subredditName: String?,
        title: String?,
        crosspostFullname: String,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
        kind: String,
        submitPostListener: SubmitPostListener,
    ) {
        submitPost(executor, handler, oauthRetrofit, accessToken, subredditName, title, crosspostFullname, null,
                flair, isSpoiler, isNSFW, receivePostReplyNotifications, false, kind, null, submitPostListener)
    }

    private fun submitPost(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        subredditName: String?,
        title: String?,
        content: String?,
        url: String?,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
        isRichTextJSON: Boolean,
        kind: String?,
        posterUrl: String?,
        submitPostListener: SubmitPostListener,
    ) {
        if (kind == null) {
            // Without a post kind the request can only be rejected by Reddit; fail fast instead
            // of sending a doomed submit.
            submitPostListener.submitFailed(null)
            return
        }

        val api = oauthRetrofit.create(RedditAPI::class.java)

        val params = HashMap<String, String>()
        params[APIUtils.API_TYPE_KEY] = APIUtils.API_TYPE_JSON
        subredditName?.let { params[APIUtils.SR_KEY] = it }
        title?.let { params[APIUtils.TITLE_KEY] = it }
        params[APIUtils.KIND_KEY] = kind
        when (kind) {
            APIUtils.KIND_SELF -> {
                if (isRichTextJSON) {
                    content?.let { params[APIUtils.RICHTEXT_JSON_KEY] = it }
                } else {
                    content?.let { params[APIUtils.TEXT_KEY] = it }
                }
            }
            APIUtils.KIND_LINK, APIUtils.KIND_IMAGE -> {
                content?.let { params[APIUtils.TEXT_KEY] = it }
                url?.let { params[APIUtils.URL_KEY] = it }
            }
            APIUtils.KIND_VIDEOGIF -> {
                content?.let { params[APIUtils.TEXT_KEY] = it }
                params[APIUtils.KIND_KEY] = APIUtils.KIND_IMAGE
                url?.let { params[APIUtils.URL_KEY] = it }
                posterUrl?.let { params[APIUtils.VIDEO_POSTER_URL_KEY] = it }
            }
            APIUtils.KIND_VIDEO -> {
                content?.let { params[APIUtils.TEXT_KEY] = it }
                url?.let { params[APIUtils.URL_KEY] = it }
                posterUrl?.let { params[APIUtils.VIDEO_POSTER_URL_KEY] = it }
            }
            APIUtils.KIND_CROSSPOST -> {
                content?.let { params[APIUtils.CROSSPOST_FULLNAME_KEY] = it }
            }
        }

        if (flair != null) {
            params[APIUtils.FLAIR_TEXT_KEY] = flair.text
            params[APIUtils.FLAIR_ID_KEY] = flair.id
        }
        params[APIUtils.SPOILER_KEY] = isSpoiler.toString()
        params[APIUtils.NSFW_KEY] = isNSFW.toString()
        params[APIUtils.SEND_REPLIES_KEY] = receivePostReplyNotifications.toString()

        val submitPostCall = api.submit(APIUtils.getOAuthHeader(accessToken), params)

        try {
            val response = submitPostCall.execute()
            if (response.isSuccessful) {
                getSubmittedPost(executor, handler, response.body(), kind, isRichTextJSON, oauthRetrofit,
                        accessToken, submitPostListener)
            } else {
                submitPostListener.submitFailed(response.message())
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            e.printStackTrace()
            submitPostListener.submitFailed(e.message)
        }
    }

    private @Throws(JSONException::class, IOException::class)
    fun getSubmittedPost(
        executor: Executor,
        handler: Handler,
        response: String?,
        kind: String?,
        isRichTextJSON: Boolean,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        submitPostListener: SubmitPostListener,
    ) {
        if (response == null) {
            submitPostListener.submitFailed(null)
            return
        }
        val responseObject = JSONObject(response).getJSONObject(JSONUtils.JSON_KEY)
        if (responseObject.getJSONArray(JSONUtils.ERRORS_KEY).length() != 0) {
            val error = responseObject.getJSONArray(JSONUtils.ERRORS_KEY).getJSONArray(responseObject.getJSONArray(JSONUtils.ERRORS_KEY).length() - 1)
            if (error.length() != 0) {
                var errorString: String
                if (error.length() >= 2) {
                    errorString = error.getString(1)
                } else {
                    errorString = error.getString(0)
                }
                submitPostListener.submitFailed(errorString)
            } else {
                submitPostListener.submitFailed(null)
            }

            return
        }

        if (!APIUtils.KIND_IMAGE.equals(kind) && !APIUtils.KIND_VIDEO.equals(kind) && !APIUtils.KIND_VIDEOGIF.equals(kind)) {
            val postId = responseObject.getJSONObject(JSONUtils.DATA_KEY).getString(JSONUtils.ID_KEY)

            val api = oauthRetrofit.create(RedditAPI::class.java)

            // A richtext body is how inline images are sent; read right away, each is still a
            // "Processing img" placeholder.
            if (isRichTextJSON) {
                SubmittedPostMedia.awaitProcessed(oauthRetrofit.create(RedditAPIKt::class.java),
                        APIUtils.getOAuthHeader(accessToken), if (postId.startsWith("t3_")) postId.substring(3) else postId)
            }

            val getPostCall = api.getPostOauth(postId, APIUtils.getOAuthHeader(accessToken))
            val getPostCallResponse = getPostCall.execute()
            if (getPostCallResponse.isSuccessful) {
                ParsePost.parsePost(executor, handler, getPostCallResponse.body(), object : ParsePost.ParsePostListener {
                    override fun onParsePostSuccess(post: Post) {
                        submitPostListener.submitSuccessful(post)
                    }

                    override fun onParsePostFail() {
                        submitPostListener.submitFailed(null)
                    }
                })
            } else {
                submitPostListener.submitFailed(getPostCallResponse.message())
            }
        } else {
            submitPostListener.submitSuccessful(null)
        }
    }

    interface SubmitPostListener {
        fun submitSuccessful(post: Post?)

        fun submitFailed(errorMessage: String?)
    }
}
