package ml.docilealligator.infinityforreddit.broadcastreceivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.worker.MaterialYouWorker

class WallpaperChangeReceiver(private val sharedPreferences: SharedPreferences) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        enqueueMaterialYouWork(context, sharedPreferences)
    }

    companion object {
        /** Infinity's wallpaper color listener also calls this on API 27 and later. */
        @JvmStatic
        fun enqueueMaterialYouWork(context: Context, sharedPreferences: SharedPreferences) {
            if (!sharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_MATERIAL_YOU, false)) return

            WorkManager.getInstance(context).enqueueUniqueWork(
                MaterialYouWorker.UNIQUE_WORKER_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequest.from(MaterialYouWorker::class.java),
            )
        }
    }
}
