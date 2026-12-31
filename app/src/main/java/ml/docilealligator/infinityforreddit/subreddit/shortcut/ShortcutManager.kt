package ml.docilealligator.infinityforreddit.subreddit.shortcut

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity

object ShortcutManager {
    @JvmStatic
    fun requestPinShortcut(context: Context, subreddit: String, icon: Bitmap): Boolean {
        val intent = Intent(context, ViewSubredditDetailActivity::class.java)
            .setPackage(context.packageName)
            .setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, subreddit)
        val shortcut = ShortcutInfoCompat.Builder(context, BuildConfig.APPLICATION_ID + ".shortcut." + subreddit)
            .setIntent(intent)
            .setShortLabel("r/$subreddit")
            .setAlwaysBadged()
            .setIcon(IconCompat.createWithBitmap(icon))
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }
}
