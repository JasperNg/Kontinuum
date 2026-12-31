package ml.docilealligator.infinityforreddit.services

import android.app.Notification
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.PersistableBundle
import android.widget.Toast
import androidx.annotation.WorkerThread
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bumptech.glide.Glide
import java.io.File
import java.io.IOException
import java.util.Random
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.SubmitCrosspostEvent
import ml.docilealligator.infinityforreddit.events.SubmitGalleryPostEvent
import ml.docilealligator.infinityforreddit.events.SubmitImagePostEvent
import ml.docilealligator.infinityforreddit.events.SubmitPollPostEvent
import ml.docilealligator.infinityforreddit.events.SubmitTextOrLinkPostEvent
import ml.docilealligator.infinityforreddit.events.SubmitVideoOrGifPostEvent
import ml.docilealligator.infinityforreddit.markdown.RichTextJSONConverter
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.network.AnyAccountAccessTokenAuthenticator
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.SubmitPost
import ml.docilealligator.infinityforreddit.post.SubmittedPostMedia
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.NotificationUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import okhttp3.ConnectionPool
import org.greenrobot.eventbus.EventBus
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

class SubmitPostService : JobService() {
    private val jobs = ServiceJobs(this)
    @field:Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @field:Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @field:Inject @field:Named("upload_media") lateinit var mUploadMediaRetrofit: Retrofit
    @field:Inject @field:Named("upload_video") lateinit var mUploadVideoRetrofit: Retrofit
    @field:Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @field:Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var mExecutor: Executor
    private lateinit var handler: Handler

    override fun onStartJob(params: JobParameters): Boolean {
        val serviceChannel =
            NotificationChannelCompat.Builder(
                    NotificationUtils.CHANNEL_SUBMIT_POST,
                    NotificationManagerCompat.IMPORTANCE_LOW,
                )
                .setName(NotificationUtils.CHANNEL_SUBMIT_POST)
                .build()

        val manager = NotificationManagerCompat.from(this)
        manager.createNotificationChannel(serviceChannel)

        val randomNotificationIdOffset = Random().nextInt(10000)
        val bundle = params.extras
        val postType = bundle.getInt(EXTRA_POST_TYPE, EXTRA_POST_TEXT_OR_LINK)

        val titleRes =
            when (postType) {
                EXTRA_POST_TEXT_OR_LINK,
                EXTRA_POST_TYPE_CROSSPOST -> R.string.posting
                EXTRA_POST_TYPE_IMAGE -> R.string.posting_image
                EXTRA_POST_TYPE_VIDEO -> R.string.posting_video
                EXTRA_POST_TYPE_GALLERY -> R.string.posting_gallery
                EXTRA_POST_TYPE_POLL -> R.string.posting_poll
                else -> return false
            }
        val accountJson =
            bundle.getString(EXTRA_ACCOUNT)?.takeIf { it.isNotBlank() } ?: return false
        val mediaUri =
            bundle.getString(EXTRA_MEDIA_URI)?.takeIf { it.isNotBlank() }?.let(Uri::parse)
        if (
            (postType == EXTRA_POST_TYPE_IMAGE || postType == EXTRA_POST_TYPE_VIDEO) &&
                mediaUri == null
        )
            return false
        val galleryPayload = bundle.getString(EXTRA_REDDIT_GALLERY_PAYLOAD)
        if (postType == EXTRA_POST_TYPE_GALLERY && galleryPayload.isNullOrBlank()) return false
        val pollPayload = bundle.getString(EXTRA_POLL_PAYLOAD)
        if (postType == EXTRA_POST_TYPE_POLL && pollPayload.isNullOrBlank()) return false
        val notificationId =
            NotificationUtils.SUBMIT_POST_SERVICE_NOTIFICATION_ID + randomNotificationIdOffset
        val notification = createNotification(titleRes)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            setNotification(
                params,
                notificationId,
                notification,
                JOB_END_NOTIFICATION_POLICY_REMOVE,
            )
        } else {
            NotificationUtils.notifyIfPermitted(this, manager, notificationId, notification)
        }

