package ml.docilealligator.infinityforreddit.fragments

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.roundToInt
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.SubscribedThingListingActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditViewModel
import ml.docilealligator.infinityforreddit.thing.FavoriteThing
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.ui.components.KontinuumEmptyView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumLoadingView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumPullToRefreshBox
import ml.docilealligator.infinityforreddit.ui.components.SubredditAvatar
import ml.docilealligator.infinityforreddit.ui.components.UserAvatar
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import retrofit2.Retrofit

class SubscribedSubredditsListingFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_ACCOUNT_PROFILE_IMAGE_URL = "EAPIU"
        const val EXTRA_IS_SUBREDDIT_SELECTION = "EISS"
        const val EXTRA_EXTRA_CLEAR_SELECTION = "EECS"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mSubscribedSubredditViewModel: SubscribedSubredditViewModel
    private val listing = ListingState()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val factory = SubscribedSubredditViewModel.Factory(mRedditDataRoomDatabase, host.accountName)
        mSubscribedSubredditViewModel = ViewModelProvider(this, factory)[SubscribedSubredditViewModel::class.java]
        val selecting = arguments?.getBoolean(EXTRA_IS_SUBREDDIT_SELECTION) == true
        val clear = selecting && arguments?.getBoolean(EXTRA_EXTRA_CLEAR_SELECTION) == true
        val profile = selecting && host.accountName != Account.ANONYMOUS_ACCOUNT
        val avatar = arguments?.getString(EXTRA_ACCOUNT_PROFILE_IMAGE_URL)
        return host.listingView(mCustomThemeWrapper, listing) {
            val subscriptions by mSubscribedSubredditViewModel.allSubscribedSubreddits.observeAsState()
            val rows = remember(subscriptions) { subscriptions.orEmpty().filter { !it.name.isNullOrBlank() } }
            val favorites = remember(rows) { rows.filter { it.isFavorite } }
            host.SubscriptionList(listing, subscriptions == null, rows.isEmpty() && !clear && !profile, R.string.no_subreddits) {
                if (clear) item("clear", "selection") {
                    ListingRow(stringResource(R.string.all_subreddits), null, onClick = {
                        host.returnSelection(null, null, false)
                    })
                }
                if (profile) item("profile", "selection") {
                    ListingRow(host.accountName, avatar, user = true, onClick = {
                        host.returnSelection(host.accountName, avatar, true)
                    })
                }
                favoriteSections(favorites, rows, { it.id }) { row ->
                    val name = row.name.orEmpty()
                    ListingRow(name, row.iconUrl, onClick = {
                        if (selecting) host.returnSelection(name, row.iconUrl, false)
                        else host.openProfile(name, false)
                    }) {
                        FavoriteButton(row.isFavorite) { toggleFavorite(host, row) }
                    }
                }
            }
        }
    }

    private fun toggleFavorite(host: BaseActivity, row: SubscribedSubredditData) {
        val updated = SubscribedSubredditData(row.id, row.name, row.iconUrl, row.username, !row.isFavorite)
        val change = if (row.isFavorite) FavoriteThing::unfavoriteSubreddit else FavoriteThing::favoriteSubreddit
        change(mExecutor, host.mHandler, mOauthRetrofit, mRedditDataRoomDatabase, host.accessToken,
            host.accountName, updated, host.favoriteListener(row.isFavorite))
    }

    fun changeSearchQuery(searchQuery: String) {
        if (::mSubscribedSubredditViewModel.isInitialized) mSubscribedSubredditViewModel.setSearchQuery(searchQuery)
    }

    fun goBackToTop() = listing.goBackToTop()
    override fun stopRefreshProgressbar() { listing.refreshing = false }
    override fun applyTheme() = listing.applyTheme()
}

/** Only the active composition owns the list. Fragment callbacks may also arrive between views. */
@Stable
internal class ListingState {
    var refreshing by mutableStateOf(false)
    var themeRevision by mutableIntStateOf(0)
        private set
    internal var scroll: LazyListState? = null

    fun goBackToTop() { scroll?.requestScrollToItem(0) }
    fun applyTheme() { themeRevision++ }
}

internal fun BaseActivity.listingView(
    theme: CustomThemeWrapper,
    listing: ListingState = ListingState(),
    content: @Composable () -> Unit,
): ComposeView = ComposeView(this).apply {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        val mode = remember(listing.themeRevision) { theme.themeType }
        KontinuumTheme(mode, defaultSharedPreferences) {
            val interop = rememberNestedScrollInteropConnection()
            Surface(Modifier.fillMaxSize().nestedScroll(interop)) { content() }
        }
    }
}

@Composable
internal fun BaseActivity.ListingColumn(
    listing: ListingState,
    fab: Boolean = false,
    multi: Boolean = false,
    fastScroll: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    DisposableEffect(listing, state) {
        listing.scroll = state
        onDispose { if (listing.scroll === state) listing.scroll = null }
    }
    val scrollListener = remember(this, multi) {
        val host = this
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y == 0f) return Offset.Zero
                if (multi && host is SubscribedThingListingActivity) {
                    if (consumed.y < 0) host.hideFabInMultiredditTab() else host.showFabInMultiredditTab()
                } else if (host is RecyclerViewContentScrollingInterface) {
                    if (consumed.y < 0) host.contentScrollDown() else host.contentScrollUp()
                }
                return Offset.Zero
            }
        }
    }
    val inset = if (isImmersiveInterfaceRespectForcedEdgeToEdge) {
        WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
    } else 0.dp
    val clearance = inset + if (fab) dimensionResource(R.dimen.fab_clearance) else 0.dp
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scrollListener),
            state = state,
            contentPadding = PaddingValues(bottom = clearance),
            content = content,
        )
        if (fastScroll) FastScrollThumb(state, clearance)
    }
}

