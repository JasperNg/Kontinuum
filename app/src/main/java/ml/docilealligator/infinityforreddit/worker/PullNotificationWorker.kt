package ml.docilealligator.infinityforreddit.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.InboxActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.message.FetchMessage
import ml.docilealligator.infinityforreddit.message.Message
import ml.docilealligator.infinityforreddit.message.ParseMessage
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.NotificationUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse
import retrofit2.create
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named

class PullNotificationWorker(
    context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {
    @Inject
    @field:Named("oauth_without_authenticator")
    lateinit var mOauthWithoutAuthenticatorRetrofit: Retrofit

    @Inject
    @field:Named("no_oauth")
    lateinit var mRetrofit: Retrofit

    @Inject
    lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase

    @Inject
    @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences

    @Inject
    lateinit var mCustomThemeWrapper: CustomThemeWrapper

    init {
        (context.applicationContext as Infinity).appComponent.inject(this)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val manager = NotificationUtils.getNotificationManager(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !manager.areNotificationsEnabled()) {
            return@withContext Result.success()
        }

        try {
            pullNotifications(manager)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Could not load notification settings or accounts", e)
            Result.retry()
        }
    }

    private suspend fun pullNotifications(manager: NotificationManagerCompat): Result {
        val accounts = mRedditDataRoomDatabase.accountDao().allAccounts
        val color = mCustomThemeWrapper.colorPrimaryLightTheme
        val timeKey = SharedPreferencesUtils.PULL_NOTIFICATION_TIME
        val fallbackTime = mSharedPreferences.getLong(timeKey, -1L)
        val api = mOauthWithoutAuthenticatorRetrofit.create<RedditAPI>()
        var anyAccountFailed = false

        for ((index, account) in accounts.withIndex()) {
            // Advance each successful account separately so retrying another one doesn't repeat
            // its notifications. Use the start time to include messages arriving during the fetch.
            val key = AccountScope.key(account.accountName, timeKey)
            val lastNotificationTime = mSharedPreferences.getLong(key, fallbackTime)
            val fetchTime = System.currentTimeMillis()
            try {
                val messages = fetchMessages(api, account)
                if (messages == null) {
                    anyAccountFailed = true
                    continue
                }
                sendMessageNotifications(messages, account.accountName, manager, lastNotificationTime, color, index)
                mSharedPreferences.edit { putLong(key, fetchTime) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not process unread messages", e)
                anyAccountFailed = true
            }
        }

        if (anyAccountFailed) return Result.retry()

        // Only used for an account that has no timestamp of its own yet.
        mSharedPreferences.edit { putLong(timeKey, System.currentTimeMillis()) }
        return Result.success()
    }

    private suspend fun fetchMessages(api: RedditAPI, account: Account): List<Message>? {
        repeat(2) { attempt ->
            val response = api.getMessages(
                APIUtils.getOAuthHeader(account.accessToken),
                FetchMessage.WHERE_UNREAD,
                null,
            ).awaitResponse()
            if (response.isSuccessful) {
                val body = response.body()?.takeIf { it.isNotBlank() } ?: return null
                val children = JSONObject(body).getJSONObject(JSONUtils.DATA_KEY)
                    .getJSONArray(JSONUtils.CHILDREN_KEY)
                return ParseMessage.parseMessages(
                    children,
                    applicationContext.resources.configuration.locales[0] ?: Locale.getDefault(),
                    FetchMessage.MESSAGE_TYPE_NOTIFICATION,
                ).takeUnless { children.length() > 0 && it.isEmpty() }
            }
            if (response.code() != 401 || attempt != 0) return null
            account.accessToken = refreshAccessToken(account) ?: return null
        }
        return null
    }

    private suspend fun refreshAccessToken(account: Account): String? {
        val refreshToken = account.refreshToken?.takeIf { it.isNotBlank() } ?: return null
        val params = mapOf(
            APIUtils.GRANT_TYPE_KEY to APIUtils.GRANT_TYPE_REFRESH_TOKEN,
            APIUtils.REFRESH_TOKEN_KEY to refreshToken,
        )
        val response = mRetrofit.create<RedditAPI>()
            .getAccessToken(APIUtils.getHttpBasicAuthHeader(applicationContext), params)
            .awaitResponse()
        if (!response.isSuccessful) return null

        val tokens = JSONObject(response.body() ?: return null)
        val accessToken = (tokens.opt(APIUtils.ACCESS_TOKEN_KEY) as? String)
            ?.takeIf { it.isNotBlank() } ?: return null
        val newRefreshToken = (tokens.opt(APIUtils.REFRESH_TOKEN_KEY) as? String)
            ?.takeIf { it.isNotBlank() }
        val dao = mRedditDataRoomDatabase.accountDao()
        if (newRefreshToken == null) {
            dao.updateAccessToken(account.accountName, accessToken)
        } else {
            dao.updateAccessTokenAndRefreshToken(account.accountName, accessToken, newRefreshToken)
        }

        val currentAccount = mCurrentAccountSharedPreferences.getString(
            SharedPreferencesUtils.ACCOUNT_NAME,
            Account.ANONYMOUS_ACCOUNT,
        )
        if (account.accountName == currentAccount) {
            mCurrentAccountSharedPreferences.edit { putString(SharedPreferencesUtils.ACCESS_TOKEN, accessToken) }
        }
        return accessToken
    }

    private fun sendMessageNotifications(
        messages: List<Message>,
        accountName: String,
        manager: NotificationManagerCompat,
        lastNotificationTime: Long,
        color: Int,
        accountIndex: Int,
    ) {
        if (messages.isEmpty()) return
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val group = NotificationUtils.getAccountGroupName(accountName)
        val inboxStyle = NotificationCompat.InboxStyle()
        var count = 0
        for (index in minOf(messages.size, 20) - 1 downTo 0) {
            val message = messages[index]
            if (message.timeUTC <= lastNotificationTime) continue

            count++
            inboxStyle.addLine("${message.author} ${message.body}")
            val id = NotificationUtils.getNotificationIdUnreadMessage(accountIndex, index)
            val isReply = message.kind == Message.TYPE_COMMENT || message.kind == Message.TYPE_LINK
            val title = if (isReply) {
                message.author
            } else {
                message.title?.takeIf { it.isNotEmpty() } ?: message.subject
            }
            val summary = when (message.kind) {
                Message.TYPE_COMMENT, Message.TYPE_LINK ->
                    Utils.capitalizeFirstLetter(message.subject) ?: message.subject
                Message.TYPE_ACCOUNT -> context.getString(R.string.notification_summary_account)
                Message.TYPE_MESSAGE -> context.getString(R.string.notification_summary_message)
                Message.TYPE_SUBREDDIT -> context.getString(R.string.notification_summary_subreddit)
                else -> context.getString(R.string.notification_summary_award)
            }
            val intent = if (isReply) {
                Intent(context, LinkResolverActivity::class.java)
                    .setData(message.context.toUri())
                    .putExtra(LinkResolverActivity.EXTRA_NEW_ACCOUNT_NAME, accountName)
                    .putExtra(LinkResolverActivity.EXTRA_MESSAGE_FULLNAME, message.fullname)
            } else {
                inboxIntent(accountName).apply {
                    if (message.kind == Message.TYPE_MESSAGE) putExtra(InboxActivity.EXTRA_VIEW_MESSAGE, true)
                }
            }
            val notification = NotificationUtils.buildNotification(
                manager, context, title, message.body, summary,
                NotificationUtils.CHANNEL_ID_NEW_MESSAGES, NotificationUtils.CHANNEL_NEW_MESSAGES,
                group, color,
            ).setContentIntent(PendingIntent.getActivity(context, id, intent, INTENT_FLAGS)).build()

            // The same index can point to a different message on the next poll.
            manager.notify(message.fullname, id, notification)
        }

        if (count == 0) return
        val text = context.getString(R.string.notification_new_messages, count)
        val summaryId = NotificationUtils.getSummaryIdUnreadMessage(accountIndex)
        val summary = NotificationUtils.buildSummaryNotification(
            context, manager, accountName, text,
            NotificationUtils.CHANNEL_ID_NEW_MESSAGES, NotificationUtils.CHANNEL_NEW_MESSAGES,
            group, color,
        ).setStyle(inboxStyle.setBigContentTitle(text).setSummaryText(accountName))
            .setContentIntent(PendingIntent.getActivity(context, summaryId, inboxIntent(accountName), INTENT_FLAGS))
            .build()
        manager.notify(summaryId, summary)
    }

    private fun inboxIntent(accountName: String) = Intent(applicationContext, InboxActivity::class.java)
        .putExtra(InboxActivity.EXTRA_NEW_ACCOUNT_NAME, accountName)

    companion object {
        const val UNIQUE_WORKER_NAME = "PNWT"
        private const val TAG = "PullNotificationWorker"
        private const val INTENT_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