        jobs.execute(params, notificationId, mExecutor) {
            val account: Account?
            val flair: Flair?
            try {
                account = Account.fromJson(accountJson)
                flair = bundle.getString(EXTRA_FLAIR)?.let { Flair.fromJson(it) }
            } catch (e: com.google.gson.JsonParseException) {
                stopJob(params, manager, randomNotificationIdOffset)
                return@execute
            }
            if (account == null) {
                stopJob(params, manager, randomNotificationIdOffset)
                return@execute
            }
            val subredditName = bundle.getString(EXTRA_SUBREDDIT_NAME)
            val title = bundle.getString(EXTRA_TITLE)
            val isSpoiler = bundle.getInt(EXTRA_IS_SPOILER, 0) == 1
            val isNSFW = bundle.getInt(EXTRA_IS_NSFW, 0) == 1
            val receivePostReplyNotifications =
                bundle.getInt(EXTRA_RECEIVE_POST_REPLY_NOTIFICATIONS, 1) == 1

            val newAuthenticatorOauthRetrofit =
                mOauthRetrofit
                    .newBuilder()
                    .client(
                        NetworkModule.clientBuilder()
                            .addInterceptor(jobs.trackCall(params))
                            .authenticator(
                                AnyAccountAccessTokenAuthenticator(
                                    APIUtils.getClientId(getApplicationContext()),
                                    mRetrofit,
                                    mRedditDataRoomDatabase,
                                    account,
                                    mCurrentAccountSharedPreferences,
                                )
                            )
                            .connectTimeout(30, TimeUnit.SECONDS)
                            .readTimeout(30, TimeUnit.SECONDS)
                            .writeTimeout(30, TimeUnit.SECONDS)
                            .connectionPool(ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
                            .build()
                    )
                    .build()

            if (postType == EXTRA_POST_TEXT_OR_LINK) {
                var content = bundle.getString(EXTRA_CONTENT).orEmpty()
                val isRichTextJSON = bundle.getInt(EXTRA_IS_RICHTEXT_JSON, 0) == 1
                val kind = bundle.getString(EXTRA_KIND)
                if (isRichTextJSON) {
                    try {
                        val uploadedImages =
                            bundle
                                .getString(EXTRA_UPLOADED_IMAGES)
                                ?.let { UploadedImage.fromListJson(it) }
                                .orEmpty()
                        content =
                            RichTextJSONConverter()
                                .constructRichTextJSON(
                                    this@SubmitPostService,
                                    content,
                                    uploadedImages,
                                )
                    } catch (e: Exception) {
                        if (e is java.util.concurrent.CancellationException) throw e
                        stopJob(params, manager, randomNotificationIdOffset)
                        handler.post {
                            EventBus.getDefault()
                                .post(
                                    SubmitTextOrLinkPostEvent(
                                        false,
                                        null,
                                        getString(R.string.convert_to_richtext_json_failed),
                                    )
                                )
                        }
                        return@execute
                    }
                }
                submitTextOrLinkPost(
                    params,
                    manager,
                    randomNotificationIdOffset,
                    newAuthenticatorOauthRetrofit,
                    account,
                    subredditName,
                    title,
                    content,
                    bundle.getString(EXTRA_URL),
                    flair,
                    isSpoiler,
                    isNSFW,
                    receivePostReplyNotifications,
                    isRichTextJSON,
                    kind,
                )
            } else if (postType == EXTRA_POST_TYPE_CROSSPOST) {
                submitCrosspost(
                    params,
                    manager,
                    randomNotificationIdOffset,
                    mExecutor,
                    handler,
                    newAuthenticatorOauthRetrofit,
                    account,
                    subredditName,
                    title,
                    bundle.getString(EXTRA_CONTENT).orEmpty(),
                    flair,
                    isSpoiler,
                    isNSFW,
                    receivePostReplyNotifications,
                )
            } else if (postType == EXTRA_POST_TYPE_IMAGE) {
                submitImagePost(
                    params,
                    manager,
                    randomNotificationIdOffset,
                    newAuthenticatorOauthRetrofit,
                    getContentResolver(),
                    account,
                    checkNotNull(mediaUri),
                    subredditName,
                    title,
                    bundle.getString(EXTRA_CONTENT).orEmpty(),
                    flair,
                    isSpoiler,
                    isNSFW,
                    receivePostReplyNotifications,
                )
            } else if (postType == EXTRA_POST_TYPE_VIDEO) {
                submitVideoPost(
                    params,
                    manager,
                    randomNotificationIdOffset,
                    newAuthenticatorOauthRetrofit,
                    account,
                    checkNotNull(mediaUri),
                    subredditName,
                    title,
                    bundle.getString(EXTRA_CONTENT).orEmpty(),
                    flair,
                    isSpoiler,
                    isNSFW,
                    receivePostReplyNotifications,
                )
            } else if (postType == EXTRA_POST_TYPE_GALLERY) {
                submitGalleryPost(
                    params,
                    manager,
                    randomNotificationIdOffset,
                    newAuthenticatorOauthRetrofit,
                    account,
                    checkNotNull(galleryPayload),
                )
            } else {
                submitPollPost(
                    params,
                    manager,
                    randomNotificationIdOffset,
                    newAuthenticatorOauthRetrofit,
                    account,
                    checkNotNull(pollPayload),
                )
            }
        }

        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        jobs.stop(params)
        return false
    }

