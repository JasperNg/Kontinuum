package ml.docilealligator.infinityforreddit.settings

import android.content.res.Configuration
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.adapters.SettingsSearchAdapter
import ml.docilealligator.infinityforreddit.ui.components.KontinuumEmptyView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumLoadingView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumSearchBar
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem

class SettingsSearchFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): ComposeView {
        val host = requireActivity() as SettingsActivity
        return host.settingsContent {
            SettingsSearchScreen(Modifier, useViewControls = true, onOpen = ::openSettingsItem)
        }
    }

    private fun openSettingsItem(item: SettingsSearchItem) {
        val host = activity as? SettingsActivity ?: return
        val manager = parentFragmentManager
        if (manager.isStateSaved) return
        if (item.fragmentClass == MainPreferenceFragment::class.java) {
            // The root is reused. Deliver the scroll exactly when the pop restores its view.
            item.key?.let { key ->
                manager.registerFragmentLifecycleCallbacks(object : FragmentManager.FragmentLifecycleCallbacks() {
                    override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, state: Bundle?) {
                        if (f is MainPreferenceFragment) {
                            fm.unregisterFragmentLifecycleCallbacks(this)
                            f.scrollToPreference(key)
                        }
                    }
                }, false)
            }
            manager.popBackStack(null as String?, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        } else {
            val destination = manager.fragmentFactory.instantiate(host.classLoader, item.fragmentClass.name)
            destination.arguments = SettingsScreenArgs.withScrollTarget(null, item.key)
            host.navigateToSettingsFragment(destination, item.fragmentTitle)
        }
    }

    override fun onDestroyView() {
        view?.let {
            it.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(it.windowToken, 0)
        }
        super.onDestroyView()
    }
}

/** Preserve the activity's locale override without holding the activity during the XML parse. */
@Composable
private fun rememberSettingsIndex(): List<SettingsSearchItem>? {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val registry = SettingsSearchRegistry.getInstance()
    val source = remember(context, configuration) {
        val localized = context.createConfigurationContext(Configuration(configuration))
        flow {
            val items = try {
                registry.itemsFor(localized)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                Log.e("SettingsSearchFragment", "Could not index preferences", e)
                emptyList()
            }
            emit(items)
        }.flowOn(Dispatchers.IO)
    }
    return key(source) {
        val cached = remember(source) { registry.cachedItems(context) }
        source.collectAsStateWithLifecycle(initialValue = cached).value
    }
}

@Composable
fun SettingsSearchScreen(modifier: Modifier = Modifier, onOpen: (SettingsSearchItem) -> Unit) {
    SettingsSearchScreen(modifier, useViewControls = false, onOpen = onOpen)
}

@Composable
private fun SettingsSearchScreen(
    modifier: Modifier,
    useViewControls: Boolean,
    onOpen: (SettingsSearchItem) -> Unit,
) {
    val index = rememberSettingsIndex()
    var query by rememberSaveable { mutableStateOf("") }
    val state = rememberLazyListState()
    // The current Fragment exposes a real EditText and RecyclerView to view-based callers.
    // The Compose activity can omit this bridge and use the same index and state directly.
    val open by rememberUpdatedState(onOpen)
    val adapter = remember(useViewControls, index) {
        if (useViewControls) SettingsSearchAdapter { item -> open(item) }.apply { filter(query) } else null
    }
    val results = remember(index, query, adapter) {
        if (adapter == null) index.orEmpty().matching(query) else emptyList()
    }
    val changeQuery: (String) -> Unit = {
        query = it
        adapter?.filter(it)
        if (adapter == null) state.requestScrollToItem(0)
    }
    Column(modifier.fillMaxSize().imePadding()) {
        if (!useViewControls) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(focus) { focus.requestFocus() }
            KontinuumSearchBar(
                query, onQueryChange = changeQuery, onSearch = {},
                modifier = Modifier.focusRequester(focus),
                placeholder = stringResource(R.string.settings_search_hint),
                windowInsets = WindowInsets(0),
            )
        } else {
            FragmentSearchField(query, changeQuery)
        }
        when {
            index == null -> KontinuumLoadingView(label = stringResource(R.string.settings_search_loading))
            (adapter?.itemCount ?: results.size) == 0 -> {
                KontinuumEmptyView(stringResource(R.string.settings_search_no_results))
            }
            adapter != null -> AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    RecyclerView(context).apply {
                        id = R.id.recycler_view_settings_search_fragment
                        layoutManager = LinearLayoutManager(context)
                    }
                },
                update = { if (it.adapter !== adapter) it.adapter = adapter },
            )
            else -> LazyColumn(state = state) {
                items(
                    results,
                    key = { it.breadcrumb + "\u0000" + it.fragmentClass.name + "\u0000" + (it.key ?: it.title) },
                    contentType = { "setting" },
                ) { item ->
                    PreferenceItem(item.title, summary = item.breadcrumb, onClick = { onOpen(item) })
                }
            }
        }
    }
}

private fun List<SettingsSearchItem>.matching(query: String): List<SettingsSearchItem> {
    val term = query.trim().lowercase(Locale.ROOT)
    if (term.isEmpty()) return this
    val (titles, others) = filter { term in it.searchHaystack }.partition { term in it.titleLower }
    return titles + others
}

@Composable
private fun FragmentSearchField(query: String, onQueryChange: (String) -> Unit) {
    val onChange by rememberUpdatedState(onQueryChange)
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerHighest,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search_day_night_24dp), null, Modifier.padding(16.dp))
            AndroidView(
                modifier = Modifier.weight(1f),
                factory = { context ->
                    EditText(context).apply {
                        id = R.id.search_edit_text_settings_search_fragment
                        background = null
                        setHint(R.string.settings_search_hint)
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                        setSingleLine()
                        imeOptions = EditorInfo.IME_ACTION_SEARCH
                        setText(query)
                        doAfterTextChanged { onChange(it?.toString().orEmpty()) }
                        post {
                            if (isAttachedToWindow && requestFocus()) {
                                context.getSystemService(InputMethodManager::class.java)?.showSoftInput(this, 0)
                            }
                        }
                    }
                },
                update = {
                    it.setTextColor(colors.onSurface.toArgb())
                    it.setHintTextColor(colors.onSurfaceVariant.toArgb())
                    if (it.text.toString() != query) it.setText(query)
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(painterResource(R.drawable.ic_close_24dp), stringResource(R.string.post_filter_clear_display_filters))
                }
            }
        }
    }
}
