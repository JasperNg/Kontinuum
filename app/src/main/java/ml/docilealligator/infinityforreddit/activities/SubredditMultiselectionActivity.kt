@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.core.content.IntentCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subreddit.ExcludedSubreddits
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditWithSelection
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditViewModel
import ml.docilealligator.infinityforreddit.ui.components.*
import retrofit2.Retrofit

class SubredditMultiselectionActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_RETURN_SELECTED_SUBREDDITS = "ERSS"
        const val EXTRA_GET_SELECTED_SUBREDDITS = "EGSS"
        const val EXTRA_ALREADY_ADDED_SUBREDDITS = "EAAS"
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    lateinit var mSubscribedSubredditViewModel: SubscribedSubredditViewModel
    private var listState: LazyListState? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        mSubscribedSubredditViewModel = ViewModelProvider.create(this,
            SubscribedSubredditViewModel.Factory(mRedditDataRoomDatabase, accountName))[SubscribedSubredditViewModel::class.java]
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val state = rememberLazyListState()
        SideEffect { listState = state }
        val excluded = remember { ExcludedSubreddits(intent.getStringArrayListExtra(EXTRA_ALREADY_ADDED_SUBREDDITS).orEmpty()) }
        val subscriptions by remember { mSubscribedSubredditViewModel.allSubscribedSubreddits.asFlow() }
            .collectAsStateWithLifecycle(initialValue = null)
        val rows = remember(subscriptions) {
            subscriptions?.mapNotNull { entry ->
                val name = entry.name ?: return@mapNotNull null
                if (excluded.contains(name)) null else SubscriptionRow(name, entry.iconUrl)
            }
        }
        SubscriptionPicker(
            state, rows, intent.getStringExtra(EXTRA_GET_SELECTED_SUBREDDITS), users = false,
            onBack = ::finish, onLongPress = ::onLongPress,
            search = {
                Intent(this, SearchActivity::class.java)
                    .putExtra(SearchActivity.EXTRA_SEARCH_ONLY_SUBREDDITS, true)
                    .putExtra(SearchActivity.EXTRA_IS_MULTI_SELECTION, true)
                    .putStringArrayListExtra(SearchActivity.EXTRA_ALREADY_ADDED_SUBREDDITS,
                        intent.getStringArrayListExtra(EXTRA_ALREADY_ADDED_SUBREDDITS))
            },
        ) { chosen, result ->
            val selected = chosen.mapTo(ArrayList()) {
                SubredditWithSelection(it.name, it.icon.orEmpty()).apply { isSelected = true }
            }
            result?.let {
                val found = IntentCompat.getParcelableArrayListExtra(it, SearchActivity.RETURN_EXTRA_SELECTED_SUBREDDITS,
                    SubredditData::class.java).orEmpty()
                excluded.filter(found).mapTo(selected) { row -> SubredditWithSelection.convertSubreddit(row) }
            }
            setResult(RESULT_OK, Intent().putParcelableArrayListExtra(EXTRA_RETURN_SELECTED_SUBREDDITS, ArrayList(selected.distinct())))
            finish()
        }
    }

    override fun onLongPress() {
        lifecycleScope.launch { listState?.scrollToItem(0) }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}

@Immutable
internal data class SubscriptionRow(val name: String, val icon: String?) {
    val key = name.lowercase()
}

@Composable
internal fun SubscriptionPicker(
    state: LazyListState,
    rows: List<SubscriptionRow>?,
    initialNames: String?,
    users: Boolean,
    onBack: () -> Unit,
    onLongPress: () -> Unit,
    search: () -> Intent,
    onSave: (List<SubscriptionRow>, Intent?) -> Unit,
) {
    var names by rememberSaveable {
        mutableStateOf(initialNames.orEmpty().split(',').map { it.trim().lowercase() }.filterTo(arrayListOf()) { it.isNotEmpty() })
    }
    val checked = remember(names) { names.toSet() }
    // Search can return to a recreated picker before Room's first emission.
    var pending by rememberSaveable { mutableStateOf<Intent?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == android.app.Activity.RESULT_OK) pending = it.data
    }
    LaunchedEffect(pending, rows) {
        val result = pending ?: return@LaunchedEffect
        if (rows != null) {
            pending = null
            onSave(rows.filter { it.key in checked }, result)
        }
    }
    KontinuumScaffold(topBar = {
        KontinuumTopAppBar(
            stringResource(if (users) R.string.user_multiselection_activity_label else R.string.subreddit_multiselection_activity_label),
            Modifier.combinedClickable(onClick = {}, onLongClick = onLongPress), onBack = onBack,
            actions = {
                IconButton(onClick = { launcher.launch(search()) }) {
                    Icon(painterResource(R.drawable.ic_search_toolbar_24dp), stringResource(R.string.action_search))
                }
                IconButton(enabled = rows != null, onClick = { onSave(rows.orEmpty().filter { it.key in checked }, null) }) {
                    Icon(painterResource(R.drawable.ic_check_circle_toolbar_24dp), stringResource(R.string.action_save))
                }
            },
        )
    }) { padding ->
        when {
            rows == null -> KontinuumLoadingView(Modifier.padding(padding))
            rows.isEmpty() -> KontinuumEmptyView(stringResource(if (users) R.string.no_users else R.string.no_subreddits),
                Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = padding) {
                items(rows, key = { it.name }, contentType = { "subscription" }) { row ->
                    val selected = row.key in checked
                    ListItem(
                        headlineContent = { Text(row.name) },
                        leadingContent = { if (users) UserAvatar(row.icon) else SubredditAvatar(row.icon) },
                        trailingContent = { Checkbox(selected, onCheckedChange = null) },
                        modifier = Modifier.toggleable(selected, role = Role.Checkbox) {
                            names = ArrayList(if (it) checked + row.key else checked - row.key)
                        },
                    )
                }
            }
        }
    }
}
