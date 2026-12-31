package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.compose.setContent
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQuery
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQueryViewModel
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey.THING_TYPE
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumEdgeToEdge
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class SearchHistoryActivity : BaseActivity() {
    companion object {
        const val EXTRA_ACCOUNT_NAME = "EAN"
    }

    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        val model = ViewModelProvider(
            this, RecentSearchQueryViewModel.Factory(mRedditDataRoomDatabase, accountName),
        )[RecentSearchQueryViewModel::class.java]
        val history = model.allRecentSearchQueries.asFlow()
            .map { entries -> entries.map(::HistoryRow) }
            .flowOn(Dispatchers.Default)
        setContent {
            KontinuumTheme(mCustomThemeWrapper, mSharedPreferences) {
                val theme = LocalAppTheme.current
                LaunchedEffect(theme.isLightStatusBar, theme.isLightNavBar) {
                    KontinuumEdgeToEdge(theme)
                }
                val rows by history.collectAsStateWithLifecycle(initialValue = null)
                val snackbar = remember { SnackbarHostState() }
                HistoryScreen(rows, snackbar, ::finish, ::openSearch) { delete(it, snackbar) }
            }
        }
        attachSliderPanelIfApplicable()
    }

    private fun openSearch(row: HistoryRow) {
        startActivity(Intent(this, SearchResultActivity::class.java).apply {
            putExtra(SearchResultActivity.EXTRA_QUERY, row.query)
            putExtra(SearchResultActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, row.name)
            putExtra(SearchResultActivity.EXTRA_SEARCH_IN_THING_TYPE, row.type)
            MultiReddit.getDummyMultiReddit(row.path)?.let { multi ->
                row.displayName?.let { multi.displayName = it }
                putExtra(SearchResultActivity.EXTRA_SEARCH_IN_MULTIREDDIT, multi)
            }
        })
    }

    private fun delete(row: HistoryRow, snackbar: SnackbarHostState) {
        lifecycleScope.launch {
            val query = row.toEntity()
            val dao = mRedditDataRoomDatabase.recentSearchQueryDao()
            withContext(Dispatchers.IO) { dao.deleteRecentSearchQueries(query) }
            val result = snackbar.showSnackbar(
                getString(R.string.recent_search_deleted),
                actionLabel = getString(R.string.undo),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                withContext(Dispatchers.IO) { dao.insert(query) }
            }
        }
    }

    override fun applyCustomTheme() {
        setTitle(R.string.search_history)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return false
        finish()
        return true
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) = finish()

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}

@Immutable
private data class HistoryRow(
    val account: String,
    val query: String,
    val name: String?,
    val path: String?,
    val displayName: String?,
    val type: Int,
    val timestamp: Long,
) {
    constructor(entry: RecentSearchQuery) : this(
        entry.username, entry.searchQuery, entry.searchInSubredditOrUserName,
        entry.multiRedditPath, entry.multiRedditDisplayName, entry.searchInThingType, entry.time,
    )

    fun toEntity() = RecentSearchQuery(account, query, name, path, displayName, type).also {
        it.time = timestamp
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryScreen(
    rows: List<HistoryRow>?,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onSearch: (HistoryRow) -> Unit,
    onDelete: (HistoryRow) -> Unit,
) {
    var pendingQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
    KontinuumScaffold(
        topBar = {
            KontinuumTopAppBar(stringResource(R.string.search_history), onBack = onBack, scrollBehavior = scroll)
        },
        scrollBehavior = scroll,
        snackbarHostState = snackbar,
    ) { padding ->
        when {
            rows == null -> KontinuumLoadingView(Modifier.padding(padding))
            rows.isEmpty() -> KontinuumEmptyView(
                stringResource(R.string.no_search_history), Modifier.padding(padding),
                icon = R.drawable.ic_search_day_night_24dp,
            )
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                // The DAO scopes the composite key (username, search_query) to one account.
                items(rows, key = { it.query }, contentType = { "query" }) { row ->
                    HistoryItem(row, onClick = { onSearch(row) }, onDelete = { pendingQuery = row.query })
                }
            }
        }
    }
    pendingQuery?.let { query ->
        rows?.firstOrNull { it.query == query }?.let { row ->
            KontinuumConfirmDialog(
                title = stringResource(R.string.delete),
                message = row.query,
                confirmLabel = stringResource(R.string.delete),
                destructive = true,
                onDismissRequest = { pendingQuery = null },
                onConfirm = {
                    pendingQuery = null
                    onDelete(row)
                },
            )
        }
    }
}

@Composable
private fun HistoryItem(row: HistoryRow, onClick: () -> Unit, onDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.delete)
    ListItem(
        modifier = Modifier.combinedClickable(
            onClick = onClick, onLongClick = onDelete, onLongClickLabel = deleteLabel,
        ),
        headlineContent = { Text(row.query, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            val colors = LocalKontinuumColors.current
            when (row.type) {
                THING_TYPE.USER -> Text("u/${row.name.orEmpty()}", color = colors.username)
                THING_TYPE.MULTIREDDIT -> Text(row.displayName ?: row.path.orEmpty())
                else -> if (row.name.isNullOrEmpty()) {
                    Text(stringResource(R.string.all_subreddits))
                } else {
                    Text("r/${row.name}", color = colors.subreddit)
                }
            }
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete_day_night_24dp), deleteLabel)
            }
        },
    )
}
