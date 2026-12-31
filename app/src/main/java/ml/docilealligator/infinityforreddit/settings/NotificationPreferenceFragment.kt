package ml.docilealligator.infinityforreddit.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.preference.ListPreference
import androidx.preference.SwitchPreference
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import ml.docilealligator.infinityforreddit.worker.PullNotificationWorker

class NotificationPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @field:Inject @field:Named("internal") lateinit var mInternalSharedPreferences: SharedPreferences

    private val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        mInternalSharedPreferences.edit().putBoolean(Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION, true).apply()
        if (!granted) {
            mActivity.showSnackbar(R.string.denied_notification_permission, R.string.go_to_settings) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    data = Uri.fromParts("package", mActivity.packageName, null)
                })
            }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.notification_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        val interval = findPreference<ListPreference>(Keys.NOTIFICATION_INTERVAL_KEY)
        interval?.isVisible = sharedPreferences.getBoolean(Keys.ENABLE_NOTIFICATION_KEY, true)
        findPreference<SwitchPreference>(Keys.ENABLE_NOTIFICATION_KEY)?.setOnPreferenceChangeListener { _, value ->
            if (value !is Boolean) return@setOnPreferenceChangeListener false
            interval?.isVisible = value
            scheduleNotifications(mActivity, value, Keys.getLong(sharedPreferences, Keys.NOTIFICATION_INTERVAL_KEY, "1"))
            true
        }
        interval?.setOnPreferenceChangeListener { _, value ->
            val period = (value as? String)?.toLongOrNull() ?: return@setOnPreferenceChangeListener false
            scheduleNotifications(mActivity, sharedPreferences.getBoolean(Keys.ENABLE_NOTIFICATION_KEY, true), period)
            true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(mActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private fun scheduleNotifications(context: Context, enabled: Boolean, interval: Long) {
    val work = WorkManager.getInstance(context)
    val name = PullNotificationWorker.UNIQUE_WORKER_NAME
    if (!enabled) {
        work.cancelUniqueWork(name)
        return
    }
    val unit = if (interval == 15L || interval == 30L) TimeUnit.MINUTES else TimeUnit.HOURS
    val request = PeriodicWorkRequest.Builder(PullNotificationWorker::class.java, interval, unit)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setInitialDelay(interval, unit)
        .build()
    work.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
}

/** The host requests notification permission when it opens this destination. */
@Composable
fun NotificationPreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val enabled by rememberSharedPreferenceBoolean(preferences, Keys.ENABLE_NOTIFICATION_KEY, true)
    PreferenceScreen(modifier) {
        settingSwitch(
            preferences, Keys.ENABLE_NOTIFICATION_KEY,
            R.string.settings_notification_enable_notification_title, default = true,
            icon = R.drawable.ic_notifications_day_night_24dp,
        ) {
            scheduleNotifications(context, it, Keys.getLong(preferences, Keys.NOTIFICATION_INTERVAL_KEY, "1"))
        }
        if (enabled) {
            settingList(
                preferences, Keys.NOTIFICATION_INTERVAL_KEY, R.string.settings_notification_interval_title, "1",
                R.array.settings_notification_interval, R.array.settings_notification_interval_values,
                icon = R.drawable.ic_access_time_day_night_24dp,
            ) { scheduleNotifications(context, true, it.toLong()) }
        }
    }
}
