package ml.docilealligator.infinityforreddit.utils

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.StringReader
import java.util.HashMap
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory
import retrofit2.Response
import retrofit2.Retrofit

object UploadImageUtils {
    @JvmStatic
    @Throws(IOException::class, JSONException::class, XmlPullParserException::class)
    fun uploadVideoPosterImage(
        oauthRetrofit: Retrofit,
        uploadMediaRetrofit: Retrofit,
        accessToken: String?,
        image: Bitmap,
    ): String {
        val api = oauthRetrofit.create(RedditAPI::class.java)

        val uploadImageCall =
            api.uploadImage(APIUtils.getOAuthHeader(accessToken), imageLeaseParams("image/jpeg"))
        val uploadImageResponse = uploadImageCall.execute()
        if (uploadImageResponse.isSuccessful) {
            val nameValuePairsMap = parseJSONResponseFromAWS(uploadImageResponse.body())

            val stream = ByteArrayOutputStream()
            image.compress(Bitmap.CompressFormat.JPEG, 100, stream)
            val byteArray = stream.toByteArray()

            val fileBody = byteArray.toRequestBody("application/octet-stream".toMediaType())
            val fileToUpload = MultipartBody.Part.createFormData("file", "post_image.jpg", fileBody)

            val uploadMediaToAWSApi = uploadMediaRetrofit.create(RedditAPI::class.java)
            val uploadMediaToAWS =
                uploadMediaToAWSApi.uploadMediaToAWS(nameValuePairsMap, fileToUpload)
            val uploadMediaToAWSResponse = uploadMediaToAWS.execute()
            if (!uploadMediaToAWSResponse.isSuccessful) {
                throw uploadFailed(uploadMediaToAWSResponse)
            }
            return requireParsed(
                parseImageFromXMLResponseFromAWS(uploadMediaToAWSResponse.body(), false)
            )
        } else {
            throw uploadFailed(uploadImageResponse)
        }
    }

    @JvmStatic
    @Throws(IOException::class, JSONException::class, XmlPullParserException::class)
    fun uploadImage(
        oauthRetrofit: Retrofit,
        uploadMediaRetrofit: Retrofit,
        contentResolver: ContentResolver,
        accessToken: String?,
        imageUri: Uri,
    ): String =
        uploadImage(
            oauthRetrofit,
            uploadMediaRetrofit,
            contentResolver,
            accessToken,
            imageUri,
            false,
        )

    /**
     * Uploads an image to Reddit's media bucket.
     *
     * @param getImageKey return the uploaded object's S3 key rather than its URL. The key is the
     *   media id a gallery item and an inline richtext image name; the URL is what an image post
     *   submits.
     */
    @JvmStatic
    @Throws(IOException::class, JSONException::class, XmlPullParserException::class)
    fun uploadImage(
        oauthRetrofit: Retrofit,
        uploadMediaRetrofit: Retrofit,
        contentResolver: ContentResolver,
        accessToken: String?,
        imageUri: Uri,
        getImageKey: Boolean,
    ): String {
        val buf =
            contentResolver.openInputStream(imageUri).use { inputStream ->
                if (inputStream == null) {
                    // Every other failure here throws; returning a sentinel would be handed on as
                    // the uploaded image's address and submitted as the post's URL.
                    throw MediaUploadException("Cannot open the image to upload")
                }
                inputStream.readBytes()
            }

        // The lease's mimetype, the uploaded part's name and the bytes all describe the same
        // format.
        val mimeType = resolveImageMimeType(contentResolver.getType(imageUri), buf)
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        val fileName = "post_image." + ((if (extension == null) "jpg" else extension))

        val api = oauthRetrofit.create(RedditAPI::class.java)

        val uploadImageCall =
            api.uploadImage(APIUtils.getOAuthHeader(accessToken), imageLeaseParams(mimeType))
        val uploadImageResponse = uploadImageCall.execute()
        if (!uploadImageResponse.isSuccessful) {
            throw uploadFailed(uploadImageResponse)
        }
        val nameValuePairsMap = parseJSONResponseFromAWS(uploadImageResponse.body())
        val fileBody = buf.toRequestBody("application/octet-stream".toMediaType())
        val fileToUpload = MultipartBody.Part.createFormData("file", fileName, fileBody)

        val uploadMediaToAWSApi = uploadMediaRetrofit.create(RedditAPI::class.java)
        val uploadMediaToAWS = uploadMediaToAWSApi.uploadMediaToAWS(nameValuePairsMap, fileToUpload)
        val uploadMediaToAWSResponse = uploadMediaToAWS.execute()
        if (!uploadMediaToAWSResponse.isSuccessful) {
            throw uploadFailed(uploadMediaToAWSResponse)
        }
        return requireParsed(
            parseImageFromXMLResponseFromAWS(uploadMediaToAWSResponse.body(), getImageKey)
        )
    }

