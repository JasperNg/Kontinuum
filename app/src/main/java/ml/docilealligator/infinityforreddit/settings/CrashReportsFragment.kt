package ml.docilealligator.infinityforreddit.settings

import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.MenuItemCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.crazylegend.crashyreporter.CrashyReporter
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.utils.Utils

class CrashReportsFragment : Fragment() {
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    private val logs = MutableStateFlow<List<String>>(emptyList())
    private val logAccess = Mutex()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        (requireActivity().application as Infinity).appComponent.inject(this)
        return settingsView {
            val reports by logs.collectAsStateWithLifecycle()
            CrashReportsScreen(reports)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = requireActivity() as SettingsActivity
        host.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.crash_reports_fragment, menu)
                val tint = ColorStateList.valueOf(mCustomThemeWrapper.toolbarPrimaryTextAndIconColor)
                val actions = listOf(
                    R.id.action_delete_logs_crash_reports_fragment,
                    R.id.action_export_logs_crash_reports_fragment,
                )
                for (id in actions) {
                    val item = menu.findItem(id) ?: continue
                    MenuItemCompat.setIconTintList(item, tint)
                    Utils.setTitleWithCustomFontToMenuItem(host.typeface, item, null)
                }
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                when (menuItem.itemId) {
                    R.id.action_delete_logs_crash_reports_fragment -> updateLogs(delete = true)
                    R.id.action_export_logs_crash_reports_fragment -> updateLogs(export = true)
                    else -> return false
                }
                return true
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
        updateLogs()
    }

    private fun updateLogs(delete: Boolean = false, export: Boolean = false) {
        viewLifecycleOwner.lifecycleScope.launch {
            logAccess.withLock {
                try {
                    val reports = withContext(Dispatchers.IO) {
                        if (delete && !CrashyReporter.purgeLogs()) throw IOException("Could not delete logs")
                        CrashyReporter.getLogsAsStrings().orEmpty()
                    }
                    logs.value = reports
                    if (delete) Toast.makeText(requireContext(), R.string.crash_reports_deleted, Toast.LENGTH_SHORT).show()
                    if (export) openSettingsLink(issueUrl(reports))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w("CrashReportsFragment", "Cannot access crash reports", error)
                    Toast.makeText(requireContext(), R.string.something_went_wrong, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Keep the field names in sync with the issue form. Limit the log text to avoid HTTP 414.
    private fun issueUrl(reports: List<String>): String {
        val text = reports.joinToString("\n").take(6800).ifEmpty { "No logs found." }
        return Uri.parse("$PROJECT_URL/issues/new").buildUpon()
            .appendQueryParameter("template", "bug_report.yml")
            .appendQueryParameter("labels", "bug")
            .appendQueryParameter("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            .appendQueryParameter("android_version", Build.VERSION.RELEASE)
            .appendQueryParameter("version", BuildConfig.VERSION_NAME)
            .appendQueryParameter("logs", "```\n$text\n```")
            .build().toString()
    }
}

@Composable
fun CrashReportsScreen(reports: List<String>, modifier: Modifier = Modifier) {
    PreferenceScreen(modifier) {
        itemsIndexed(
            reports,
            key = { index, report -> "$index-${report.hashCode()}" },
            contentType = { _, _ -> "log" },
        ) { _, report ->
            SelectionContainer { Text(report, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall) }
        }
    }
}
