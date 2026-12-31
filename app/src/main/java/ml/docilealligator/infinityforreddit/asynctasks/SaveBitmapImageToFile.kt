package ml.docilealligator.infinityforreddit.asynctasks

import android.graphics.Bitmap
import android.os.Handler
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SaveBitmapImageToFile {

    @JvmStatic
    fun saveBitmapImageToFile(
        executor: Executor,
        handler: Handler,
        resource: Bitmap,
        cacheDirPath: String,
        fileName: String,
        saveBitmapImageToFileListener: SaveBitmapImageToFileListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            saveBitmapImageToFile(resource, cacheDirPath, fileName, dispatcher)
        }) { result ->
            if (result != null) saveBitmapImageToFileListener.saveSuccess(result) else saveBitmapImageToFileListener.saveFailed()
        }
    }

    suspend fun saveBitmapImageToFile(
        resource: Bitmap,
        cacheDirPath: String,
        fileName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): File? = withContext(dispatcher) {
        val imageFile = File(cacheDirPath, fileName)
        try {
            // Reported successful only once the stream is closed: compress() writes through a
            // buffer, so a full disk surfaces from close(), and posting success inside the
            // try would hand the listener a truncated file and then fail it as well.
            FileOutputStream(imageFile).use { outputStream ->
                if (!resource.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)) return@withContext null
            }
            imageFile
        } catch (e: IOException) {
            null
        }
    }

    interface SaveBitmapImageToFileListener {
        fun saveSuccess(imageFile: File)
        fun saveFailed()
    }
}
