package ErosM04.ponaro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.ChickenFilters
import ErosM04.ponaro.data.FILTER_FOLLOW_MAX_DAY
import ErosM04.ponaro.data.FILTER_FOLLOW_MIN_DAY
import ErosM04.ponaro.data.FILTER_NO_ID
import ErosM04.ponaro.data.FilterBounds
import ErosM04.ponaro.data.FilterResult
import ErosM04.ponaro.data.SexFilter
import ErosM04.ponaro.data.TriFilter
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.decodeChickenFilters
import ErosM04.ponaro.data.encode
import ErosM04.ponaro.data.monthsLabel
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.zoneColor
import ErosM04.ponaro.util.formatDate
import kotlin.math.roundToInt

val ChickenFiltersSaver: Saver<ChickenFilters, String> = Saver(
    save = { it.encode() },
    restore = { decodeChickenFilters(it) },
)

/** Button shown to the right of the search field to open the filters. */
@Composable
fun ChickenFilterButton(active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(
        onClick = onClick,
        shape = PonaroShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (active) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
        modifier = modifier.size(56.dp),
    ) {
        Icon(
            Icons.Rounded.FilterList,
            contentDescription = if (active) "Filtri attivi" else "Filtri",
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChickenFilterSheet(
    result: FilterResult,
    breeds: Map<Long, Breed>,
    zones: Map<Long, Zone>,
    includeDeparture: Boolean,
    onChange: (ChickenFilters) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val filters = result.filters
    val bounds = result.bounds
    val zoneList = zones.values.sortedWith(
        compareBy<Zone>({ !it.pinned }, { it.pinOrder }, { it.name.lowercase() }),
    )
    val zoneOptions = listOf("Tutte le zone") + zoneList.map { it.name } + "Nessuna zona"
    val selectedZoneIndex = when (filters.zoneId) {
        null -> 0
        FILTER_NO_ID -> zoneOptions.lastIndex
        else -> zoneList.indexOfFirst { it.id == filters.zoneId }
            .let { if (it < 0) 0 else it + 1 }
    }
    val breedList = breeds.values.sortedBy { it.name.lowercase() }
    val breedOptions = listOf("Tutte le razze") + breedList.map { it.name } + "Nessuna razza"
    val selectedBreedIndex = when (filters.breedId) {
        null -> 0
        FILTER_NO_ID -> breedOptions.lastIndex
        else -> breedList.indexOfFirst { it.id == filters.breedId }
            .let { if (it < 0) 0 else it + 1 }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Filtri",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onReset, enabled = filters.isActive) {
                    Text("Azzera")
                }
            }

            FilterSection("Sesso") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        SexFilter.ANY to "Tutti",
                        SexFilter.MALE to "Maschio",
                        SexFilter.FEMALE to "Femmina",
                        SexFilter.UNKNOWN to "Sconosciuto",
                    ).forEach { (value, label) ->
                        ChoiceChip(label, filters.sex == value) {
                            onChange(filters.copy(sex = value))
                        }
                    }
                }
            }

            FilterSection("Fa uova") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf<Pair<Boolean?, String>>(
                        null to "Tutti",
                        true to "Sì",
                        false to "No",
                    ).forEach { (value, label) ->
                        ChoiceChip(label, filters.laysEggs == value) {
                            onChange(filters.copy(laysEggs = value))
                        }
                    }
                }
            }

            val selectedZone = zoneList.getOrNull(selectedZoneIndex - 1)
            PickerField(
                label = "Zona",
                selected = zoneOptions[selectedZoneIndex],
                options = zoneOptions,
                onSelect = { index ->
                    val zoneId = when (index) {
                        0 -> null
                        zoneOptions.lastIndex -> FILTER_NO_ID
                        else -> zoneList[index - 1].id
                    }
                    onChange(filters.copy(zoneId = zoneId))
                },
                modifier = Modifier.padding(vertical = 8.dp),
                optionLeading = { index ->
                    ZoneSwatch(zoneList.getOrNull(index - 1)?.colorIndex)
                },
                selectedLeading = selectedZone?.let { zone ->
                    { ZoneSwatch(zone.colorIndex) }
                },
            )

            FilterSection("Covate minime") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            onChange(filters.copy(minClutches = (filters.minClutches - 1).coerceAtLeast(0)))
                        },
                        enabled = filters.minClutches > 0,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Diminuisci covate minime")
                    }
                    Text(
                        filters.minClutches.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 32.dp),
                    )
                    FilledTonalIconButton(
                        onClick = {
                            onChange(
                                filters.copy(
                                    minClutches = (filters.minClutches + 1).coerceAtMost(bounds.maxClutches),
                                ),
                            )
                        },
                        enabled = filters.minClutches < bounds.maxClutches,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Aumenta covate minime")
                    }
                }
                Text(
                    "Massimo nella lista: ${bounds.maxClutches}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val selectedBreed = breedList.getOrNull(selectedBreedIndex - 1)
            PickerField(
                label = "Razza",
                selected = breedOptions[selectedBreedIndex],
                options = breedOptions,
                onSelect = { index ->
                    val breedId = when (index) {
                        0 -> null
                        breedOptions.lastIndex -> FILTER_NO_ID
                        else -> breedList[index - 1].id
                    }
                    onChange(filters.copy(breedId = breedId))
                },
                modifier = Modifier.padding(vertical = 8.dp),
                optionLeading = { index ->
                    breedList.getOrNull(index - 1)?.let { breed -> BreedAvatarSmall(breed) }
                },
                selectedLeading = selectedBreed?.let { breed ->
                    { BreedAvatarSmall(breed) }
                },
            )

            FilterSection("Caratteristiche") {
                TriFilterRow("Ovaiola", filters.ovaiola) { onChange(filters.copy(ovaiola = it)) }
                TriFilterRow("Da carne", filters.carne) { onChange(filters.copy(carne = it)) }
                TriFilterRow("Ornamentale", filters.ornamentale) { onChange(filters.copy(ornamentale = it)) }
                TriFilterRow("Nana", filters.nana) { onChange(filters.copy(nana = it)) }
                TriFilterRow("Gigante", filters.gigante) { onChange(filters.copy(gigante = it)) }
            }

            FilterSection("Età") {
                val maxAge = bounds.ageMaxMonths
                val minAge = (filters.ageMinMonths ?: 0).coerceIn(0, maxAge)
                val maxAgeSelected = (filters.ageMaxMonths ?: maxAge).coerceIn(minAge, maxAge)
                Text(
                    "${monthsLabel(minAge)} – ${monthsLabel(maxAgeSelected)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (maxAge > 0) {
                    RangeSlider(
                        value = minAge.toFloat()..maxAgeSelected.toFloat(),
                        onValueChange = { range ->
                            val newMin = range.start.roundToInt().coerceIn(0, maxAge)
                            val newMax = range.endInclusive.roundToInt().coerceIn(newMin, maxAge)
                            onChange(
                                filters.copy(
                                    ageMinMonths = newMin.takeIf { it > 0 },
                                    ageMaxMonths = newMax.takeIf { it < maxAge },
                                ),
                            )
                        },
                        valueRange = 0f..maxAge.toFloat(),
                        // Keep the right thumb away from the system back-gesture edge.
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
                Text(
                    "Da 0 a ${monthsLabel(maxAge)}. Le galline senza età contano come 0 mesi.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DateRangeFields(
                title = "Data di nascita",
                bounds = bounds,
                useBirth = true,
                filters = filters,
                onChange = onChange,
            )
            if (includeDeparture) {
                DateRangeFields(
                    title = "Data di dipartita",
                    bounds = bounds,
                    useBirth = false,
                    filters = filters,
                    onChange = onChange,
                )
            }

            Button(
                onClick = onDismiss,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Applica") }
        }
    }
}

@Composable
private fun ZoneSwatch(colorIndex: Int?) {
    if (colorIndex == null) return
    Box(
        Modifier
            .size(18.dp)
            .background(zoneColor(colorIndex), RoundedCornerShape(5.dp)),
    )
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = PonaroShape,
        leadingIcon = if (selected) {
            {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TriFilterRow(label: String, value: TriFilter, onChange: (TriFilter) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                TriFilter.ANY to "Tutti",
                TriFilter.YES to "Sì",
                TriFilter.NO to "No",
                TriFilter.UNKNOWN to "?",
            ).forEach { (option, text) ->
                ChoiceChip(text, value == option) { onChange(option) }
            }
        }
    }
}

@Composable
private fun DateRangeFields(
    title: String,
    bounds: FilterBounds,
    useBirth: Boolean,
    filters: ChickenFilters,
    onChange: (ChickenFilters) -> Unit,
) {
    val min = if (useBirth) bounds.birthMin else bounds.deathMin
    val max = if (useBirth) bounds.birthMax else bounds.deathMax
    val rawFrom = if (useBirth) filters.birthFrom else filters.deathFrom
    val rawTo = if (useBirth) filters.birthTo else filters.deathTo
    val from = resolveDay(rawFrom, min, max)
    val to = resolveDay(rawTo, min, max)
    val enabled = min != null && max != null
    FilterSection(title) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterDateField(
                label = "Da",
                epochDay = from,
                minDay = min,
                maxDay = max,
                defaultDay = min ?: 0L,
                enabled = enabled,
                onPick = { day ->
                    if (useBirth) {
                        val newTo = to?.let { if (it < day) day else it }
                        onChange(filters.copy(birthFrom = day, birthTo = newTo))
                    } else {
                        val fromValue = if (day == min) FILTER_FOLLOW_MIN_DAY else day
                        val newTo = if (to != null && to < day) {
                            if (day == max) FILTER_FOLLOW_MAX_DAY else day
                        } else {
                            rawTo
                        }
                        onChange(filters.copy(deathFrom = fromValue, deathTo = newTo))
                    }
                },
                onClear = {
                    if (useBirth) onChange(filters.copy(birthFrom = null))
                    else onChange(filters.copy(deathFrom = null))
                },
                modifier = Modifier.weight(1f),
            )
            FilterDateField(
                label = "A",
                epochDay = to,
                minDay = min,
                maxDay = max,
                defaultDay = max ?: 0L,
                enabled = enabled,
                onPick = { day ->
                    if (useBirth) {
                        val newFrom = from?.let { if (it > day) day else it }
                        onChange(filters.copy(birthTo = day, birthFrom = newFrom))
                    } else {
                        val toValue = if (day == max) FILTER_FOLLOW_MAX_DAY else day
                        val newFrom = if (from != null && from > day) {
                            if (day == min) FILTER_FOLLOW_MIN_DAY else day
                        } else {
                            rawFrom
                        }
                        onChange(filters.copy(deathTo = toValue, deathFrom = newFrom))
                    }
                },
                onClear = {
                    if (useBirth) onChange(filters.copy(birthTo = null))
                    else onChange(filters.copy(deathTo = null))
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun resolveDay(value: Long?, min: Long?, max: Long?): Long? = when (value) {
    FILTER_FOLLOW_MIN_DAY -> min
    FILTER_FOLLOW_MAX_DAY -> max
    else -> value
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDateField(
    label: String,
    epochDay: Long?,
    minDay: Long?,
    maxDay: Long?,
    defaultDay: Long,
    enabled: Boolean,
    onPick: (Long) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    Surface(
        shape = PonaroShape,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 1f else 0.4f),
        ),
        color = Color.Transparent,
        onClick = { if (enabled) showPicker = true },
        enabled = enabled,
        modifier = modifier.alpha(if (enabled) 1f else 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    epochDay?.let { formatDate(it) } ?: "Qualsiasi",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (enabled && epochDay != null) {
                IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Rimuovi data $label",
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Icon(
                    Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (showPicker && enabled && minDay != null && maxDay != null) {
        val selectableDates = remember(minDay, maxDay) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val day = utcTimeMillis / 86_400_000L
                    return day in minDay..maxDay
                }
            }
        }
        val initialDay = (epochDay ?: defaultDay).coerceIn(minDay, maxDay)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initialDay * 86_400_000L,
            selectableDates = selectableDates,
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
