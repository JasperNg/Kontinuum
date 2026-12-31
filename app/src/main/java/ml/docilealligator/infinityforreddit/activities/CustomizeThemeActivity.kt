@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import java.util.ArrayList
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.apis.ServerAPI
import ml.docilealligator.infinityforreddit.asynctasks.GetCustomTheme
import ml.docilealligator.infinityforreddit.asynctasks.InsertCustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeSettingsItem
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.OnlineCustomThemeMetadata
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumEdgeToEdge
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit
import retrofit2.awaitResponse

class CustomizeThemeActivity : BaseActivity() {
    companion object {
        const val EXTRA_THEME_TYPE = "ETT"
        const val EXTRA_LIGHT_THEME = CustomThemeSharedPreferencesUtils.LIGHT
        const val EXTRA_DARK_THEME = CustomThemeSharedPreferencesUtils.DARK
        const val EXTRA_AMOLED_THEME = CustomThemeSharedPreferencesUtils.AMOLED
        const val EXTRA_THEME_NAME = "ETN"
        const val EXTRA_ONLINE_CUSTOM_THEME_METADATA = "EOCTM"
        const val EXTRA_INDEX_IN_THEME_LIST = "EIITL"
        const val EXTRA_IS_PREDEFIINED_THEME = "EIPT"
        const val EXTRA_CREATE_THEME = "ECT"
        const val RETURN_EXTRA_THEME_NAME = "RETN"
        const val RETURN_EXTRA_PRIMARY_COLOR = "REPC"
        const val RETURN_EXTRA_INDEX_IN_THEME_LIST = "REIITL"
        private const val CUSTOM_THEME_SETTINGS_ITEMS_STATE = "CTSIS"
        private const val THEME_NAME_STATE = "TNS"
        private const val ORIGINAL_THEME_NAME_STATE = "OTNS"
    }

