package ml.docilealligator.infinityforreddit.fragments

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CustomThemeListingActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CustomThemeOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeViewModel
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.OnlineCustomThemeMetadata
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.ui.components.*
import retrofit2.Retrofit

class CustomThemeListingFragment : Fragment() {
    companion object {
        const val EXTRA_IS_ONLINE = "EIO"
    }

    @Inject @field:Named("online_custom_themes") lateinit var onlineCustomThemesRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var customThemeWrapper: CustomThemeWrapper
    @Inject @field:Named("light_theme") lateinit var lightThemeSharedPreferences: SharedPreferences
    @Inject @field:Named("dark_theme") lateinit var darkThemeSharedPreferences: SharedPreferences
    @Inject @field:Named("amoled_theme") lateinit var amoledThemeSharedPreferences: SharedPreferences
    @Inject lateinit var executor: Executor

    lateinit var customThemeViewModel: CustomThemeViewModel
    private val listing = ListingState()
    private val online get() = arguments?.getBoolean(EXTRA_IS_ONLINE) == true
    private var presenter: ThemePresenter? = null
    private val edits = mutableStateMapOf<Int, ThemeEdit>()
    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        val index = data.getIntExtra(CustomizeThemeActivity.RETURN_EXTRA_INDEX_IN_THEME_LIST, -1)
        val name = data.getStringExtra(CustomizeThemeActivity.RETURN_EXTRA_THEME_NAME) ?: return@registerForActivityResult
        val primary = data.getStringExtra(CustomizeThemeActivity.RETURN_EXTRA_PRIMARY_COLOR) ?: return@registerForActivityResult
        val theme = presenter?.rows?.getOrNull(index) ?: return@registerForActivityResult
        theme.name = name
        theme.colorPrimary = primary
        edits[theme.id] = ThemeEdit(name, primary)
    }

    fun getCustomizeThemeActivityResultLauncher(): ActivityResultLauncher<Intent>? = if (online) launcher else null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as CustomThemeListingActivity
        (host.application as Infinity).appComponent.inject(this)
        val factory = if (online) {
            CustomThemeViewModel.Factory(executor, onlineCustomThemesRetrofit, redditDataRoomDatabase)
        } else CustomThemeViewModel.Factory(redditDataRoomDatabase)
        customThemeViewModel = ViewModelProvider(this, factory)[CustomThemeViewModel::class.java]
        val pages = if (online) ThemePresenter() else null
        presenter = pages
        return host.listingView(customThemeWrapper, listing) {
            if (pages == null) LocalThemes(host) else OnlineThemes(host, pages)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pages = presenter ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                customThemeViewModel.onlineCustomThemeMetadata.asFlow().collectLatest(pages::collectFrom)
            }
        }
    }

    override fun onDestroyView() {
        presenter = null
        super.onDestroyView()
    }

    @Composable
    private fun LocalThemes(host: CustomThemeListingActivity) {
        val defaults = remember(host) { CustomThemeWrapper.getPredefinedThemes(host) }
        val saved by checkNotNull(customThemeViewModel.allCustomThemes).observeAsState()
        val custom = remember(saved, defaults) {
            saved.orEmpty().filterNot { theme ->
                defaults.firstOrNull { it.name == theme.name }?.let { it.getJSONModel() == theme.getJSONModel() } == true
            }
        }
        host.ListingColumn(listing, fab = true) {
            item("predefined", "header") { ListingHeader(stringResource(R.string.predefined_themes)) }
            items(defaults, key = { "predefined:" + it.name }, contentType = { "predefined" }) { theme ->
                val add = { createTheme(theme.name, predefined = true) }
                ThemeRow(theme.name, Color(theme.colorPrimary), add, add)
            }
            if (custom.isNotEmpty()) {
                item("custom", "header") { ListingHeader(stringResource(R.string.user_themes)) }
                items(custom, key = { "custom:" + it.name }, contentType = { "custom" }) { theme ->
                    ThemeRow(theme.name, Color(theme.colorPrimary), { options(theme.name) },
                        { createTheme(theme.name) }, { host.shareTheme(theme) })
                }
            }
        }
    }

    @Composable
    private fun OnlineThemes(host: CustomThemeListingActivity, pages: ThemePresenter) {
        val state by pages.loadStateFlow.collectAsStateWithLifecycle()
        val rows = pages.rows
        val loading = state?.refresh is LoadState.Loading || state == null
        KontinuumPullToRefreshBox(loading && rows.isNotEmpty(), pages::refresh) {
            host.ListingColumn(listing, fab = true) {
                if (rows.isEmpty()) {
                    item("status", "status") {
                        val size = Modifier.fillParentMaxSize()
                        when {
                            loading -> KontinuumLoadingView(size)
                            state?.refresh is LoadState.Error ->
                                KontinuumErrorView(stringResource(R.string.something_went_wrong), pages::retry, size)
                            else -> KontinuumEmptyView(stringResource(R.string.no_data_received), size)
                        }
                    }
                } else {
                    items(rows.size, key = { "$it:" + rows[it].id }, contentType = { "online" }) { index ->
                        val theme = rows[index]
                        LaunchedEffect(pages, theme) {
                            if (index < pages.size) pages[index]
                        }
                        val edit = edits[theme.id]
                        val name = edit?.name ?: theme.name
                        val fallback = MaterialTheme.colorScheme.primary
                        val color = try {
                            Color(android.graphics.Color.parseColor(edit?.primary ?: theme.colorPrimary))
                        } catch (_: IllegalArgumentException) {
                            fallback
                        }
                        ThemeRow(name, color, { options(name, theme, index) },
                            { createTheme(name, metadata = theme) }, { host.shareTheme(theme) })
                    }
                    when {
                        state?.append is LoadState.Loading -> item("loading", "progress") {
                            KontinuumLoadingView(Modifier.fillMaxWidth().height(72.dp))
                        }
                        state?.append is LoadState.Error || state?.refresh is LoadState.Error -> item("error", "error") {
                            KontinuumErrorView(stringResource(R.string.something_went_wrong), pages::retry)
                        }
                    }
                }
            }
        }
    }

    private fun createTheme(name: String, predefined: Boolean = false, metadata: OnlineCustomThemeMetadata? = null) {
        startActivity(Intent(requireContext(), CustomizeThemeActivity::class.java).apply {
            putExtra(CustomizeThemeActivity.EXTRA_THEME_NAME, name)
            putExtra(CustomizeThemeActivity.EXTRA_CREATE_THEME, true)
            putExtra(CustomizeThemeActivity.EXTRA_IS_PREDEFIINED_THEME, predefined)
            if (metadata != null) putExtra(CustomizeThemeActivity.EXTRA_ONLINE_CUSTOM_THEME_METADATA, metadata)
        })
    }

    private fun options(name: String, metadata: OnlineCustomThemeMetadata? = null, index: Int = -1) {
        if (parentFragmentManager.isStateSaved) return
        CustomThemeOptionsBottomSheetFragment().apply {
            arguments = Bundle().apply {
                putString(CustomThemeOptionsBottomSheetFragment.EXTRA_THEME_NAME, name)
                if (metadata != null) {
                    putParcelable(CustomThemeOptionsBottomSheetFragment.EXTRA_ONLINE_CUSTOM_THEME_METADATA, metadata)
                    putInt(CustomThemeOptionsBottomSheetFragment.EXTRA_INDEX_IN_THEME_LIST, index)
                }
            }
        }.show(parentFragmentManager, null)
    }
}

@Immutable
private data class ThemeEdit(val name: String, val primary: String)

private class ThemePresenter : PagingDataPresenter<OnlineCustomThemeMetadata>() {
    var rows by mutableStateOf<List<OnlineCustomThemeMetadata>>(emptyList())
        private set

    override suspend fun presentPagingDataEvent(event: PagingDataEvent<OnlineCustomThemeMetadata>) {
        rows = snapshot().items
    }
}

@Composable
private fun ThemeRow(name: String, primary: Color, open: () -> Unit, add: () -> Unit, share: (() -> Unit)? = null) {
    ListItem(
        modifier = Modifier.combinedClickable(onClick = open, onLongClick = open),
        headlineContent = { Text(name) },
        leadingContent = { Box(Modifier.size(36.dp).background(primary, CircleShape)) },
        trailingContent = {
            Row {
                ListingAction(R.drawable.ic_add_day_night_24dp, R.string.customize_theme_activity_create_theme_label, add)
                if (share != null) ListingAction(R.drawable.ic_share_day_night_24dp, R.string.share, share)
            }
        },
    )
}