    /**
     * The form for `/api/media/asset.json`: the mimetype, and deliberately no filepath.
     *
     * With a filepath, Reddit answers with an `args`/ `asset` lease and records the upload as an
     * asset that its listing JSON then reports as `"status": "failed"` once it is in a gallery or a
     * body -- the gallery shows as a text post and the body says "Processing img" on old.reddit and
     * in every API client, though reddit.com shows the images. Without one, Reddit answers with a
     * bare `action`/ `fields` upload form whose S3 key is a media id that processes normally:
     * galleries, inline images and image posts all come out valid.
     */
    @JvmStatic
    private fun imageLeaseParams(mimeType: String): Map<String, String> {
        val params = HashMap<String, String>()
        params[APIUtils.MIMETYPE_KEY] = mimeType
        return params
    }

    /**
     * The image's real format, read from its header, so a provider that mislabels the file (or,
     * like a cropping app's cache provider, reports no type at all) cannot lease it under the wrong
     * one. Falls back to the provider's type for anything BitmapFactory cannot identify, and to
     * JPEG when there is neither -- a null mimetype would make Retrofit reject the lease request
     * outright.
     */
    @JvmStatic
    fun resolveImageMimeType(providerMimeType: String?, image: ByteArray): String {
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(image, 0, image.size, options)
        if (options.outMimeType != null) {
            return options.outMimeType
        }
        return (if (providerMimeType == null) "image/jpeg" else providerMimeType)
    }

    /**
     * The upload succeeded but its XML reply held no Location (or Key) element, so there is no URL
     * to post. Nothing downstream can do anything with that but fail.
     */
    @Throws(MediaUploadException::class)
    @JvmStatic
    private fun requireParsed(parsed: String?): String {
        if (parsed.isNullOrBlank()) {
            throw MediaUploadException(
                "Could not read the uploaded media's address from Reddit's reply"
            )
        }
        return parsed
    }

    /**
     * Turns a failed upload response into the one failure signal, keeping the status for the user.
     */
    @JvmStatic
    private fun uploadFailed(response: Response<String>): MediaUploadException =
        MediaUploadException.refused(response.code(), response.message())

    @JvmStatic
    @Throws(XmlPullParserException::class, IOException::class)
    fun parseImageFromXMLResponseFromAWS(response: String?): String? {
        // Get Image URL
        return parseImageFromXMLResponseFromAWS(response, false)
    }

    @JvmStatic
    @Throws(XmlPullParserException::class, IOException::class)
    fun parseImageFromXMLResponseFromAWS(response: String?, getImageKey: Boolean): String? {
        if (response.isNullOrBlank()) {
            return null
        }
        val xmlPullParser = XmlPullParserFactory.newInstance().newPullParser()
        xmlPullParser.setInput(StringReader(response))

        var isKeyTag = false
        var eventType = xmlPullParser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                if (
                    (xmlPullParser.name.equals("Key") && getImageKey) ||
                        (xmlPullParser.name.equals("Location") && !getImageKey)
                ) {
                    isKeyTag = true
                }
            } else if (eventType == XmlPullParser.TEXT) {
                if (isKeyTag) {
                    return xmlPullParser.text
                }
            }
            eventType = xmlPullParser.next()
        }

        return null
    }

    @JvmStatic
    @Throws(JSONException::class)
    fun parseJSONResponseFromAWS(response: String?): Map<String, RequestBody> {
        if (response.isNullOrBlank()) {
            // This parses Reddit's /api/media/asset.json reply (the presigned S3 upload form),
            // not the S3 upload itself despite the method name.
            throw JSONException("Empty response from Reddit's media asset request")
        }
        val responseObject = JSONObject(response)
        // The upload form arrives wrapped in `args` (a lease that names a filepath, as a video
        // upload's does) or bare (an image lease; see imageLeaseParams).
        val uploadForm =
            (if (responseObject.has(JSONUtils.ARGS_KEY))
                responseObject.getJSONObject(JSONUtils.ARGS_KEY)
            else responseObject)
        val nameValuePairs = uploadForm.getJSONArray(JSONUtils.FIELDS_KEY)

        val nameValuePairsMap = HashMap<String, RequestBody>()
        for (i in 0 until nameValuePairs.length()) {
            nameValuePairsMap.put(
                nameValuePairs.getJSONObject(i).getString(JSONUtils.NAME_KEY),
                APIUtils.getRequestBody(
                    nameValuePairs.getJSONObject(i).getString(JSONUtils.VALUE_KEY)
                ),
            )
        }

        return nameValuePairsMap
    }
}