    @Inject @field:Named("online_custom_themes") lateinit var onlineCustomThemesRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("light_theme") lateinit var lightThemeSharedPreferences: SharedPreferences
    @Inject @field:Named("dark_theme") lateinit var darkThemeSharedPreferences: SharedPreferences
    @Inject @field:Named("amoled_theme") lateinit var amoledThemeSharedPreferences: SharedPreferences
    @Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val metadata by lazy {
        IntentCompat.getParcelableExtra(intent, EXTRA_ONLINE_CUSTOM_THEME_METADATA, OnlineCustomThemeMetadata::class.java)
    }
    private var originalName: String? = null
    private var items = arrayListOf<CustomThemeSettingsItem>()
    private val editor = MutableStateFlow(ThemeEditorState())
    private val saves by viewModels<ThemeSaveModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra(EXTRA_CREATE_THEME, false)) {
            setTitle(R.string.customize_theme_activity_create_theme_label)
        }
        originalName = savedInstanceState?.getString(ORIGINAL_THEME_NAME_STATE)
        val name = savedInstanceState?.getString(THEME_NAME_STATE)
        val restored = savedInstanceState?.let {
            BundleCompat.getParcelableArrayList(it, CUSTOM_THEME_SETTINGS_ITEMS_STATE, CustomThemeSettingsItem::class.java)
        }
        if (name != null && !restored.isNullOrEmpty()) showTheme(name, restored) else loadTheme()
        applyCustomTheme()
    }

    private fun loadTheme() {
        editor.value = ThemeEditorState()
        lifecycleScope.launch {
            val named = intent.getStringExtra(EXTRA_THEME_NAME)
            val byType = intent.hasExtra(EXTRA_THEME_TYPE)
            val theme = try {
                withContext(Dispatchers.IO) {
                    if (byType) {
                        val type = intent.getIntExtra(EXTRA_THEME_TYPE, EXTRA_LIGHT_THEME)
                        GetCustomTheme.getCustomTheme(redditDataRoomDatabase, type) ?: when (type) {
                            EXTRA_DARK_THEME -> CustomThemeWrapper.getIndigoDark(this@CustomizeThemeActivity)
                            EXTRA_AMOLED_THEME -> CustomThemeWrapper.getIndigoAmoled(this@CustomizeThemeActivity)
                            else -> CustomThemeWrapper.getIndigo(this@CustomizeThemeActivity)
                        }
                    } else named?.let { findTheme(it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (theme == null) {
                val message = if (metadata == null) R.string.cannot_find_theme else R.string.cannot_download_theme_data
                editor.value = ThemeEditorState(error = message)
                return@launch
            }
            val rows = CustomThemeSettingsItem.convertCustomThemeToSettingsItem(
                this@CustomizeThemeActivity, theme, Build.VERSION.SDK_INT,
            )
            showTheme(if (byType) theme.name else named ?: theme.name, rows)
        }
    }

    private suspend fun findTheme(name: String): CustomTheme? {
        if (intent.getBooleanExtra(EXTRA_IS_PREDEFIINED_THEME, false)) {
            return CustomThemeWrapper.getPredefinedCustomTheme(this, name)
        }
        metadata?.let {
            val response = onlineCustomThemesRetrofit.create(ServerAPI::class.java)
                .getCustomTheme(it.name, it.username).awaitResponse()
            return response.body()?.let { json -> CustomTheme.fromJson(json) }
        }
        // Never silently recreate a deleted theme with an unrelated default palette.
        return GetCustomTheme.getCustomTheme(redditDataRoomDatabase, name)
            ?: CustomThemeWrapper.getPredefinedThemes(this).firstOrNull { it.name == name }
    }

    private fun showTheme(name: String, rows: ArrayList<CustomThemeSettingsItem>) {
        items = rows
        if (originalName == null) originalName = name
        // The round-trip converter stores three mode flags, the palette, then three system bar flags.
        editor.value = ThemeEditorState(name, rows.mapIndexed { index, item ->
            ThemeRow(
                index, item.itemName, item.itemDetails, item.colorValue,
                if (index < 3 || index >= rows.size - 3) item.isEnabled else null,
            )
        })
    }

    private fun updateRow(row: ThemeRow) {
        val item = items[row.index]
        item.colorValue = row.color
        row.checked?.let { item.isEnabled = it }
        val current = editor.value
        editor.value = current.copy(rows = current.rows.toMutableList().apply { set(row.index, row) })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (items.isNotEmpty()) {
            outState.putParcelableArrayList(CUSTOM_THEME_SETTINGS_ITEMS_STATE, items)
            outState.putString(THEME_NAME_STATE, editor.value.name)
        }
        outState.putString(ORIGINAL_THEME_NAME_STATE, originalName)
    }

    override fun getDefaultSharedPreferences() = sharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun applyCustomTheme() {
        // KontinuumScaffold consumes the insets that BaseActivity normally gives the view toolbar.
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView, null)
        setContent {
            KontinuumTheme(mCustomThemeWrapper, sharedPreferences) {
                val palette = LocalAppTheme.current
                LaunchedEffect(palette.isLightStatusBar, palette.isLightNavBar) { KontinuumEdgeToEdge(palette) }
                val state by editor.collectAsStateWithLifecycle()
                val status by saves.status.collectAsStateWithLifecycle()
                val messages = remember { SnackbarHostState() }
                LaunchedEffect(status) {
                    val result = status
                    if (result is ThemeSaveResult.Saved) {
                        if (result.online) {
                            setResult(RESULT_OK, Intent().apply {
                                putExtra(RETURN_EXTRA_INDEX_IN_THEME_LIST, intent.getIntExtra(EXTRA_INDEX_IN_THEME_LIST, -1))
                                putExtra(RETURN_EXTRA_THEME_NAME, result.name)
                                putExtra(RETURN_EXTRA_PRIMARY_COLOR, "#" + result.primary.toUInt().toString(16))
                            })
                        }
                        val label = if (result.online) R.string.theme_saved_online else R.string.theme_saved_locally
                        Toast.makeText(this@CustomizeThemeActivity, label, Toast.LENGTH_SHORT).show()
                        finish()
                    } else if (result is ThemeSaveResult.Failed) {
                        if (result.localSaved) originalName = state.name
                        messages.showSnackbar(getString(result.message, state.name))
                        saves.status.value = ThemeSaveResult.Idle
                    }
                }
                Editor(state, status == ThemeSaveResult.Saving, messages)
            }
        }
    }

    @Composable
    private fun Editor(state: ThemeEditorState, saving: Boolean, messages: SnackbarHostState) {
        var discard by rememberSaveable { mutableStateOf(false) }
        var rename by rememberSaveable { mutableStateOf(false) }
        var colorIndex by rememberSaveable { mutableIntStateOf(-1) }
        var saveOptions by rememberSaveable { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val listState = rememberLazyListState()
        val ready = state.rows.isNotEmpty() && !saving
        BackHandler { if (!saving) discard = true }
        KontinuumScaffold(
            snackbarHostState = messages,
            topBar = {
                KontinuumTopAppBar(title.toString(), onBack = { if (!saving) discard = true }) {
                    IconButton(enabled = ready, onClick = {
                        startActivity(Intent(this@CustomizeThemeActivity, CustomThemePreviewActivity::class.java)
                            .putParcelableArrayListExtra(CustomThemePreviewActivity.EXTRA_CUSTOM_THEME_SETTINGS_ITEMS, items))
                    }) {
                        Icon(painterResource(R.drawable.ic_preview_day_night_24dp), stringResource(R.string.action_preview))
                    }
                    IconButton(enabled = ready, onClick = {
                        when {
                            state.name.isEmpty() -> scope.launch { messages.showSnackbar(getString(R.string.no_theme_name)) }
                            metadata?.username == accountName -> saveOptions = true
                            else -> save(0)
                        }
                    }) {
                        Icon(painterResource(R.drawable.ic_check_circle_toolbar_24dp), stringResource(R.string.action_save))
                    }
                }
            },
        ) { padding ->
            when {
                state.error != null -> KontinuumErrorView(stringResource(state.error), ::loadTheme, Modifier.padding(padding))
                !ready -> KontinuumLoadingView(Modifier.padding(padding))
                else -> LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = padding) {
                    item(key = "name", contentType = "name") {
                        ListItem(
                            headlineContent = { Text(state.name.ifEmpty { stringResource(R.string.theme_name_hint) }) },
                            supportingContent = { Text(stringResource(R.string.theme_name_description)) },
                            modifier = Modifier.clickable { rename = true },
                        )
                        HorizontalDivider()
                    }
                    items(state.rows, key = { it.index }, contentType = { it.checked == null }) { row ->
                        ThemeSetting(row, onPick = { colorIndex = row.index }, onChange = ::updateRow)
                    }
                }
            }
        }
        if (rename) KontinuumTextInputDialog(
            stringResource(R.string.edit_theme_name), state.name, onDismissRequest = { rename = false },
            onConfirm = { editor.value = state.copy(name = it); rename = false },
        )
        state.rows.getOrNull(colorIndex)?.let { row ->
            KontinuumColorPickerDialog(
                row.color, onDismissRequest = { colorIndex = -1 }, title = row.title,
                onConfirm = { updateRow(row.copy(color = it)); colorIndex = -1 },
            )
        }
        if (discard) KontinuumAlertDialog(
            stringResource(R.string.discard), onDismissRequest = { discard = false },
            confirmLabel = stringResource(R.string.discard_dialog_button), dismissLabel = stringResource(R.string.no),
            destructive = true, onConfirm = { finish() },
        ) {}
        if (saveOptions) {
            var selection by rememberSaveable { mutableIntStateOf(0) }
            KontinuumAlertDialog(
                stringResource(R.string.save_theme_options_title), onDismissRequest = { saveOptions = false },
                dismissLabel = stringResource(R.string.cancel), onConfirm = { saveOptions = false; save(selection) },
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    stringArrayResource(R.array.save_theme_options).forEachIndexed { index, label ->
                        Row(
                            Modifier.fillMaxWidth().selectable(index == selection, role = Role.RadioButton) { selection = index }
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(index == selection, null)
                            Text(label, Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        }
    }

    private fun save(option: Int) {
        val theme = CustomTheme.convertSettingsItemsToCustomTheme(items, editor.value.name)
        saves.save(
            theme, originalName, option != 1, metadata?.takeIf { option != 0 }, accountName,
            redditDataRoomDatabase, lightThemeSharedPreferences, darkThemeSharedPreferences,
            amoledThemeSharedPreferences, onlineCustomThemesRetrofit,
        )
    }
}

@Immutable
private data class ThemeEditorState(val name: String = "", val rows: List<ThemeRow> = emptyList(), val error: Int? = null)

@Immutable
private data class ThemeRow(
    val index: Int, val title: String, val details: String?, val color: Int, val checked: Boolean?,
)

@Composable
private fun ThemeSetting(row: ThemeRow, onPick: () -> Unit, onChange: (ThemeRow) -> Unit) {
    val checked = row.checked
    val action = if (checked == null) Modifier.clickable(onClick = onPick)
        else Modifier.toggleable(checked, role = Role.Switch) { onChange(row.copy(checked = it)) }
    ListItem(
        modifier = action,
        headlineContent = { Text(row.title) },
        supportingContent = row.details?.let { { Text(it) } },
        trailingContent = {
            if (checked != null) Switch(checked, onCheckedChange = null)
            else Spacer(Modifier.size(36.dp).background(Color(row.color), CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
        },
    )
}

internal sealed interface ThemeSaveResult {
    data object Idle : ThemeSaveResult
    data object Saving : ThemeSaveResult
    data class Saved(val name: String, val primary: Int, val online: Boolean) : ThemeSaveResult
    data class Failed(val message: Int, val localSaved: Boolean = false) : ThemeSaveResult
}

/** A committed local write or upload must deliver its result to the replacement activity on rotation. */
internal class ThemeSaveModel : ViewModel() {
    val status = MutableStateFlow<ThemeSaveResult>(ThemeSaveResult.Idle)

    fun save(
        theme: CustomTheme,
        originalName: String?,
        local: Boolean,
        upload: OnlineCustomThemeMetadata?,
        account: String,
        database: RedditDataRoomDatabase,
        light: SharedPreferences,
        dark: SharedPreferences,
        amoled: SharedPreferences,
        retrofit: Retrofit,
    ) {
        if (status.value == ThemeSaveResult.Saving) return
        status.value = ThemeSaveResult.Saving
        viewModelScope.launch {
            var stored = false
            var error = R.string.something_went_wrong
            try {
                if (local) {
                    stored = withContext(NonCancellable) {
                        val saved = withContext(Dispatchers.IO) {
                            saveLocal(theme, originalName, database, light, dark, amoled)
                        }
                        if (saved) EventBus.getDefault().post(RecreateActivityEvent())
                        saved
                    }
                    if (!stored) {
                        status.value = ThemeSaveResult.Failed(R.string.theme_name_already_taken)
                        return@launch
                    }
                }
                if (upload != null) {
                    error = R.string.upload_theme_failed
                    val response = withContext(Dispatchers.IO) {
                        retrofit.create(ServerAPI::class.java).modifyTheme(
                            APIUtils.getServerHeader("", account, false), upload.id, theme.name, theme.getJSONModel(),
                        ).awaitResponse()
                    }
                    if (!response.isSuccessful) {
                        status.value = ThemeSaveResult.Failed(error, stored)
                        return@launch
                    }
                }
                status.value = ThemeSaveResult.Saved(theme.name, theme.colorPrimary, upload != null)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                status.value = ThemeSaveResult.Failed(error, stored)
            }
        }
    }

    private suspend fun saveLocal(
        theme: CustomTheme, original: String?, database: RedditDataRoomDatabase,
        light: SharedPreferences, dark: SharedPreferences, amoled: SharedPreferences,
    ): Boolean {
        val changed = original != null && original != theme.name
        val caseOnly = changed && theme.name.equals(original, ignoreCase = true)
        val dao = database.customThemeDao()
        // A case-only rename can replace only the exact row the editor opened.
        val matches = if (caseOnly) dao.getCustomThemesWithName(theme.name) else emptyList()
        if (matches.isNotEmpty() && matches.singleOrNull()?.name != original) return false
        val saved = InsertCustomTheme.insertCustomTheme(
            database, light, dark, amoled, theme, checkDuplicate = changed && !caseOnly,
        )
        if (saved && matches.isNotEmpty() && original != null) dao.deleteCustomTheme(original)
        return saved
    }
}
