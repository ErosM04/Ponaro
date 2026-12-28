package ErosM04.ponaro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.formatDate
import java.time.LocalDate

/** Caps [value] to [limit] characters and calls [onLimit] when something was dropped. */
fun limitText(value: String, limit: Int, onChange: (String) -> Unit, onLimit: () -> Unit) {
    if (value.length > limit) {
        onLimit()
        onChange(value.take(limit))
    } else {
        onChange(value)
    }
}

/** Free-text field with previously used suggestions filtered while typing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionField(
    value: String,
    suggestions: List<String>,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, suggestions) {
        if (value.isBlank()) suggestions
        else suggestions.filter { it.contains(value.trim(), ignoreCase = true) }
    }
    val showMenu = expanded && filtered.isNotEmpty()
    ExposedDropdownMenuBox(
        expanded = showMenu,
        onExpandedChange = { if (suggestions.isNotEmpty()) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = label,
            placeholder = placeholder,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(showMenu) },
            shape = PonaroShape,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true)
                .fillMaxWidth(),
        )
        if (filtered.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { expanded = false },
            ) {
                filtered.forEach { suggestion ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                suggestion,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                            )
                        },
                        onClick = {
                            onValueChange(suggestion)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

/** Dropdown menu for choosing an item from a list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionLeading: (@Composable (Int) -> Unit)? = null,
    selectedLeading: (@Composable () -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            leadingIcon = selectedLeading,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = PonaroShape,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)) },
                    leadingIcon = optionLeading?.let { leading -> { leading(index) } },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Date field with a date picker and optional clearing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    epochDay: Long?,
    onPick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
) {
    var showPicker by remember { mutableStateOf(false) }
    Surface(
        shape = PonaroShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = Color.Transparent,
        modifier = modifier,
        onClick = { showPicker = true },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    epochDay?.let { formatDate(it) } ?: stringResource(R.string.comp_not_specified),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (onClear != null && epochDay != null) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.comp_clear)) }
            }
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }

    if (showPicker) {
        val state = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = (epochDay ?: LocalDate.now().toEpochDay()) * 86_400_000L,
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            shape = PonaroShape,
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.comp_confirm),
                    onClick = {
                        state.selectedDateMillis?.let { onPick(it / 86_400_000L) }
                        showPicker = false
                    },
                )
            },
            dismissButton = {
                DialogDismissButton(stringResource(R.string.comp_cancel), onClick = { showPicker = false })
            },
        ) {
            DatePicker(state = state)
        }
    }
}

/** Numeric counter with minus and plus buttons. */
@Composable
fun CounterField(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PonaroShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value.toString(), style = MaterialTheme.typography.titleMedium)
            }
            IconButton(
                onClick = { onChange((value - 1).coerceAtLeast(0)) },
                enabled = value > 0,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.comp_decrease_label, label), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { onChange(value + 1) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.comp_increase_label, label), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Form section box with a title and content. */
@Composable
fun FormSection(
    title: String,
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                headerTrailing?.invoke()
            }
            content()
        }
    }
}
