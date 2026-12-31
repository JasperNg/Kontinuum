package ml.docilealligator.infinityforreddit.asynctasks

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.ThumbnailUtils
import android.os.Build
import android.os.Handler
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.IOException
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.WallpaperSetter

object SetAsWallpaper {

    @JvmStatic
    fun setAsWallpaper(
        executor: Executor,
        handler: Handler,
        bitmap: Bitmap,
        setTo: Int,
        manager: WallpaperManager,
        windowManager: WindowManager?,
        setWallpaperListener: WallpaperSetter.SetWallpaperListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            setAsWallpaper(bitmap, setTo, manager, windowManager, dispatcher)
        }) { result ->
            if (result) setWallpaperListener.success() else setWallpaperListener.failed()
        }
    }

    suspend fun setAsWallpaper(
        bitmap: Bitmap,
        setTo: Int,
        manager: WallpaperManager,
        windowManager: WindowManager?,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Boolean = withContext(dispatcher) {
        val metrics = DisplayMetrics()
        var rect: Rect? = null
        var bitmapFinal = bitmap

        if (windowManager != null) {
            windowManager.getDefaultDisplay().getMetrics(metrics)
            val height = metrics.heightPixels
            val width = metrics.widthPixels

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                bitmapFinal = ThumbnailUtils.extractThumbnail(bitmapFinal, width, height)
            }

            val imageAR = bitmapFinal.width.toFloat() / bitmapFinal.height.toFloat()
            val screenAR = width.toFloat() / height.toFloat()

            if (imageAR > screenAR) {
                val desiredWidth = (bitmapFinal.height * screenAR).toInt()
                rect = Rect((bitmapFinal.width - desiredWidth) / 2, 0, bitmapFinal.width, bitmapFinal.height)
            } else {
                val desiredHeight = (bitmapFinal.width / screenAR).toInt()
                rect = Rect(0, (bitmapFinal.height - desiredHeight) / 2, bitmapFinal.width, (bitmapFinal.height + desiredHeight) / 2)
            }
        }
        try {
            when (setTo) {
                WallpaperSetter.HOME_SCREEN -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        manager.setBitmap(bitmapFinal, rect, true, WallpaperManager.FLAG_SYSTEM)
                    }
                }
                WallpaperSetter.LOCK_SCREEN -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        manager.setBitmap(bitmapFinal, rect, true, WallpaperManager.FLAG_LOCK)
                    }
                }
                WallpaperSetter.BOTH_SCREENS -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        manager.setBitmap(bitmapFinal, rect, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                    } else {
                        manager.setBitmap(bitmapFinal)
                    }
                }
            }

            true
        } catch (e: IOException) {
            false
        }
    }
}
