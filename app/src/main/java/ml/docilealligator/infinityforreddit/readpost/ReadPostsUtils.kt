package ml.docilealligator.infinityforreddit.readpost

import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

object ReadPostsUtils {
    // Anonymous browsing has its own history settings, just like a signed-in account.
    @JvmStatic
    fun GetReadPostsLimit(accountName: String?, preferences: SharedPreferences?): Int {
        if (preferences == null) return -1
        val enabled = AccountScope.key(accountName, SharedPreferencesUtils.READ_POSTS_LIMIT_ENABLED)
        if (!preferences.getBoolean(enabled, true)) return -1
        return preferences.getInt(AccountScope.key(accountName, SharedPreferencesUtils.READ_POSTS_LIMIT), 500)
    }
}