    override fun onDestroy() {
        jobs.destroy()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onCreate() {
        super.onCreate()
        (application as Infinity).appComponent.inject(this)
        handler = Handler(mainLooper)
    }

    private fun createNotification(stringResId: Int): Notification {
        return NotificationCompat.Builder(this, NotificationUtils.CHANNEL_SUBMIT_POST)
            .setContentTitle(getString(stringResId))
            .setContentText(getString(R.string.please_wait))
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(mCustomThemeWrapper.colorPrimaryLightTheme)
            .build()
    }

    @WorkerThread
    private fun submitTextOrLinkPost(
        parameters: JobParameters,
        manager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
        newAuthenticatorOauthRetrofit: Retrofit,
        selectedAccount: Account,
        subredditName: String?,
        title: String?,
        content: String,
        url: String?,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
        isRichtextJSON: Boolean,
        kind: String?,
    ) {
        SubmitPost.submitTextOrLinkPost(
            mExecutor,
            handler,
            newAuthenticatorOauthRetrofit,
            selectedAccount.accessToken,
            subredditName,
            title,
            content,
            url,
            flair,
            isSpoiler,
            isNSFW,
            receivePostReplyNotifications,
            isRichtextJSON,
            kind,
            object : SubmitPost.SubmitPostListener {
                override fun submitSuccessful(post: Post?) {
                    if (!jobs.active(parameters)) return
                    handler.post {
                        EventBus.getDefault().post(SubmitTextOrLinkPostEvent(true, post, null))
                    }

                    stopJob(parameters, manager, randomNotificationIdOffset)
                }

                override fun submitFailed(errorMessage: String?) {
                    if (!jobs.active(parameters)) return
                    handler.post {
                        EventBus.getDefault()
                            .post(SubmitTextOrLinkPostEvent(false, null, errorMessage))
                    }

                    stopJob(parameters, manager, randomNotificationIdOffset)
                }
            },
        )
    }

    @WorkerThread
    private fun submitCrosspost(
        parameters: JobParameters,
        manager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
        executor: Executor,
        handler: Handler,
        newAuthenticatorOauthRetrofit: Retrofit,
        selectedAccount: Account,
        subredditName: String?,
        title: String?,
        content: String,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
    ) {
        SubmitPost.submitCrosspost(
            executor,
            handler,
            newAuthenticatorOauthRetrofit,
            selectedAccount.accessToken,
            subredditName,
            title,
            content,
            flair,
            isSpoiler,
            isNSFW,
            receivePostReplyNotifications,
            APIUtils.KIND_CROSSPOST,
            object : SubmitPost.SubmitPostListener {
                override fun submitSuccessful(post: Post?) {
                    if (!jobs.active(parameters)) return
                    handler.post {
                        EventBus.getDefault().post(SubmitCrosspostEvent(true, post, null))
                    }

                    stopJob(parameters, manager, randomNotificationIdOffset)
                }

                override fun submitFailed(errorMessage: String?) {
                    if (!jobs.active(parameters)) return
                    handler.post {
                        EventBus.getDefault().post(SubmitCrosspostEvent(false, null, errorMessage))
                    }

                    stopJob(parameters, manager, randomNotificationIdOffset)
                }
            },
        )
    }

    @WorkerThread
    private fun submitImagePost(
        parameters: JobParameters,
        manager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
        newAuthenticatorOauthRetrofit: Retrofit,
        contentResolver: ContentResolver,
        selectedAccount: Account,
        mediaUri: Uri,
        subredditName: String?,
        title: String?,
        content: String,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
    ) {
        SubmitPost.submitImagePost(
            mExecutor,
            handler,
            newAuthenticatorOauthRetrofit,
            jobs.tracked(parameters, mUploadMediaRetrofit),
            contentResolver,
            selectedAccount.accessToken,
            subredditName,
            title,
            content,
            mediaUri,
            flair,
            isSpoiler,
            isNSFW,
            receivePostReplyNotifications,
            object : SubmitPost.SubmitPostListener {
                override fun submitSuccessful(post: Post?) {
                    if (!jobs.active(parameters)) return
                    handler.post {
                        EventBus.getDefault().post(SubmitImagePostEvent(true, null))
                        Toast.makeText(
                                this@SubmitPostService,
                                R.string.image_is_processing,
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }

                    stopJob(parameters, manager, randomNotificationIdOffset)
                }

                override fun submitFailed(errorMessage: String?) {
                    if (!jobs.active(parameters)) return
                    handler.post {
                        EventBus.getDefault().post(SubmitImagePostEvent(false, errorMessage))
                    }

                    stopJob(parameters, manager, randomNotificationIdOffset)
                }
            },
        )
    }

    @WorkerThread
    private fun submitVideoPost(
        parameters: JobParameters,
        manager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
        newAuthenticatorOauthRetrofit: Retrofit,
        selectedAccount: Account,
        mediaUri: Uri,
        subredditName: String?,
        title: String?,
        content: String,
        flair: Flair?,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        receivePostReplyNotifications: Boolean,
    ) {
        fun fail(processing: Boolean, message: String? = null) {
            if (!jobs.active(parameters)) return
            handler.post { EventBus.getDefault().post(SubmitVideoOrGifPostEvent(false, processing, message)) }
            stopJob(parameters, manager, randomNotificationIdOffset)
        }

        var scratch: File? = null
        try {
            val videoMimeType = contentResolver.getType(mediaUri) ?: return fail(true)
            val cacheDir = Utils.getCacheDir(this) ?: return fail(
                false, getString(R.string.submit_video_or_gif_post_failed_cannot_get_cache_directory),
            )
            val suffix = if (videoMimeType.contains("gif")) ".gif" else ".mp4"
            val video = File.createTempFile("submit-", suffix, cacheDir)
            scratch = video
            contentResolver.openInputStream(mediaUri).use { input ->
                if (input == null) {
                    return fail(false, getString(R.string.submit_video_or_gif_post_failed_cannot_access_file))
                }
                video.outputStream().use { output -> input.copyTo(output) }
            }
            if (!jobs.active(parameters)) return

            val requests = Glide.with(applicationContext)
            val target = requests.asBitmap().load(mediaUri).submit()
            try {
                val resource = target.get()
                if (!jobs.active(parameters)) return
                SubmitPost.submitVideoPost(
                    mExecutor,
                    handler,
                    newAuthenticatorOauthRetrofit,
                    jobs.tracked(parameters, mUploadMediaRetrofit),
                    jobs.tracked(parameters, mUploadVideoRetrofit),
                    selectedAccount.accessToken,
                    subredditName,
                    title,
                    content,
                    video,
                    videoMimeType,
                    resource,
                    flair,
                    isSpoiler,
                    isNSFW,
                    receivePostReplyNotifications,
                    object : SubmitPost.SubmitPostListener {
                        override fun submitSuccessful(post: Post?) {
                            if (!jobs.active(parameters)) return
                            handler.post {
                                EventBus.getDefault()
                                    .post(SubmitVideoOrGifPostEvent(true, false, null))

                                if (videoMimeType.contains("gif")) {
                                    Toast.makeText(
                                            this@SubmitPostService,
                                            R.string.gif_is_processing,
                                            Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                } else {
                                    Toast.makeText(
                                            this@SubmitPostService,
                                            R.string.video_is_processing,
                                            Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                }
                            }

                            stopJob(parameters, manager, randomNotificationIdOffset)
                        }

                        override fun submitFailed(errorMessage: String?) {
                            if (!jobs.active(parameters)) return
                            handler.post {
                                EventBus.getDefault()
                                    .post(SubmitVideoOrGifPostEvent(false, false, errorMessage))
                            }

                            stopJob(parameters, manager, randomNotificationIdOffset)
                        }
                    },
                )
            } finally {
                // submitVideoPost consumes the file and poster synchronously.
                requests.clear(target)
            }
        } catch (e: SecurityException) {
            fail(false, getString(R.string.submit_video_or_gif_post_failed_cannot_access_file))
        } catch (e: IOException) {
            fail(true)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            fail(true)
        } catch (e: ExecutionException) {
            fail(true)
        } finally {
            scratch?.delete()
        }
    }

    @WorkerThread
    private fun submitGalleryPost(
        parameters: JobParameters,
        manager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
        newAuthenticatorOauthRetrofit: Retrofit,
        selectedAccount: Account,
        payload: String,
    ) {
        try {
            val response =
                newAuthenticatorOauthRetrofit
                    .create(RedditAPI::class.java)
                    .submitGalleryPost(
                        APIUtils.getOAuthHeader(selectedAccount.accessToken),
                        payload,
                    )
                    .execute()
            response.errorBody()?.close()
            if (!jobs.active(parameters)) return
            val responseBody = response.body()
            // A successful-but-empty body reached new JSONObject(null), which throws NPE rather
            // than JSONException and so escaped the catch below instead of reporting the failure.
            if (response.isSuccessful && responseBody != null) {
                val responseObject = JSONObject(responseBody).getJSONObject(JSONUtils.JSON_KEY)
                if (responseObject.getJSONArray(JSONUtils.ERRORS_KEY).length() != 0) {
                    val error =
                        responseObject
                            .getJSONArray(JSONUtils.ERRORS_KEY)
                            .getJSONArray(
                                responseObject.getJSONArray(JSONUtils.ERRORS_KEY).length() - 1
                            )
                    if (error.length() != 0) {
                        var errorMessage: String

                        if (error.length() >= 2) {
                            errorMessage = error.getString(1)
                        } else {
                            errorMessage = error.getString(0)
                        }

                        handler.post {
                            EventBus.getDefault()
                                .post(SubmitGalleryPostEvent(false, null, errorMessage))
                        }
                    } else {
                        handler.post {
                            EventBus.getDefault().post(SubmitGalleryPostEvent(false, null, null))
                        }
                    }
                } else {
                    val data = responseObject.getJSONObject(JSONUtils.DATA_KEY)
                    val postUrl = data.getString(JSONUtils.URL_KEY)
                    // The post is opened as soon as this reports success; give Reddit the moment it
                    // needs to process the images first, or the post opens as text.
                    val postId = data.optString(JSONUtils.ID_KEY)
                    if (!postId.isEmpty()) {
                        SubmittedPostMedia.awaitProcessed(
                            newAuthenticatorOauthRetrofit.create(RedditAPIKt::class.java),
                            APIUtils.getOAuthHeader(selectedAccount.accessToken),
                            (if (postId.startsWith("t3_")) postId.substring(3) else postId),
                        )
                    }
                    handler.post {
                        EventBus.getDefault().post(SubmitGalleryPostEvent(true, postUrl, null))
                    }
                }
            } else {
                handler.post {
                    EventBus.getDefault()
                        .post(SubmitGalleryPostEvent(false, null, response.message()))
                }
            }
        } catch (e: IOException) {
            if (!jobs.active(parameters)) return
            handler.post {
                EventBus.getDefault().post(SubmitGalleryPostEvent(false, null, e.message))
            }
        } catch (e: JSONException) {
            handler.post {
                EventBus.getDefault().post(SubmitGalleryPostEvent(false, null, e.message))
            }
        } finally {
            stopJob(parameters, manager, randomNotificationIdOffset)
        }
    }

    @WorkerThread
    private fun submitPollPost(
        parameters: JobParameters,
        manager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
        newAuthenticatorOauthRetrofit: Retrofit,
        selectedAccount: Account,
        payload: String,
    ) {
        try {
            val response =
                newAuthenticatorOauthRetrofit
                    .create(RedditAPI::class.java)
                    .submitPollPost(APIUtils.getOAuthHeader(selectedAccount.accessToken), payload)
                    .execute()
            response.errorBody()?.close()
            if (!jobs.active(parameters)) return
            val responseBody = response.body()
            // A successful-but-empty body reached new JSONObject(null), which throws NPE rather
            // than JSONException and so escaped the catch below instead of reporting the failure.
            if (response.isSuccessful && responseBody != null) {
                val responseObject = JSONObject(responseBody).getJSONObject(JSONUtils.JSON_KEY)
                if (responseObject.getJSONArray(JSONUtils.ERRORS_KEY).length() != 0) {
                    val error =
                        responseObject
                            .getJSONArray(JSONUtils.ERRORS_KEY)
                            .getJSONArray(
                                responseObject.getJSONArray(JSONUtils.ERRORS_KEY).length() - 1
                            )
                    if (error.length() != 0) {
                        var errorMessage: String

                        if (error.length() >= 2) {
                            errorMessage = error.getString(1)
                        } else {
                            errorMessage = error.getString(0)
                        }

                        handler.post {
                            EventBus.getDefault()
                                .post(SubmitPollPostEvent(false, null, errorMessage))
                        }
                    } else {
                        handler.post {
                            EventBus.getDefault().post(SubmitPollPostEvent(false, null, null))
                        }
                    }
                } else {
                    val postUrl =
                        responseObject
                            .getJSONObject(JSONUtils.DATA_KEY)
                            .getString(JSONUtils.URL_KEY)
                    handler.post {
                        EventBus.getDefault().post(SubmitPollPostEvent(true, postUrl, null))
                    }
                }
            } else {
                handler.post {
                    EventBus.getDefault().post(SubmitPollPostEvent(false, null, response.message()))
                }
            }
        } catch (e: IOException) {
            if (!jobs.active(parameters)) return
            handler.post { EventBus.getDefault().post(SubmitPollPostEvent(false, null, e.message)) }
        } catch (e: JSONException) {
            handler.post { EventBus.getDefault().post(SubmitPollPostEvent(false, null, e.message)) }
        } finally {
            stopJob(parameters, manager, randomNotificationIdOffset)
        }
    }

    private fun stopJob(
        parameters: JobParameters,
        notificationManager: NotificationManagerCompat,
        randomNotificationIdOffset: Int,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            notificationManager.cancel(
                NotificationUtils.SUBMIT_POST_SERVICE_NOTIFICATION_ID + randomNotificationIdOffset
            )
        }

        jobs.finish(parameters)
    }

    companion object {
        const val EXTRA_ACCOUNT = "EA"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_TITLE = "ET"
        const val EXTRA_CONTENT = "EC"
        const val EXTRA_IS_RICHTEXT_JSON = "EIRJ"
        const val EXTRA_UPLOADED_IMAGES = "EUI"
        const val EXTRA_URL = "EU"
        const val EXTRA_REDDIT_GALLERY_PAYLOAD = "ERGP"
        const val EXTRA_POLL_PAYLOAD = "EPP"
        const val EXTRA_KIND = "EK"
        const val EXTRA_FLAIR = "EF"
        const val EXTRA_IS_SPOILER = "EIS"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_RECEIVE_POST_REPLY_NOTIFICATIONS = "ERPRN"
        const val EXTRA_POST_TYPE = "EPT"
        const val EXTRA_MEDIA_URI = "EMU"
        const val EXTRA_POST_TEXT_OR_LINK = 0
        const val EXTRA_POST_TYPE_IMAGE = 1
        const val EXTRA_POST_TYPE_VIDEO = 2
        const val EXTRA_POST_TYPE_GALLERY = 3
        const val EXTRA_POST_TYPE_POLL = 4
        const val EXTRA_POST_TYPE_CROSSPOST = 5
        private val nextJobId = java.util.concurrent.atomic.AtomicInteger(1000)

        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            extras: PersistableBundle,
        ): JobInfo {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, SubmitPostService::class.java),
                    )
                    .setUserInitiated(true)
                    .setRequiredNetwork(NetworkRequest.Builder().clearCapabilities().build())
                    .setEstimatedNetworkBytes(0, contentEstimatedBytes + 500)
                    .setExtras(extras)
                    .build()
            } else {
                return JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, SubmitPostService::class.java),
                    )
                    .setOverrideDeadline(0)
                    .setExtras(extras)
                    .build()
            }
        }
    }
}
