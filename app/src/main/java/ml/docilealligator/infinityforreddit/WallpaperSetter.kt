package ml.docilealligator.infinityforreddit

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Handler
import android.view.WindowManager
import android.widget.Toast
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.asynctasks.SetAsWallpaper

object WallpaperSetter {
    const val HOME_SCREEN = 0
    const val LOCK_SCREEN = 1
    const val BOTH_SCREENS = 2

    @JvmStatic
    fun set(
        executor: Executor,
        handler: Handler,
        url: String?,
        setTo: Int,
        context: Context,
        setWallpaperListener: SetWallpaperListener,
    ) {
        Toast.makeText(context, R.string.save_image_first, Toast.LENGTH_SHORT).show()
        val wallpaperManager = WallpaperManager.getInstance(context.applicationContext)
        val windowManager = context.applicationContext.getSystemService(WindowManager::class.java)
        if (windowManager == null || url.isNullOrBlank()) {
            setWallpaperListener.failed()
            return
        }

        Glide.with(context).asBitmap().load(url).into(object : CustomTarget<Bitmap>() {
            override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                SetAsWallpaper.setAsWallpaper(
                    executor, handler, resource, setTo, wallpaperManager, windowManager, setWallpaperListener,
                )
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                setWallpaperListener.failed()
            }

            override fun onLoadCleared(placeholder: Drawable?) = Unit
        })
    }

    interface SetWallpaperListener {
        fun success()
        fun failed()
    }
}
