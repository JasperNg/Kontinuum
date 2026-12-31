package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import com.bumptech.glide.load.resource.gif.GifDrawable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SaveGIFToFile {

    @JvmStatic
    fun saveGifToFile(
        executor: Executor,
        handler: Handler,
        resource: GifDrawable,
        cacheDirPath: String,
        fileName: String,
        saveGIFToFileListener: SaveGIFToFileListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            saveGifToFile(resource, cacheDirPath, fileName, dispatcher)
        }) { result ->
            if (result != null) saveGIFToFileListener.saveSuccess(result) else saveGIFToFileListener.saveFailed()
        }
    }

    suspend fun saveGifToFile(
        resource: GifDrawable,
        cacheDirPath: String,
        fileName: String,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): File? = withContext(dispatcher) {
        try {
            val imageFile = File(cacheDirPath, fileName)
            val byteBuffer = resource.getBuffer()
            FileOutputStream(imageFile).use { outputStream ->
                val buffer = byteBuffer.duplicate()
                buffer.clear()
                val channel = outputStream.channel
                while (buffer.hasRemaining()) channel.write(buffer)
            }

            imageFile
        } catch (e: IOException) {
            null
        }
    }

    interface SaveGIFToFileListener {
        fun saveSuccess(imageFile: File)
        fun saveFailed()
    }
}
