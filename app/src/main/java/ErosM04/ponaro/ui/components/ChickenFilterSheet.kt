package ErosM04.ponaro.ui.components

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
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.ChickenFilters
import ErosM04.ponaro.data.FILTER_NO_ID
import ErosM04.ponaro.data.FilterResult
import ErosM04.ponaro.data.SexFilter
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.decodeChickenFilters
import ErosM04.ponaro.data.encode
import ErosM04.ponaro.data.monthsLabel
import ErosM04.ponaro.ui.theme.PonaroShape
import kotlin.math.roundToInt

/** Salva e ripristina i filtri codificandoli in una stringa. */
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

/** Bottom sheet con tutti i filtri applicabili all'elenco delle galline. */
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
