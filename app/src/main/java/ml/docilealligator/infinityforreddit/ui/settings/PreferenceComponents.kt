package ml.docilealligator.infinityforreddit.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.ui.components.Choice
import ml.docilealligator.infinityforreddit.ui.components.KontinuumMultiChoiceDialog
import ml.docilealligator.infinityforreddit.ui.components.KontinuumSingleChoiceDialog
import ml.docilealligator.infinityforreddit.ui.components.KontinuumTextInputDialog

/**
 * Pass Scaffold padding as contentPadding. Use item(key = preferenceKey, contentType = "switch")
 * etc. for dynamic sections so saved dialog state follows its preference when rows move.
 */
@Composable
fun PreferenceScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    state: LazyListState = rememberLazyListState(),
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().consumeWindowInsets(contentPadding).windowInsetsPadding(windowInsets),
        state = state,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
fun PreferenceCategoryHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier.semantics { heading() }.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun PreferenceItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val click = if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier
    ListItem(
        modifier = modifier.then(click).alpha(if (enabled) 1f else 0.38f),
        headlineContent = { Text(title) },
        supportingContent = summary?.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
        leadingContent = icon?.let { { Icon(painterResource(it), null) } },
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
fun SwitchPreferenceItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    PreferenceItem(
        title,
        modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        summary, icon, enabled,
        trailingContent = { Switch(checked, onCheckedChange = null, enabled = enabled) },
    )
}

/** Keep value in screen state during the drag and persist it once in onValueChangeFinished. */
@Composable
fun SliderPreferenceItem(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    valueLabel: (Float) -> String = { it.toString() },
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val current = if (value.isFinite()) value.coerceIn(valueRange) else valueRange.start
    Column(modifier) {
        PreferenceItem(title, summary = summary, icon = icon, enabled = enabled, trailingContent = {
            Text(valueLabel(current), style = MaterialTheme.typography.labelLarge)
        })
        Slider(
            value = current,
            onValueChange = onValueChange,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { contentDescription = title },
            enabled = enabled,
            valueRange = valueRange,
            steps = steps.coerceAtLeast(0),
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}

@Composable
private fun DialogPreference(
    title: String,
    modifier: Modifier,
    summary: String?,
    @DrawableRes icon: Int?,
    enabled: Boolean,
    dialog: @Composable (close: () -> Unit) -> Unit,
) {
    var open by rememberSaveable(enabled) { mutableStateOf(false) }
    PreferenceItem(title, modifier, summary, icon, enabled, onClick = { open = true })
    if (open && enabled) dialog { open = false }
}

@Composable
fun ListPreferenceItem(
    title: String,
    choices: List<Choice>,
    value: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val label = remember(choices, value) { choices.firstOrNull { it.value == value }?.label }
    DialogPreference(title, modifier, summary ?: label, icon, enabled && choices.isNotEmpty()) { close ->
        KontinuumSingleChoiceDialog(title, choices, value, close) {
            close()
            if (it != value) onValueChange(it)
        }
    }
}

@Composable
fun MultiSelectPreferenceItem(
    title: String,
    choices: List<Choice>,
    values: Set<String>,
    onValueChange: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val labels = remember(choices, values) {
        choices.filter { it.value in values }.joinToString { it.label }
    }
    DialogPreference(title, modifier, summary ?: labels, icon, enabled && choices.isNotEmpty()) { close ->
        KontinuumMultiChoiceDialog(title, choices, values, close) {
            close()
            if (it != values) onValueChange(it)
        }
    }
}

@Composable
fun EditTextPreferenceItem(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = value,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    validate: (String) -> String? = { null },
) {
    DialogPreference(title, modifier, summary, icon, enabled) { close ->
        KontinuumTextInputDialog(
            title = title,
            initialValue = value,
            onDismissRequest = close,
            onConfirm = {
                close()
                if (it != value) onValueChange(it)
            },
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            validate = validate,
        )
    }
}

@Composable
fun PreferenceNavigationItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    PreferenceItem(
        title, modifier, summary, icon, enabled,
        trailingContent = {
            val rotation = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 90f else -90f
            Icon(painterResource(R.drawable.ic_keyboard_arrow_down_24dp), null, Modifier.rotate(rotation))
        },
        onClick = onClick,
    )
}
