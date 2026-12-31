package ml.docilealligator.infinityforreddit.broadcastreceivers

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.io.File

class DownloadedMediaDeleteActionBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val uri = intent.data
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        doAsync(CoroutineScope(Dispatchers.IO)) {
            try {
                if (uri != null) deleteMedia(appContext, uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("DownloadedMediaDelete", "Media deletion failed", e)
            } finally {
                appContext.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
            }
        }
    }

    private fun deleteMedia(context: Context, uri: Uri) {
        try {
            context.contentResolver.delete(uri, null, null)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (DocumentFile.fromSingleUri(context, uri)?.delete() == false) {
                File(uri.toString()).delete()
            }
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "ENI"
    }
}
