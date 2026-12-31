package ml.docilealligator.infinityforreddit.utils

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ml.docilealligator.infinityforreddit.R

object NotificationUtils {
    const val CHANNEL_SUBMIT_POST = "Submit Post"
    const val CHANNEL_ID_NEW_MESSAGES = "new_messages"
    const val CHANNEL_NEW_MESSAGES = "New Messages"
    const val CHANNEL_ID_REMINDERS = "reminders"
    const val CHANNEL_REMINDERS = "Reminders"
    const val CHANNEL_ID_NEW_MOD_MAIL_MESSAGES = "new_mod_mail_messages"
    const val CHANNEL_NEW_MOD_MAIL_MESSAGES = "New Mod Mail Messages"
    const val CHANNEL_ID_DOWNLOAD_REDDIT_VIDEO = "download_reddit_video"
    const val CHANNEL_DOWNLOAD_REDDIT_VIDEO = "Download Reddit Video"
    const val CHANNEL_ID_DOWNLOAD_VIDEO = "download_video"
    const val CHANNEL_DOWNLOAD_VIDEO = "Download Video"
    const val CHANNEL_ID_DOWNLOAD_IMAGE = "download_image"
    const val CHANNEL_DOWNLOAD_IMAGE = "Download Image"
    const val CHANNEL_ID_DOWNLOAD_GIF = "download_gif"
    const val CHANNEL_DOWNLOAD_GIF = "Download Gif"
    const val CHANNEL_ID_MATERIAL_YOU = "material_you"
    const val CHANNEL_MATERIAL_YOU = "Material You"
    const val SUBMIT_POST_SERVICE_NOTIFICATION_ID = 10000
    const val DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID = 20000
    const val DOWNLOAD_VIDEO_NOTIFICATION_ID = 30000
    const val DOWNLOAD_IMAGE_NOTIFICATION_ID = 40000
    const val DOWNLOAD_GIF_NOTIFICATION_ID = 50000
    const val MATERIAL_YOU_NOTIFICATION_ID = 60000
    const val EDIT_PROFILE_SERVICE_NOTIFICATION_ID = 70000
    const val REMINDER_NOTIFICATION_ID = 80000

    private const val SUMMARY_BASE_ID_UNREAD_MESSAGE = 0
    private const val SUMMARY_BASE_ID_UNREAD_MODMAIL = 2
    private const val NOTIFICATION_BASE_ID_UNREAD_MESSAGE = 4
    private const val NOTIFICATION_BASE_ID_UNREAD_MODMAIL = 6

    private const val GROUP_USER_BASE = "ml.docilealligator.infinityforreddit."
    const val GROUP_REMINDER = "ml.docilealligator.infinityforreddit.reminder@group"

    @JvmStatic
    fun buildNotification(
        notificationManager: NotificationManagerCompat,
        context: Context,
        title: String,
        content: String,
        summary: String,
        channelId: String,
        channelName: String,
        group: String,
        color: Int,
    ): NotificationCompat.Builder {
        val channel =
            NotificationChannelCompat.Builder(
                    channelId,
                    NotificationManagerCompat.IMPORTANCE_DEFAULT,
                )
                .setName(channelName)
                .build()
        notificationManager.createNotificationChannel(channel)

        return NotificationCompat.Builder(context.applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(color)
            .setStyle(NotificationCompat.BigTextStyle().setSummaryText(summary).bigText(content))
            .setGroup(group)
            .setAutoCancel(true)
    }

    @JvmStatic
    fun buildSummaryNotification(
        context: Context,
        notificationManager: NotificationManagerCompat,
        title: String,
        content: String,
        channelId: String,
        channelName: String,
        group: String,
        color: Int,
    ): NotificationCompat.Builder {
        val channel =
            NotificationChannelCompat.Builder(
                    channelId,
                    NotificationManagerCompat.IMPORTANCE_DEFAULT,
                )
                .setName(channelName)
                .build()
        notificationManager.createNotificationChannel(channel)

        return NotificationCompat.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(color)
            .setGroup(group)
            .setGroupSummary(true)
            .setAutoCancel(true)
    }

    @JvmStatic
    fun getNotificationManager(context: Context): NotificationManagerCompat =
        NotificationManagerCompat.from(context)

    @JvmStatic fun getAccountGroupName(accountName: String): String = GROUP_USER_BASE + accountName

    @JvmStatic
    fun getSummaryIdUnreadMessage(accountIndex: Int): Int =
        SUMMARY_BASE_ID_UNREAD_MESSAGE * 1000 + accountIndex * 100

    @JvmStatic
    fun getSummaryIdUnreadModMail(accountIndex: Int): Int =
        SUMMARY_BASE_ID_UNREAD_MODMAIL * 1000 + accountIndex * 100

    @JvmStatic
    fun getNotificationIdUnreadMessage(accountIndex: Int, messageIndex: Int): Int =
        NOTIFICATION_BASE_ID_UNREAD_MESSAGE * 1000 + accountIndex * 100 + messageIndex

    @JvmStatic
    fun getNotificationIdUnreadModMail(accountIndex: Int, messageIndex: Int): Int =
        NOTIFICATION_BASE_ID_UNREAD_MODMAIL * 1000 + accountIndex * 100 + messageIndex

    /**
     * Posts a notification only when the app is actually allowed to. With POST_NOTIFICATIONS denied
     * the system drops the notification anyway; doing the check here makes that explicit and gives
     * lint's MissingPermission a guard in the same method as the notify() call, instead of one
     * suppression per caller.
     *
     * The SDK_INT half of the condition is load-bearing: POST_NOTIFICATIONS does not exist before
     * API 33, where checkSelfPermission reports it denied, so testing the permission
     * unconditionally would silence every service notification on Android 12 and below.
     */
    @JvmStatic
    fun notifyIfPermitted(
        context: Context,
        manager: NotificationManagerCompat,
        id: Int,
        notification: Notification,
    ) {
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
        ) {
            manager.notify(id, notification)
        }
    }
}
