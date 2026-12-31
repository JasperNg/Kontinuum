package ml.docilealligator.infinityforreddit.services

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.RequiresApi
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import ml.docilealligator.infinityforreddit.utils.MediaFileNameUtils

/** Publish only after the provider has successfully closed the stream, or roll back the row. */
@RequiresApi(Build.VERSION_CODES.Q)
internal fun ContentResolver.writePendingMedia(
    collection: Uri,
    values: ContentValues,
    name: String,
    write: (OutputStream) -> Unit,
): Uri {
    val uri = insert(collection, values) ?: run {
        val asciiName = MediaFileNameUtils.toAsciiFilename(name)
        if (asciiName == name) throw IOException("Failed to create MediaStore record")
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, asciiName)
        insert(collection, values) ?: throw IOException("Failed to create MediaStore record")
    }
    var published = false
    try {
        val output = openOutputStream(uri) ?: throw IOException("Missing MediaStore output stream")
        output.use(write)
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        if (update(uri, values, null, null) == 0) throw IOException("Failed to publish MediaStore record")
        published = true
        return uri
    } catch (e: RuntimeException) {
        if (e is CancellationException) throw e
        throw IOException("Failed to write MediaStore record", e)
    } finally {
        if (!published) {
            try {
                delete(uri, null, null)
            } catch (e: RuntimeException) {
                if (e is CancellationException) throw e
                Log.w("PendingMedia", "Could not remove incomplete MediaStore record", e)
            }
        }
    }
}
