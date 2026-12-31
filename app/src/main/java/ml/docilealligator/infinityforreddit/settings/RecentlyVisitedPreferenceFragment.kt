package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.recentlyvisited.RecordRecentlyVisited
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.SwitchPreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class RecentlyVisitedPreferenceFragment : Fragment() {
    @field:Inject @field:Named("recently_visited") lateinit var recentlyVisitedSharedPreferences: SharedPreferences
    @field:Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject lateinit var mExecutor: Executor

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): ComposeView {
        val host = requireActivity() as SettingsActivity
        (host.application as Infinity).appComponent.inject(this)
        val account = host.accountName
        return host.settingsContent {
            RecentlyVisitedPreferenceScreen(recentlyVisitedSharedPreferences, account) {
                // Disabling recording is also the user's only way to clear this account's history.
                RecordRecentlyVisited.purge(mExecutor, mRedditDataRoomDatabase, account)
            }
        }
    }
}

@Composable
fun RecentlyVisitedPreferenceScreen(
    preferences: SharedPreferences,
    accountName: String?,
    modifier: Modifier = Modifier,
    onClearHistory: () -> Unit,
) {
    val key = AccountScope.key(accountName, SharedPreferencesUtils.RECENTLY_VISITED_ENABLED_BASE)
    PreferenceScreen(modifier, windowInsets = WindowInsets(0)) {
        item(key = key, contentType = "switch") {
            StoredSwitch(
                preferences, key, R.string.settings_save_recently_visited_title,
                summary = stringResource(R.string.settings_save_recently_visited_description),
            ) { if (!it) onClearHistory() }
        }
    }
}

@Composable
internal fun StoredSwitch(
    preferences: SharedPreferences,
    key: String,
    title: Int,
    default: Boolean = false,
    summary: String? = null,
    icon: Int? = null,
    onChanged: (Boolean) -> Unit = {},
) {
    val checked by rememberSharedPreferenceBoolean(preferences, key, default)
    SwitchPreferenceItem(
        title = stringResource(title),
        checked = checked,
        summary = summary,
        icon = icon,
        onCheckedChange = {
            preferences.edit().putBoolean(key, it).apply()
            onChanged(it)
        },
    )
}
