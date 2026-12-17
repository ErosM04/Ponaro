package ErosM04.ponaro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin as OutlinedPushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.theme.FemaleRose
import ErosM04.ponaro.ui.theme.MaleBlue
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.zoneColor
import ErosM04.ponaro.util.formatDate
import ErosM04.ponaro.util.shortAgeLabel
import java.time.LocalDate

/** Settings entry point shown in every main screen's app bar. */
@Composable
fun SettingsIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(Icons.Rounded.Settings, contentDescription = "Impostazioni")
    }
}

/** App bar toggle that opens or closes the search field. */
@Composable
fun SearchIconButton(active: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            if (active) Icons.Rounded.Close else Icons.Rounded.Search,
            contentDescription = if (active) "Chiudi ricerca" else "Cerca",
        )
    }
}

/** Search field shared by every list screen; the X clears the query and the filter. */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Svuota ricerca")
                }
            }
        },
        shape = PonaroShape,
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
    )
}

/** True when [name] matches the current search text. */
fun matchesSearch(name: String, query: String): Boolean =
    query.isBlank() || name.contains(query.trim(), ignoreCase = true)

/** Centered message shown when a search has no matches. */
@Composable
fun NoSearchResults(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SexBadge(sex: Sex?, modifier: Modifier = Modifier) {
    val (color, content) = when (sex) {
        Sex.MALE -> MaleBlue to "♂"
        Sex.FEMALE -> FemaleRose to "♀"
        null -> MaterialTheme.colorScheme.onSurfaceVariant to "?"
    }
    Surface(
        modifier = modifier.size(28.dp),
        shape = CircleShape,
        color = color.copy(alpha = 0.16f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            val symbolSize = if (sex == null) 18.sp else 22.sp
            // The serif glyphs sit slightly low inside the circle.
            val offsetY = when (sex) {
                Sex.MALE -> (-4).dp
                Sex.FEMALE -> (-2).dp
                null -> 0.dp
            }
            Text(
                content,
                modifier = Modifier.offset(y = offsetY),
                style = TextStyle(
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = symbolSize,
                    lineHeight = symbolSize,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
            )
        }
    }
}

@Composable
fun AgeBadge(birthDay: Long?, modifier: Modifier = Modifier) {
    val label = shortAgeLabel(birthDay)
    Surface(
        modifier = modifier.height(28.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Rounded.Cake,
                contentDescription = "Età",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(15.dp),
            )
            Text(
                label,
                style = if (label == "?") {
                    MaterialTheme.typography.labelMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EggBadge(laysEggs: Boolean, modifier: Modifier = Modifier) {
    val color = if (laysEggs) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Surface(
        modifier = modifier.size(28.dp),
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Egg, contentDescription = if (laysEggs) "Fa uova" else "Non fa uova", tint = color, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
fun ZoneBadge(zone: Zone?, modifier: Modifier = Modifier) {
    val color = zone?.let { zoneColor(it.colorIndex) } ?: MaterialTheme.colorScheme.outline
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(
                zone?.name ?: "Nessuna zona",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
            )
        }
    }
}

/** Caps [value] to [limit] characters and calls [onLimit] when something was dropped. */
fun limitText(value: String, limit: Int, onChange: (String) -> Unit, onLimit: () -> Unit) {
    if (value.length > limit) {
        onLimit()
        onChange(value.take(limit))
    } else {
        onChange(value)
    }
}

/** Coloured zone header used by Home and Forno when sorting by zone. */
@Composable
fun ZoneHeaderTile(
    zone: Zone?,
    count: Int,
    hidden: Boolean,
    onToggle: () -> Unit,
    pinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
) {
    val container = zone?.let { zoneColor(it.colorIndex) } ?: MaterialTheme.colorScheme.surfaceVariant
    val content = when {
        zone == null -> MaterialTheme.colorScheme.onSurfaceVariant
        container.luminance() > 0.3f -> Color(0xFF2A1B12)
        else -> Color.White
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (onTogglePin != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (pinned) Icons.Rounded.PushPin else Icons.Outlined.OutlinedPushPin,
                        contentDescription = if (pinned) "Togli il pin dalla zona" else "Fissa la zona in cima",
                        tint = content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                zone?.name ?: "Senza zona",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                "$count ${if (count == 1) "gallina" else "galline"}",
                style = MaterialTheme.typography.labelSmall,
                color = content,
            )
            Icon(
                if (hidden) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                contentDescription = if (hidden) "Mostra galline della zona" else "Nascondi galline della zona",
                tint = content,
            )
        }
    }
}

/** A characteristic value shown as a small chip: true, false or unknown. */
@Composable
fun CharacteristicChip(label: String, value: Boolean?) {
    val (bg, fg) = when (value) {
        true -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        false -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        null -> Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (value == null) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
    ) {
        Text(
            text = label + if (value == null) " ?" else "",
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .alpha(if (value == false) 0.7f else 1f),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            textDecoration = if (value == false) TextDecoration.LineThrough else null,
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacteristicChips(
    ovaiola: Boolean?,
    carne: Boolean?,
    ornamentale: Boolean?,
    nana: Boolean?,
    particolarita: String?,
    modifier: Modifier = Modifier,
    onlyActive: Boolean = false,
    gigante: Boolean? = null,
) {
    val values = listOf(
        "Ovaiola" to ovaiola,
        "Da carne" to carne,
        "Ornamentale" to ornamentale,
        "Nana" to nana,
        "Gigante" to gigante,
    ).filter { !onlyActive || it.second == true }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (values.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                values.forEach { (label, value) -> CharacteristicChip(label, value) }
            }
        }
        if (!particolarita.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    particolarita,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
fun TriStateField(
    label: String,
    value: Boolean?,
    onChange: (Boolean?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(true to "Sì", false to "No", null to "?").forEach { (option, text) ->
                val selected = value == option
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { onChange(option) },
                ) {
                    Text(
                        text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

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
                    epochDay?.let { formatDate(it) } ?: "Non indicata",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (onClear != null && epochDay != null) {
                TextButton(onClick = onClear) { Text("Pulisci") }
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
                    text = "Conferma",
                    onClick = {
                        state.selectedDateMillis?.let { onPick(it / 86_400_000L) }
                        showPicker = false
                    },
                )
            },
            dismissButton = {
                DialogDismissButton("Annulla", onClick = { showPicker = false })
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Elimina",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) = ConfirmDialog(
    title = AnnotatedString(title),
    text = text,
    confirmLabel = confirmLabel,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
    destructive = destructive,
)

@Composable
fun ConfirmDialog(
    title: AnnotatedString,
    text: String,
    confirmLabel: String = "Elimina",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            DialogConfirmButton(
                text = confirmLabel,
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                destructive = destructive,
            )
        },
        dismissButton = { DialogDismissButton("Annulla", onDismiss) },
    )
}

/** Error message in the red box with a copy action, shared by update and backup dialogs. */
@Composable
fun ErrorMessage(message: String) {
    val clipboard = LocalClipboardManager.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PonaroShape,
            color = MaterialTheme.colorScheme.errorContainer,
        ) {
            Text(
                message,
                modifier = Modifier
                    .heightIn(max = 330.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { clipboard.setText(AnnotatedString(message)) }) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text("Copia", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** Filled button used by every dialog, so the action always sits on a coloured box. */
@Composable
fun DialogConfirmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = PonaroShape,
        colors = if (destructive) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            ButtonDefaults.buttonColors()
        },
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DialogDismissButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick = onClick, modifier = modifier, shape = PonaroShape) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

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
                Icon(Icons.Rounded.Remove, contentDescription = "Diminuisci $label", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { onChange(value + 1) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Aumenta $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun FormSection(
    title: String,
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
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
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
fun FormRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun MiniLabel(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)
}

@Composable
fun SpacerHorizontal(width: Int) = Box(Modifier.width(width.dp))
