package ml.docilealligator.infinityforreddit.settings

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.CustomizeTabsOrderActivity
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceCategoryHeader
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.SwitchPreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.AppRestartHelper
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class CustomizeMainPageTabsFragment : Fragment() {
    @Inject @Named("main_activity_tabs") lateinit var mainActivityTabsSharedPreferences: SharedPreferences

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        (requireActivity().application as Infinity).appComponent.inject(this)
        val host = requireActivity() as SettingsActivity
        return settingsView {
            CustomizeMainPageTabsScreen(mainActivityTabsSharedPreferences, host.accountName)
        }
    }
}

@Immutable
private data class TabGroup(val source: Int, @param:StringRes val title: Int)

private val tabGroups = listOf(
    TabGroup(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS,
        R.string.settings_more_tabs_show_favorite_multireddits_title,
    ),
    TabGroup(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS,
        R.string.settings_more_tabs_show_multireddits_title,
    ),
    TabGroup(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS,
        R.string.settings_more_tabs_show_favorite_users_multireddits_title,
    ),
    TabGroup(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS,
        R.string.settings_more_tabs_show_users_multireddits_title,
    ),
    TabGroup(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS,
        R.string.settings_more_tabs_show_favorite_subscribed_subreddits_title,
    ),
    TabGroup(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS,
        R.string.settings_more_tabs_show_subscribed_subreddits_title,
    ),
)

@Composable
fun CustomizeMainPageTabsScreen(
    preferences: SharedPreferences,
    accountName: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var restart by rememberSaveable(accountName) { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK &&
            result.data?.getBooleanExtra(CustomizeTabsOrderActivity.EXTRA_CHANGED, false) == true
        ) restart = true
    }
    val enableKey = AccountScope.key(accountName, Keys.MAIN_PAGE_SHOW_TAB_NAMES)
    val enabled by rememberSharedPreferenceBoolean(preferences, enableKey, true)
    val scope = rememberCoroutineScope()
    // Serialize read/modify/write of the ordered JSON list. Back and the order editor must
    // see all earlier removals, including when several groups were switched off in succession.
    val edits = remember(preferences, accountName) { Mutex() }
    BackHandler(enabled = restart) {
        scope.launch {
            edits.withLock {
                // A synchronous commit also waits for outstanding apply() writes before process exit.
                withContext(Dispatchers.IO) { preferences.edit().commit() }
                AppRestartHelper.triggerAppRestart(context)
            }
        }
    }
    Column(modifier) {
        if (restart) SettingsRestartWarning()
        PreferenceScreen {
            item(key = enableKey, contentType = "switch") {
                SwitchPreferenceItem(stringResource(R.string.settings_enable_tabs), enabled, {
                    preferences.edit().putBoolean(enableKey, it).apply()
                    restart = true
                })
            }
            item(key = "edit", contentType = "navigation") {
                EditTabsRow {
                    scope.launch {
                        edits.withLock { launcher.launch(Intent(context, CustomizeTabsOrderActivity::class.java)) }
                    }
                }
            }
            item(key = "groups", contentType = "header") {
                PreferenceCategoryHeader(stringResource(R.string.settings_more_tabs_summary))
                Text(
                    stringResource(R.string.settings_more_tabs_info_summary),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(tabGroups, key = { it.source }, contentType = { "switch" }) { group ->
                val base = MainPageTabsUtils.toggleKeyForGroupSource(group.source) ?: return@items
                val key = AccountScope.key(accountName, base)
                val checked by rememberSharedPreferenceBoolean(preferences, key)
                SwitchPreferenceItem(stringResource(group.title), checked, { show ->
                    preferences.edit().putBoolean(key, show).apply()
                    if (!show) {
                        scope.launch {
                            edits.withLock {
                                withContext(Dispatchers.IO) {
                                    val order = MainPageTabsUtils.load(preferences, accountName)
                                    if (MainPageTabsUtils.removeSource(order, group.source)) {
                                        MainPageTabsUtils.save(preferences, accountName, order)
                                    }
                                }
                            }
                        }
                    }
                    restart = true
                }, enabled = enabled)
            }
        }
    }
}

// Keep the two addressable text views used by the existing Espresso settings navigation tests.
@Composable
private fun EditTabsRow(onClick: () -> Unit) {
    val host = LocalActivity.current as? SettingsActivity
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp)) {
        AndroidView(factory = { context ->
            TextView(context).apply {
                id = R.id.tabs_title_text_view_customize_main_page_tabs_fragment
                setText(R.string.settings_edit_tabs_title)
                textSize = 16f
                typeface = host?.typeface
            }
        }, update = { it.setTextColor(colors.onSurface.toArgb()) })
        AndroidView(factory = { context ->
            TextView(context).apply {
                id = R.id.tabs_summary_text_view_customize_main_page_tabs_fragment
                setText(R.string.settings_edit_tabs_summary)
                typeface = host?.typeface
            }
        }, update = { it.setTextColor(colors.onSurfaceVariant.toArgb()) })
    }
}

@Composable
internal fun SettingsRestartWarning() {
    Text(
        "\u26A0  " + stringResource(R.string.app_will_restart),
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
}
