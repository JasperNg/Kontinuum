package ml.docilealligator.infinityforreddit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ml.docilealligator.infinityforreddit.R

/** Terminal callbacks are mutually exclusive. The caller removes the dialog on either path. */
@Composable
fun KontinuumAlertDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = stringResource(R.string.ok),
    onConfirm: () -> Unit = onDismissRequest,
    dismissLabel: String? = null,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        title = { Text(title) },
        text = content,
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                ),
            ) { Text(confirmLabel) }
        },
        dismissButton = dismissLabel?.let { { TextButton(onClick = onDismissRequest) { Text(it) } } },
    )
}

@Composable
fun KontinuumConfirmDialog(
    title: String,
    message: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = stringResource(R.string.confirm),
    dismissLabel: String = stringResource(R.string.cancel),
    destructive: Boolean = false,
) {
    KontinuumAlertDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        confirmLabel = confirmLabel,
        dismissLabel = dismissLabel,
        destructive = destructive,
        onConfirm = onConfirm,
    ) {
        Text(message, Modifier.verticalScroll(rememberScrollState()))
    }
}

/** Stable preference value kept separate from the localized label. */
@Immutable
data class Choice(val value: String, val label: String, val enabled: Boolean = true)

@Composable
private fun ChoiceList(
    choices: List<Choice>,
    multiple: Boolean,
    selected: (String) -> Boolean,
    onClick: (String) -> Unit,
) {
    val distinct = remember(choices) { choices.distinctBy { it.value } }
    LazyColumn(
        Modifier.fillMaxWidth().heightIn(max = 420.dp)
            .then(if (multiple) Modifier else Modifier.selectableGroup())
    ) {
        items(distinct, key = { it.value }, contentType = { multiple }) { choice ->
            val checked = selected(choice.value)
            val action = if (multiple) {
                Modifier.toggleable(checked, enabled = choice.enabled, role = Role.Checkbox) { onClick(choice.value) }
            } else {
                Modifier.selectable(checked, enabled = choice.enabled, role = Role.RadioButton) { onClick(choice.value) }
            }
            Row(
                Modifier.fillMaxWidth().then(action).heightIn(min = 48.dp).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (multiple) Checkbox(checked, null, enabled = choice.enabled)
                else RadioButton(checked, null, enabled = choice.enabled)
                Text(choice.label, color = LocalContentColor.current.let { if (choice.enabled) it else it.copy(alpha = 0.38f) })
            }
        }
    }
}

/** Selecting a row commits immediately, like ListPreference. */
@Composable
fun KontinuumSingleChoiceDialog(
    title: String,
    choices: List<Choice>,
    selected: String?,
    onDismissRequest: () -> Unit,
    onSelect: (String) -> Unit,
) {
    KontinuumAlertDialog(title, onDismissRequest, confirmLabel = stringResource(R.string.cancel)) {
        ChoiceList(choices, multiple = false, selected = { it == selected }, onClick = onSelect)
    }
}

@Composable
fun KontinuumMultiChoiceDialog(
    title: String,
    choices: List<Choice>,
    selected: Set<String>,
    onDismissRequest: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    // ArrayList is Bundle-saveable. Replace the list so toggles invalidate the rows.
    var draft by rememberSaveable(selected) { mutableStateOf(ArrayList(selected)) }
    val checkedValues = remember(draft) { draft.toSet() }
    KontinuumAlertDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        dismissLabel = stringResource(R.string.cancel),
        onConfirm = { onConfirm(draft.toSet()) },
    ) {
        ChoiceList(choices, multiple = true, selected = { it in checkedValues }) { value ->
            draft = ArrayList(draft).apply { if (!remove(value)) add(value) }
        }
    }
}

@Composable
fun KontinuumTextInputDialog(
    title: String,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
    label: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    validate: (String) -> String? = { null },
) {
    var draft by rememberSaveable(initialValue) { mutableStateOf(initialValue) }
    val error = validate(draft)
    KontinuumAlertDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        dismissLabel = stringResource(R.string.cancel),
        confirmEnabled = error == null,
        onConfirm = { onConfirm(draft) },
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 6,
            label = label?.let { { Text(it) } },
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
        )
    }
}

private fun Int.hexArgb() = toUInt().toString(16).padStart(8, '0').uppercase()

/** Accept RGB or ARGB hex and preserve the last valid preview while typing. */
@Composable
fun KontinuumColorPickerDialog(
    initialColor: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit,
    title: String = stringResource(R.string.color_picker),
) {
    var preview by rememberSaveable(initialColor) { mutableIntStateOf(initialColor) }
    var hex by rememberSaveable(initialColor) { mutableStateOf(initialColor.hexArgb()) }
    val valid = hex.length == 6 || hex.length == 8
    KontinuumAlertDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        dismissLabel = stringResource(R.string.cancel),
        confirmEnabled = valid,
        onConfirm = { onConfirm(preview) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Spacer(Modifier.fillMaxWidth().height(48.dp).background(Color(preview), MaterialTheme.shapes.small))
            OutlinedTextField(
                value = hex,
                onValueChange = { input ->
                    val next = input.trim().removePrefix("#")
                    if (next.length <= 8 && next.all { it in "0123456789abcdefABCDEF" }) {
                        hex = next
                        if (next.length == 8 || next.length == 6) {
                            next.padStart(8, 'F').toUIntOrNull(16)?.let { preview = it.toInt() }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("#AARRGGBB") },
                singleLine = true,
                isError = !valid,
            )
            "ARGB".forEachIndexed { index, channel ->
                val shift = (3 - index) * 8
                val value = (preview ushr shift) and 255
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(channel.toString(), Modifier.width(24.dp))
                    Slider(
                        value = value.toFloat(),
                        onValueChange = {
                            preview = (preview and (255 shl shift).inv()) or (it.roundToInt() shl shift)
                            hex = preview.hexArgb()
                        },
                        valueRange = 0f..255f,
                        modifier = Modifier.weight(1f).semantics { contentDescription = channel.toString() },
                    )
                    Text(value.toString(), Modifier.widthIn(min = 32.dp))
                }
            }
        }
    }
}