/** Let a drag jump directly through large local subscriptions or history lists. */
@Composable
private fun BoxScope.FastScrollThumb(state: LazyListState, clearance: Dp) {
    val show by remember(state) {
        derivedStateOf { state.layoutInfo.totalItemsCount > state.layoutInfo.visibleItemsInfo.size * 2 }
    }
    if (!show) return
    val reserved = with(LocalDensity.current) { (clearance + 48.dp).toPx() }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    fun track() = (state.layoutInfo.viewportSize.height - reserved).coerceAtLeast(1f)
    fun last() = (state.layoutInfo.totalItemsCount - state.layoutInfo.visibleItemsInfo.size).coerceAtLeast(1)
    fun position() = track() * (state.firstVisibleItemIndex.toFloat() / last()).coerceIn(0f, 1f)
    val drag = rememberDraggableState { delta ->
        dragPosition = (dragPosition + delta).coerceIn(0f, track())
        state.requestScrollToItem((dragPosition * last() / track()).roundToInt())
    }
    Box(
        Modifier.align(Alignment.TopEnd)
            .offset { IntOffset(0, position().roundToInt()) }
            .size(24.dp, 48.dp)
            .draggable(drag, Orientation.Vertical, onDragStarted = { dragPosition = position() }),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Spacer(Modifier.padding(end = 3.dp).size(5.dp, 40.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
    }
}

@Composable
internal fun BaseActivity.SubscriptionList(
    listing: ListingState,
    loading: Boolean,
    empty: Boolean,
    emptyLabel: Int,
    refreshLocal: (() -> Unit)? = null,
    multi: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val list: @Composable () -> Unit = {
        ListingColumn(listing, fab = true, multi = multi, fastScroll = true) {
            when {
                loading -> item("loading", "loading") { KontinuumLoadingView(Modifier.fillParentMaxSize()) }
                empty -> item("empty", "empty") { KontinuumEmptyView(stringResource(emptyLabel), Modifier.fillParentMaxSize()) }
                else -> content()
            }
        }
    }
    if (this is SubscribedThingListingActivity && accountName != Account.ANONYMOUS_ACCOUNT) {
        KontinuumPullToRefreshBox(listing.refreshing, {
            listing.refreshing = true
            loadSubscriptions(true)
            refreshLocal?.invoke()
        }) { list() }
    } else list()
}

internal fun <T> LazyListScope.favoriteSections(
    favorites: List<T>,
    all: List<T>,
    id: (T) -> String,
    row: @Composable (T) -> Unit,
) {
    if (favorites.isNotEmpty()) {
        item("favorites", "header") { ListingHeader(stringResource(R.string.favorites)) }
        items(favorites, key = { "favorite:" + id(it) }, contentType = { "row" }) { row(it) }
        if (all.isNotEmpty()) item("all", "header") { ListingHeader(stringResource(R.string.all)) }
    }
    items(all, key = { "all:" + id(it) }, contentType = { "row" }) { row(it) }
}

@Composable
internal fun ListingHeader(label: String) {
    Text(label, Modifier.padding(16.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun ListingRow(
    name: String,
    icon: String?,
    user: Boolean = false,
    detail: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    ListItem(
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        headlineContent = { Text(name) },
        supportingContent = detail?.let { { Text(it) } },
        leadingContent = { if (user) UserAvatar(icon) else SubredditAvatar(icon) },
        trailingContent = { Row(content = actions) },
    )
}

@Composable
internal fun ListingAction(icon: Int, label: Int, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(icon), stringResource(label)) }
}

@Composable
internal fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    IconToggleButton(favorite, { onClick() }) {
        Icon(
            painterResource(if (favorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_border_24dp),
            stringResource(R.string.favorites),
        )
    }
}

internal fun BaseActivity.favoriteListener(wasFavorite: Boolean) = object : FavoriteThing.FavoriteThingListener {
    override fun success() = Unit
    override fun failed() {
        toast(if (wasFavorite) R.string.thing_unfavorite_failed else R.string.thing_favorite_failed)
    }
}

internal fun BaseActivity.toast(label: Int) {
    Toast.makeText(applicationContext, label, Toast.LENGTH_SHORT).show()
}

internal fun BaseActivity.openProfile(name: String, user: Boolean) {
    startActivity(if (user) {
        Intent(this, ViewUserDetailActivity::class.java).putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)
    } else {
        Intent(this, ViewSubredditDetailActivity::class.java).putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name)
    })
}

internal fun BaseActivity.returnSelection(name: String?, icon: String?, user: Boolean) {
    setResult(Activity.RESULT_OK, Intent().apply {
        putExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME, name)
        putExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_ICON, icon)
        putExtra(SelectThingReturnKey.RETURN_EXTRA_THING_TYPE,
            if (user) SelectThingReturnKey.THING_TYPE.USER else SelectThingReturnKey.THING_TYPE.SUBREDDIT)
    })
    finish()
}
