@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.lifecycle.lifecycleScope
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.multireddit.ExpandedSubredditInMultiReddit
import ml.docilealligator.infinityforreddit.subreddit.SubredditWithSelection
import ml.docilealligator.infinityforreddit.ui.components.*

class SelectedSubredditsAndUsersActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_SELECTED_SUBREDDITS = "ESS"
        const val EXTRA_RETURN_SELECTED_SUBREDDITS = "ERSS"
    }

    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private var selection by mutableStateOf<List<ExpandedSubredditInMultiReddit>>(emptyList())
    private var listState: LazyListState? = null

    private val subredditPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data ?: return@registerForActivityResult
        if (result.resultCode == RESULT_OK) {
            val chosen = IntentCompat.getParcelableArrayListExtra(data,
                SubredditMultiselectionActivity.EXTRA_RETURN_SELECTED_SUBREDDITS, SubredditWithSelection::class.java)
            add(chosen.orEmpty().map { ExpandedSubredditInMultiReddit(it.name, it.iconUrl) })
        }
    }

    private val userPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val users = result.data?.getStringArrayListExtra(SearchActivity.RETURN_EXTRA_SELECTED_USERNAMES)
            add(users.orEmpty().map { ExpandedSubredditInMultiReddit("u_$it", null) })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        selection = savedInstanceState?.let { BundleCompat.getParcelableArrayList(it, "SSS", ExpandedSubredditInMultiReddit::class.java) }
            ?: IntentCompat.getParcelableArrayListExtra(intent, EXTRA_SELECTED_SUBREDDITS, ExpandedSubredditInMultiReddit::class.java)
                .orEmpty().distinctBy { it.name.lowercase() }.sortedBy { it.name }
        setUtilityContent { Screen() }
        attachSliderPanelIfApplicable()
    }

    private fun add(entries: List<ExpandedSubredditInMultiReddit>) {
        selection = (selection + entries).distinctBy { it.name.lowercase() }
    }

    fun selectSubreddits() {
        subredditPicker.launch(Intent(this, SubredditMultiselectionActivity::class.java)
            .putStringArrayListExtra(SubredditMultiselectionActivity.EXTRA_ALREADY_ADDED_SUBREDDITS, selection.mapTo(ArrayList()) { it.name }))
    }

    fun selectUsers() {
        userPicker.launch(Intent(this, SearchActivity::class.java)
            .putExtra(SearchActivity.EXTRA_SEARCH_ONLY_USERS, true)
            .putExtra(SearchActivity.EXTRA_IS_MULTI_SELECTION, true))
    }

    @Composable
    private fun Screen() {
        val state = rememberLazyListState()
        SideEffect { listState = state }
        val showAdd by remember { derivedStateOf { !state.lastScrolledForward || !state.canScrollForward } }
        var adding by rememberSaveable { mutableStateOf(false) }
        KontinuumScaffold(topBar = {
            KontinuumTopAppBar(stringResource(R.string.select_subreddits_and_users),
                Modifier.combinedClickable(onClick = {}, onLongClick = ::onLongPress), onBack = ::finish, actions = {
                    IconButton(onClick = {
                        setResult(RESULT_OK, Intent().putParcelableArrayListExtra(EXTRA_RETURN_SELECTED_SUBREDDITS, ArrayList(selection)))
                        finish()
                    }) {
                        Icon(painterResource(R.drawable.ic_check_circle_toolbar_24dp), stringResource(R.string.action_save))
                    }
                })
        }, floatingActionButton = {
            if (showAdd) FloatingActionButton(onClick = { adding = true }) {
                Icon(painterResource(R.drawable.ic_add_24dp), stringResource(R.string.content_description_add_subreddit_or_user))
            }
        }) { padding ->
            if (selection.isEmpty()) {
                KontinuumEmptyView(
                    title = stringResource(R.string.content_description_add_subreddit_or_user),
                    modifier = Modifier.padding(padding),
                    icon = R.drawable.ic_subreddit_day_night_24dp,
                    actionLabel = stringResource(R.string.select_subreddits_and_users),
                    onAction = { adding = true },
                )
            } else LazyColumn(Modifier.fillMaxSize().padding(padding), state = state, contentPadding = PaddingValues(bottom = 88.dp)) {
                items(selection, key = { it.name }, contentType = { "member" }) { entry ->
                    ListItem(
                        headlineContent = { Text(entry.name) },
                        leadingContent = {
                            if (entry.name.startsWith("u_")) UserAvatar(entry.iconUrl) else SubredditAvatar(entry.iconUrl)
                        },
                        trailingContent = {
                            IconButton(onClick = { selection = selection - entry }) {
                                Icon(painterResource(R.drawable.ic_close_24dp), stringResource(R.string.delete))
                            }
                        },
                    )
                }
            }
        }
        if (adding) KontinuumModalBottomSheet(onDismissRequest = { adding = false }) {
            KontinuumSheetActionItem(stringResource(R.string.subreddit), R.drawable.ic_subreddit_day_night_24dp) {
                adding = false
                selectSubreddits()
            }
            KontinuumSheetActionItem(stringResource(R.string.user), R.drawable.ic_user_day_night_24dp) {
                adding = false
                selectUsers()
            }
        }
    }

    override fun onLongPress() {
        lifecycleScope.launch { listState?.scrollToItem(0) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putParcelableArrayList("SSS", ArrayList(selection))
        super.onSaveInstanceState(outState)
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
