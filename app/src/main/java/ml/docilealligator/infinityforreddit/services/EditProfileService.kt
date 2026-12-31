package ml.docilealligator.infinityforreddit.services

import android.app.Notification
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.PersistableBundle
import androidx.annotation.WorkerThread
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bumptech.glide.Glide
import java.io.IOException
import java.util.Random
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import jp.wasabeef.glide.transformations.CropTransformation
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.events.SubmitChangeAvatarEvent
import ml.docilealligator.infinityforreddit.events.SubmitChangeBannerEvent
import ml.docilealligator.infinityforreddit.events.SubmitSaveProfileEvent
import ml.docilealligator.infinityforreddit.utils.EditProfileUtils
import ml.docilealligator.infinityforreddit.utils.NotificationUtils
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class EditProfileService : JobService() {
    private val jobs = ServiceJobs(this)
    @field:Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @field:Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var mExecutor: Executor
    private lateinit var handler: Handler

    override fun onCreate() {
        super.onCreate()
        (application as Infinity).appComponent.inject(this)
        handler = Handler(mainLooper)
    }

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
        val accessToken = bundle.getString(EXTRA_ACCESS_TOKEN) ?: return false
        val accountName = bundle.getString(EXTRA_ACCOUNT_NAME) ?: return false
        val postType = bundle.getInt(EXTRA_POST_TYPE, EXTRA_POST_TYPE_UNKNOWN)
        val mediaUri =
            bundle.getString(EXTRA_MEDIA_URI)?.takeIf { it.isNotBlank() }?.let(Uri::parse)
        val titleRes =
            when (postType) {
                EXTRA_POST_TYPE_CHANGE_BANNER -> R.string.submit_change_banner
                EXTRA_POST_TYPE_CHANGE_AVATAR -> R.string.submit_change_avatar
                EXTRA_POST_TYPE_SAVE_EDIT_PROFILE -> R.string.submit_save_profile
                else -> return false
            }
        if (postType != EXTRA_POST_TYPE_SAVE_EDIT_PROFILE && mediaUri == null) return false
        val notificationId =
            NotificationUtils.EDIT_PROFILE_SERVICE_NOTIFICATION_ID + randomNotificationIdOffset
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
            when (postType) {
                EXTRA_POST_TYPE_CHANGE_BANNER ->
                    submitChangeBannerSync(params, accessToken, checkNotNull(mediaUri), accountName)
                EXTRA_POST_TYPE_CHANGE_AVATAR ->
                    submitChangeAvatarSync(params, accessToken, checkNotNull(mediaUri), accountName)
                EXTRA_POST_TYPE_SAVE_EDIT_PROFILE ->
                    submitSaveEditProfileSync(
                        params,
                        accessToken,
                        accountName,
                        bundle.getString(EXTRA_DISPLAY_NAME),
                        bundle.getString(EXTRA_ABOUT_YOU),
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

    @WorkerThread
    private fun submitChangeBannerSync(
        parameters: JobParameters,
        accessToken: String,
        mediaUri: Uri,
        accountName: String,
    ) {
        try {
            val width = getWidthBanner(mediaUri)
            val height = Math.round(width * 3 / 10f) // ratio 10:3
            val bannerCrop = CropTransformation(width, height, CropTransformation.CropType.CENTER)
            val requests = Glide.with(applicationContext)
            val target = requests.asBitmap()
                .skipMemoryCache(true)
                .load(mediaUri)
                .transform(bannerCrop)
                .submit()
            val potentialError = try {
                EditProfileUtils.uploadBannerSync(
                    jobs.tracked(parameters, mOauthRetrofit), accessToken, accountName, target.get(),
                )
            } finally {
                requests.clear(target)
            }
            if (!jobs.active(parameters)) return
            if (potentialError == null) {
                // Successful
                handler.post { EventBus.getDefault().post(SubmitChangeBannerEvent(true, "")) }
                jobs.finish(parameters, removeNotification = true)
            } else {
                handler.post {
                    EventBus.getDefault().post(SubmitChangeBannerEvent(false, potentialError))
                }
                jobs.finish(parameters, removeNotification = true)
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            if (!jobs.active(parameters)) return
            handler.post {
                EventBus.getDefault().post(SubmitChangeBannerEvent(false, e.localizedMessage))
            }
            jobs.finish(parameters, removeNotification = true)
        } catch (e: ExecutionException) {
            handler.post {
                EventBus.getDefault().post(SubmitChangeBannerEvent(false, e.localizedMessage))
            }
            jobs.finish(parameters, removeNotification = true)
        } catch (e: SecurityException) {
            handler.post { EventBus.getDefault().post(SubmitChangeBannerEvent(false, e.localizedMessage)) }
            jobs.finish(parameters, removeNotification = true)
        } catch (e: IOException) {
            handler.post {
                EventBus.getDefault().post(SubmitChangeBannerEvent(false, e.localizedMessage))
            }
            jobs.finish(parameters, removeNotification = true)
        }
    }

    @WorkerThread
    private fun submitChangeAvatarSync(
        parameters: JobParameters,
        accessToken: String,
        mediaUri: Uri,
        accountName: String,
    ) {
        try {
            val avatarCrop =
                CropTransformation(AVATAR_SIZE, AVATAR_SIZE, CropTransformation.CropType.CENTER)
            val requests = Glide.with(applicationContext)
            val target = requests.asBitmap()
                .skipMemoryCache(true)
                .load(mediaUri)
                .transform(avatarCrop)
                .submit()
            val potentialError = try {
                EditProfileUtils.uploadAvatarSync(
                    jobs.tracked(parameters, mOauthRetrofit), accessToken, accountName, target.get(),
                )
            } finally {
                requests.clear(target)
            }
            if (!jobs.active(parameters)) return
            if (potentialError == null) {
                // Successful
                handler.post { EventBus.getDefault().post(SubmitChangeAvatarEvent(true, "")) }
                jobs.finish(parameters, removeNotification = true)
            } else {
                handler.post {
                    EventBus.getDefault().post(SubmitChangeAvatarEvent(false, potentialError))
                }
                jobs.finish(parameters, removeNotification = true)
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            if (!jobs.active(parameters)) return
            handler.post {
                EventBus.getDefault().post(SubmitChangeAvatarEvent(false, e.localizedMessage))
            }
            jobs.finish(parameters, removeNotification = true)
        } catch (e: ExecutionException) {
            handler.post {
                EventBus.getDefault().post(SubmitChangeAvatarEvent(false, e.localizedMessage))
            }
            jobs.finish(parameters, removeNotification = true)
        }
    }

    @WorkerThread
    private fun submitSaveEditProfileSync(
        parameters: JobParameters,
        accessToken: String?,
        accountName: String,
        displayName: String?,
        publicDesc: String?,
    ) {
        val potentialError =
            EditProfileUtils.updateProfileSync(
                jobs.tracked(parameters, mOauthRetrofit),
                accessToken,
                accountName,
                displayName,
                publicDesc,
            )
        if (!jobs.active(parameters)) return
        if (potentialError == null) {
            // Successful
            handler.post { EventBus.getDefault().post(SubmitSaveProfileEvent(true, "")) }
            jobs.finish(parameters, removeNotification = true)
        } else {
            handler.post {
                EventBus.getDefault().post(SubmitSaveProfileEvent(false, potentialError))
            }
            jobs.finish(parameters, removeNotification = true)
        }
    }

    private fun createNotification(stringResId: Int): Notification {
        return NotificationCompat.Builder(this, NotificationUtils.CHANNEL_SUBMIT_POST)
            .setContentTitle(getString(stringResId))
            .setContentText(getString(R.string.please_wait))
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(mCustomThemeWrapper.colorPrimaryLightTheme)
            .build()
    }

    @Throws(IOException::class)
    private fun getWidthBanner(mediaUri: Uri): Int {
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        getContentResolver().openInputStream(mediaUri).use { inputStream ->
            if (inputStream == null) throw IOException("Cannot open banner")
            BitmapFactory.decodeStream(inputStream, null, options)
            return Math.max(Math.min(options.outWidth, MAX_BANNER_WIDTH), MIN_BANNER_WIDTH)
        }
    }

    companion object {
        const val EXTRA_ACCESS_TOKEN = "EAT"
        const val EXTRA_ACCOUNT_NAME = "EAN"
        const val EXTRA_DISPLAY_NAME = "EDN"
        const val EXTRA_ABOUT_YOU = "EAY"
        const val EXTRA_POST_TYPE = "EPT"
        const val EXTRA_MEDIA_URI = "EU"

        const val EXTRA_POST_TYPE_UNKNOWN = 0x500
        const val EXTRA_POST_TYPE_CHANGE_BANNER = 0x501
        const val EXTRA_POST_TYPE_CHANGE_AVATAR = 0x502
        const val EXTRA_POST_TYPE_SAVE_EDIT_PROFILE = 0x503

        private const val MAX_BANNER_WIDTH = 1280
        private const val MIN_BANNER_WIDTH = 640
        private const val AVATAR_SIZE = 256

        private val nextJobId = java.util.concurrent.atomic.AtomicInteger(10000)

        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            extras: PersistableBundle,
        ): JobInfo {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, EditProfileService::class.java),
                    )
                    .setUserInitiated(true)
                    .setRequiredNetwork(NetworkRequest.Builder().clearCapabilities().build())
                    .setEstimatedNetworkBytes(0, contentEstimatedBytes + 500)
                    .setExtras(extras)
                    .build()
            } else {
                return JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, EditProfileService::class.java),
                    )
                    .setOverrideDeadline(0)
                    .setExtras(extras)
                    .build()
            }
        }
    }
}
