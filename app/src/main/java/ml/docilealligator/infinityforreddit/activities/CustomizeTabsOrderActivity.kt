@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditViewModel
import ml.docilealligator.infinityforreddit.randomsubreddit.RandomSubredditNames
import ml.docilealligator.infinityforreddit.settings.MainPageTabInput
import ml.docilealligator.infinityforreddit.settings.MainPageTabsUtils as Tabs
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditViewModel
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumEdgeToEdge
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class CustomizeTabsOrderActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_CHANGED = "EC"
        private const val CHANGED_STATE = "changed"
    }

    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("main_activity_tabs") lateinit var mMainActivityTabsSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase

    private val writes by viewModels<TabOrderWrites>()
    private val screen = MutableStateFlow(TabScreenState())
    private val scrollRequest = MutableStateFlow<String?>(null)
    private var tabs = mutableListOf<MainPageTabInput>()
    private var enabled = emptySet<Int>()
    private val live = mutableMapOf<Int, List<MainPageTabInput>>()
    private var changed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        setTitle(R.string.settings_edit_tabs_title)
        if (savedInstanceState?.getBoolean(CHANGED_STATE) == true) markChanged()
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        lifecycleScope.launch {
            val prefs = mMainActivityTabsSharedPreferences
            val (order, sources) = withContext(Dispatchers.IO) {
                writes.mutex.withLock { Tabs.load(prefs, accountName) to Tabs.enabledSources(prefs, accountName) }
            }
            enabled = sources
            tabs = Tabs.merge(order, live, enabled)
            publish()
            observeSources()
        }
    }

    private fun observeSources() {
        val own = ViewModelProvider(this, MultiRedditViewModel.Factory(mRedditDataRoomDatabase, accountName))[
            MultiRedditViewModel::class.java
        ]
        observeMultis(own, Keys.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS,
            Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS, true)
        val followedSource = Keys.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS
        val favoriteSource = Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS
        if (followedSource in enabled || favoriteSource in enabled) {
            val factory = MultiRedditViewModel.Factory(mRedditDataRoomDatabase, accountName, true)
            val followed = ViewModelProvider(this, factory)["followed_multireddits", MultiRedditViewModel::class.java]
            observeMultis(followed, followedSource, favoriteSource, false)
        }

        val factory = SubscribedSubredditViewModel.Factory(mRedditDataRoomDatabase, accountName)
        val subscriptions = ViewModelProvider(this, factory)[SubscribedSubredditViewModel::class.java]
        val regular = Keys.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS
        val favorites = Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS
        subscriptions.allSubscribedSubreddits.observe(this) { list ->
            val choices = list.orEmpty().mapNotNull { sub ->
                sub.name?.takeIf { it.isNotEmpty() }?.let { Choice(it, it) }
            }
            screen.value = screen.value.copy(subreddits = choices)
            if (regular in enabled) reconcile(regular, Tabs.fromSubreddits(Tabs.excludeFavoriteSubscribedSubreddits(list), regular))
        }
        if (favorites in enabled) subscriptions.allFavoriteSubscribedSubreddits.observe(this) {
            reconcile(favorites, Tabs.fromSubreddits(it, favorites))
        }
    }

    private fun observeMultis(model: MultiRedditViewModel, regular: Int, favorites: Int, own: Boolean) {
        if (own || regular in enabled) model.allMultiReddits.observe(this) { list ->
            if (own) screen.value = screen.value.copy(multis = list.orEmpty().map { Choice(it.path, it.displayName) })
            if (regular in enabled) reconcile(regular, Tabs.fromMultiReddits(Tabs.excludeFavoriteMultiReddits(list), regular))
        }
        if (favorites in enabled) model.allFavoriteMultiReddits.observe(this) {
            reconcile(favorites, Tabs.fromMultiReddits(it, favorites))
        }
    }

    private fun reconcile(source: Int, items: List<MainPageTabInput>) {
        live[source] = items
        // A live update alone must never overwrite the saved order or request an app restart.
        tabs = Tabs.merge(tabs, live, enabled)
        publish()
    }

    private val MainPageTabInput.key get() = Tabs.userKey(postType, name)

    private fun publish() {
        screen.value = screen.value.copy(loading = false, rows = tabs.map { tab ->
            TabEntry(tab.key, Tabs.getEffectiveTabLabel(this, tab), Tabs.getTabLabel(this, tab),
                !tab.customTitle.isNullOrEmpty(), tab.isGroup())
        })
    }

    private fun addTab(type: Int, name: String = "", display: String? = null) {
        if (Tabs.isDuplicate(tabs, type, name)) return toast(R.string.tab_already_added)
        val tab = MainPageTabInput(type, name, Keys.MAIN_PAGE_TAB_SOURCE_USER).apply { displayName = display }
        tabs.add(tab)
        persist()
        scrollRequest.value = tab.key
    }

    private fun rename(key: String, title: String) {
        val tab = tabs.find { it.key == key } ?: return
        tab.customTitle = title.trim().takeUnless { it.isEmpty() || it == Tabs.getTabLabel(this, tab) }
        persist()
    }

    private fun remove(key: String) {
        val tab = tabs.find { it.key == key } ?: return
        if (tab.isGroup()) return
        if (tabs.size <= 1) return toast(R.string.cannot_delete_last_tab)
        tabs.remove(tab)
        persist()
    }

    private fun move(key: String, target: String) {
        val from = tabs.indexOfFirst { it.key == key }
        val to = tabs.indexOfFirst { it.key == target }
        if (from < 0 || to < 0 || from == to) return
        tabs.add(to, tabs.removeAt(from))
        persist()
        scrollRequest.value = key
    }

    private fun persist() {
        publish()
        // The JSON writer must not observe subsequent renames or reorders.
        val snapshot = tabs.map { tab ->
            MainPageTabInput(tab.postType, tab.name, tab.source).also {
                it.displayName = tab.displayName
                it.customTitle = tab.customTitle
            }
        }
        writes.save(mMainActivityTabsSharedPreferences, accountName, snapshot)
        markChanged()
    }

    private fun markChanged() {
        changed = true
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_CHANGED, true))
    }

    private fun closeEditor() {
        lifecycleScope.launch { writes.mutex.withLock { finish() } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(CHANGED_STATE, changed)
    }

    private fun toast(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onLongPress() {
        scrollRequest.value = tabs.firstOrNull()?.key
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun applyCustomTheme() {
        // The Compose bars handle system insets, including Android 15's forced edge-to-edge.
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView, null)
        setContent {
            KontinuumTheme(mCustomThemeWrapper, mSharedPreferences) {
                val theme = LocalAppTheme.current
                LaunchedEffect(theme.isLightStatusBar, theme.isLightNavBar) { KontinuumEdgeToEdge(theme) }
                val state by screen.collectAsStateWithLifecycle()
                TabEditor(state)
            }
        }
    }

    @Composable
    private fun TabEditor(state: TabScreenState) {
        val list = rememberLazyListState()
        val scrollTo by scrollRequest.collectAsStateWithLifecycle()
        var dialog by rememberSaveable { mutableIntStateOf(0) }
        var selected by rememberSaveable { mutableStateOf("") }
        val dismiss = { dialog = 0 }
        BackHandler { closeEditor() }
        LaunchedEffect(scrollTo, state.rows) {
            val key = scrollTo ?: return@LaunchedEffect
            val index = state.rows.indexOfFirst { it.key == key }
            if (index >= 0) list.animateScrollToItem(index)
            scrollRequest.value = null
        }
        KontinuumScaffold(
            topBar = {
                KontinuumTopAppBar(
                    stringResource(R.string.settings_edit_tabs_title), onBack = ::closeEditor,
                    modifier = Modifier.combinedClickable(onClick = {}, onLongClick = ::onLongPress),
                )
            },
            floatingActionButton = {
                if (!state.loading) FloatingActionButton(onClick = { dialog = R.string.settings_add_tab }) {
                    Icon(painterResource(R.drawable.ic_add_24dp), stringResource(R.string.settings_add_tab))
                }
            },
        ) { padding ->
            if (state.loading) KontinuumLoadingView(Modifier.padding(padding))
            else TabList(
                state.rows, list, Modifier.padding(padding), onMove = ::move, onRemove = ::remove,
                onSelect = { key, action ->
                    if (action == R.string.reset_name) rename(key, "")
                    else {
                        selected = key
                        dialog = action
                    }
                },
            )
        }
        if (state.loading) return
        val entry = if (dialog == 0) null else state.rows.find { it.key == selected }
        when (dialog) {
            0 -> Unit
            R.string.settings_add_tab -> AddTabDialog(state, dismiss) { dialog = it }
            R.string.rename -> if (entry != null) {
                KontinuumTextInputDialog(stringResource(dialog), entry.title, dismiss, {
                    rename(selected, it)
                    dismiss()
                }, label = entry.defaultTitle)
            }
            R.string.content_description_drag_to_reorder -> if (entry != null) {
                val positions = remember(state.rows) {
                    state.rows.mapIndexed { i, row -> Choice(row.key, "${i + 1}. ${row.title}") }
                }
                KontinuumSingleChoiceDialog(entry.title, positions, selected, dismiss) {
                    move(selected, it)
                    dismiss()
                }
            }
            R.string.multi_reddit -> KontinuumSingleChoiceDialog(stringResource(dialog), state.multis, null, dismiss) { path ->
                addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT, path, state.multis.find { it.value == path }?.label)
                dismiss()
            }
            R.string.subscribed_subreddits -> KontinuumSingleChoiceDialog(stringResource(dialog), state.subreddits, null, dismiss) {
                addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, it)
                dismiss()
            }
            else -> {
                val type = when (dialog) {
                    R.string.settings_tab_multi_reddit_name -> Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT
                    R.string.settings_tab_username -> Keys.MAIN_PAGE_TAB_POST_TYPE_USER
                    else -> Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT
                }
                KontinuumTextInputDialog(
                    stringResource(dialog), "", dismiss, onConfirm = {
                        val name = it.trim()
                        val display = if (type == Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT) Tabs.userMultiRedditDisplayName(name) else null
                        addTab(type, name, display)
                        dismiss()
                    },
                    validate = {
                        when {
                            it.isBlank() -> ""
                            Tabs.isDuplicate(tabs, type, it.trim()) -> getString(R.string.tab_already_added)
                            else -> null
                        }
                    },
                )
            }
        }
    }

    @Composable
    private fun AddTabDialog(state: TabScreenState, dismiss: () -> Unit, prompt: (Int) -> Unit) {
        val choices = remember(accountName) {
            buildList<Choice> {
                fun option(label: Int) { add(Choice(label.toString(), getString(label))) }
                option(R.string.home)
                option(R.string.popular)
                option(R.string.all)
                option(R.string.subreddit)
                option(R.string.subscribed_subreddits)
                option(R.string.random_subreddit)
                option(R.string.random_subscribed_subreddit)
                option(R.string.random_nsfw_subreddit)
                option(R.string.multi_reddit)
                option(R.string.user_multi_reddit)
                option(R.string.user)
                if (accountName != Account.ANONYMOUS_ACCOUNT) {
                    option(R.string.upvoted)
                    option(R.string.downvoted)
                    option(R.string.hidden)
                    option(R.string.saved_posts)
                    option(R.string.saved_comments)
                }
            }
        }
        KontinuumSingleChoiceDialog(stringResource(R.string.settings_add_tab), choices, null, dismiss) {
            dismiss()
            when (val label = it.toInt()) {
                R.string.home -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_HOME)
                R.string.popular -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_POPULAR)
                R.string.all -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_ALL)
                R.string.subreddit -> prompt(R.string.settings_tab_subreddit_name)
                R.string.subscribed_subreddits -> if (state.subreddits.isEmpty()) toast(R.string.no_subreddits) else prompt(label)
                R.string.random_subreddit -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, RandomSubredditNames.RANDOM)
                R.string.random_subscribed_subreddit -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, RandomSubredditNames.MYRANDOM)
                R.string.random_nsfw_subreddit -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, RandomSubredditNames.RANDNSFW)
                R.string.multi_reddit -> if (state.multis.isEmpty()) toast(R.string.no_multi_reddits) else prompt(label)
                R.string.user_multi_reddit -> prompt(R.string.settings_tab_multi_reddit_name)
                R.string.user -> prompt(R.string.settings_tab_username)
                R.string.upvoted -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_UPVOTED)
                R.string.downvoted -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED)
                R.string.hidden -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_HIDDEN)
                R.string.saved_posts -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_SAVED)
                R.string.saved_comments -> addTab(Keys.MAIN_PAGE_TAB_POST_TYPE_SAVED_COMMENTS)
            }
        }
    }
}

