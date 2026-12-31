@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors

/** Pass the same scrollBehavior to the bar. Apply the returned padding once to screen content. */
@Composable
fun KontinuumScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    scrollBehavior: TopAppBarScrollBehavior? = null,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scroll = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
    Scaffold(
        modifier = modifier.then(scroll).imePadding(),
        topBar = topBar,
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}

@Composable
private fun barColors(): TopAppBarColors {
    val colors = LocalKontinuumColors.current
    return TopAppBarDefaults.topAppBarColors(
        containerColor = colors.toolbar,
        scrolledContainerColor = colors.toolbar,
        titleContentColor = colors.onToolbar,
        navigationIconContentColor = colors.onToolbar,
        actionIconContentColor = colors.onToolbar,
    )
}

@Composable
private fun BackButton(onBack: (() -> Unit)?) {
    if (onBack != null) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_arrow_back_24dp), stringResource(R.string.action_back_content_description))
        }
    }
}

@Composable
fun KontinuumTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    navigationIcon: @Composable () -> Unit = { BackButton(onBack) },
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        colors = barColors(),
        windowInsets = windowInsets,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun KontinuumLargeTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    navigationIcon: @Composable () -> Unit = { BackButton(onBack) },
    actions: @Composable RowScope.() -> Unit = {},
) {
    LargeTopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        colors = barColors(),
        windowInsets = windowInsets,
        scrollBehavior = scrollBehavior,
    )
}

/** Inline controlled search. Use WindowInsets(0) when hosted below an inset-aware bar. */
@Composable
fun KontinuumSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.search),
    onBack: (() -> Unit)? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
) {
    val focus = LocalFocusManager.current
    val latestQuery by rememberUpdatedState(query)
    val latestSearch by rememberUpdatedState(onSearch)
    val submit = remember(focus) {
        {
            focus.clearFocus()
            latestSearch(latestQuery)
        }
    }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().windowInsetsPadding(windowInsets).padding(12.dp),
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
        ),
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            if (onBack != null) BackButton(onBack) else IconButton(onClick = submit) {
                Icon(painterResource(R.drawable.ic_search_day_night_24dp), stringResource(R.string.search))
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                Icon(painterResource(R.drawable.ic_close_24dp), stringResource(R.string.post_filter_clear_display_filters))
            }
        },
        keyboardOptions = remember { KeyboardOptions(imeAction = ImeAction.Search) },
        keyboardActions = remember(submit) { KeyboardActions(onSearch = { submit() }) },
    )
}

/** Material supplies the drag handle and consumes sheet insets. Disable scrolling for lazy content. */
@Composable
fun KontinuumModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { BottomSheetDefaults.windowInsets },
    ) {
        val scroll = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(Modifier.fillMaxWidth().then(scroll).padding(bottom = 12.dp)) {
            if (title != null) {
                Text(title, Modifier.padding(horizontal = 24.dp, vertical = 12.dp), style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

@Composable
fun KontinuumSheetActionItem(
    title: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        destructive -> scheme.error
        else -> scheme.onSurface
    }
    ListItem(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        leadingContent = { Icon(painterResource(icon), null, tint = tint) },
        headlineContent = { Text(title, color = tint) },
        supportingContent = subtitle?.let { { Text(it, color = if (enabled) scheme.onSurfaceVariant else tint) } },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    )
}