@Immutable
private data class TabEntry(
    val key: String, val title: String, val defaultTitle: String, val renamed: Boolean, val group: Boolean,
)

@Immutable
private data class TabScreenState(
    val loading: Boolean = true,
    val rows: List<TabEntry> = emptyList(),
    val multis: List<Choice> = emptyList(),
    val subreddits: List<Choice> = emptyList(),
)

/** Serialize edits across rotation. The next editor load and the result both wait for previous writes. */
internal class TabOrderWrites : ViewModel() {
    val mutex = Mutex()

    fun save(prefs: SharedPreferences, account: String, snapshot: List<MainPageTabInput>) {
        viewModelScope.launch {
            mutex.withLock {
                withContext(Dispatchers.IO) { Tabs.save(prefs, account, snapshot) }
            }
        }
    }
}

@Composable
private fun TabList(
    rows: List<TabEntry>,
    list: LazyListState,
    modifier: Modifier,
    onMove: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    onSelect: (String, Int) -> Unit,
) {
    var source by remember { mutableStateOf<String?>(null) }
    var pointerY by remember { mutableFloatStateOf(0f) }
    val move by rememberUpdatedState(onMove)
    fun rowAt(y: Float): String? {
        val visible = list.layoutInfo.visibleItemsInfo
        val row = visible.firstOrNull { y >= it.offset && y < it.offset + it.size }
            ?: visible.lastOrNull()?.takeIf { source != null && y >= it.offset + it.size }
        return row?.key as? String
    }

    val target by remember(list) {
        derivedStateOf { if (source == null) null else rowAt(pointerY) }
    }
    // Keep the gesture on the list so it survives the original row scrolling out of composition.
    val direction = LocalLayoutDirection.current
    val drag = Modifier.pointerInput(list, direction) {
        val handle = 64.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val x = if (direction == LayoutDirection.Ltr) down.position.x else size.width - down.position.x
            if (x > handle) return@awaitEachGesture
            val key = rowAt(down.position.y) ?: return@awaitEachGesture
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.find { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (!change.pressed) {
                        if (source != null) {
                            change.consume()
                            target?.let { move(key, it) }
                        }
                        break
                    }
                    if (source == null && abs(change.position.y - down.position.y) < viewConfiguration.touchSlop) continue
                    change.consume()
                    source = key
                    pointerY = change.position.y.coerceIn(0f, (size.height - 1).coerceAtLeast(0).toFloat())
                }
            } finally {
                source = null
            }
        }
    }
    LaunchedEffect(source) {
        if (source == null) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val height = list.layoutInfo.viewportSize.height
            val edge = height * 0.1f
            val distance = when {
                pointerY < edge -> pointerY - edge
                pointerY > height - edge -> pointerY - height + edge
                else -> 0f
            }
            if (distance != 0f) list.scrollBy(distance * 0.18f)
        }
    }
    LazyColumn(
        modifier.fillMaxSize().then(drag), state = list, contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        items(rows, key = { it.key }, contentType = { it.group }) { row ->
            var menu by remember { mutableStateOf(false) }
            val background = when (row.key) {
                target -> MaterialTheme.colorScheme.primaryContainer
                source -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            }
            Box(Modifier.animateItem()) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = background),
                    modifier = Modifier.combinedClickable(
                        onClick = { onSelect(row.key, R.string.rename) }, onLongClick = { menu = true },
                    ),
                    leadingContent = {
                        IconButton(onClick = { onSelect(row.key, R.string.content_description_drag_to_reorder) }) {
                            Icon(painterResource(R.drawable.ic_drag_handle_day_night_24dp),
                                stringResource(R.string.content_description_drag_to_reorder))
                        }
                    },
                    headlineContent = { Text(row.title) },
                    supportingContent = if (row.renamed) ({ Text(row.defaultTitle) }) else null,
                    trailingContent = {
                        Row {
                            if (!row.group) IconButton(onClick = { onRemove(row.key) }) {
                                Icon(painterResource(R.drawable.ic_delete_day_night_24dp), stringResource(R.string.delete))
                            }
                            IconButton(onClick = { menu = true }) {
                                Icon(painterResource(R.drawable.ic_more_vert_grey_24dp), stringResource(R.string.action_more_options))
                            }
                        }
                    },
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = {
                        menu = false
                        onSelect(row.key, R.string.rename)
                    })
                    if (row.renamed) DropdownMenuItem(text = { Text(stringResource(R.string.reset_name)) }, onClick = {
                        menu = false
                        onSelect(row.key, R.string.reset_name)
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.move_to_top)) }, onClick = {
                        menu = false
                        onMove(row.key, rows.first().key)
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.move_to_bottom)) }, onClick = {
                        menu = false
                        onMove(row.key, rows.last().key)
                    })
                }
            }
        }
    }
}
