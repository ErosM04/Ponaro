package ErosM04.ponaro.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.chickensWithDepartureBefore
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.clutchBirthDayChanged
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate
import ErosM04.ponaro.util.naturalNameComparator
import java.time.LocalDate

/** Dialog to create or edit a clutch, including confirmations for changing chick dates. */
@Composable
fun ClutchDialog(
    hens: List<Chicken>,
    initialHenId: Long?,
    onDismiss: () -> Unit,
    onSave: (Clutch) -> Unit,
    existing: Clutch? = null,
    associatedChickens: List<Chicken> = emptyList(),
    breeds: Map<Long, Breed> = emptyMap(),
    zones: Map<Long, Zone> = emptyMap(),
    includeIncubator: Boolean = true,
) {
    var selectedHenId by remember {
        mutableStateOf(if (existing != null) existing.henId else initialHenId ?: hens.firstOrNull()?.id)
    }
    var incubator by remember {
        mutableStateOf(
            if (existing != null) existing.henId == null
            else includeIncubator && initialHenId == null && hens.isEmpty(),
        )
    }
    var start by remember { mutableLongStateOf(existing?.startDay ?: LocalDate.now().toEpochDay()) }
    var customEnd by remember { mutableStateOf(existing?.endDay != null) }
    var end by remember { mutableLongStateOf(existing?.endDay ?: (LocalDate.now().toEpochDay() + 20)) }
    var eggs by remember { mutableIntStateOf(existing?.eggs ?: 0) }
    var chicks by remember { mutableIntStateOf(existing?.chicks ?: 0) }
    var pendingConfirm by remember { mutableStateOf<Clutch?>(null) }

    val hen = if (incubator) null else hens.find { it.id == selectedHenId }
    val incubatorLabel = stringResource(R.string.clutch_incubator)
    val ownerName = if (incubator) incubatorLabel else hen?.name
    val effectiveEnd = clutchEnd(start, if (customEnd) end else null)
    val clutchFormat = stringResource(R.string.clutch_title_format)
    val maxDialogHeight = LocalConfiguration.current.screenHeightDp.dp * 0.8f

    val pending = pendingConfirm
    if (pending != null) {
        val newBirthDate = clutchEnd(pending.startDay, pending.endDay)
        val afterDeparture = chickensWithDepartureBefore(associatedChickens, newBirthDate)
        val changesDeparture = afterDeparture.isNotEmpty()
        val listedChicks = associatedChickens.sortedWith(naturalNameComparator { it.name })
        val formattedBirthDate = formatDate(newBirthDate)
        val dialogText = stringResource(
            if (changesDeparture) R.string.clutch_birth_dates_text_departure
            else R.string.clutch_birth_dates_text,
            formattedBirthDate,
        )
        val dateStart = dialogText.indexOf(formattedBirthDate)
        val annotatedText = AnnotatedString(
            text = dialogText,
            spanStyles = if (dateStart >= 0) {
                listOf(
                    AnnotatedString.Range(
                        SpanStyle(fontWeight = FontWeight.Bold),
                        dateStart,
                        dateStart + formattedBirthDate.length,
                    ),
                )
            } else {
                emptyList()
            },
        )
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            modifier = Modifier.heightIn(max = maxDialogHeight),
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    stringResource(
                        if (changesDeparture) R.string.clutch_birth_dates_title_departure
                        else R.string.clutch_birth_dates_title,
                    ),
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(annotatedText)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listedChicks.forEach { chick ->
                            ChickTile(
                                chicken = chick,
                                breed = breeds[chick.breedId],
                                zone = zones[chick.zoneId],
                                newBirthDate = newBirthDate,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.comp_confirm),
                    onClick = {
                        onSave(pending)
                        onDismiss()
                    },
                )
            },
            dismissButton = {
                DialogDismissButton(
                    text = stringResource(R.string.comp_cancel),
                    onClick = { pendingConfirm = null },
                )
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(if (existing == null) R.string.clutch_new else R.string.clutch_edit)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (hens.size > 1 || includeIncubator) {
                    val options = hens.map { it.name } + if (includeIncubator) listOf(incubatorLabel) else emptyList()
                    PickerField(
                        label = stringResource(R.string.clutch_hen_label),
                        selected = ownerName ?: stringResource(R.string.clutch_choose),
                        options = options,
                        onSelect = { index ->
                            if (index < hens.size) {
                                selectedHenId = hens[index].id
                                incubator = false
                            } else {
                                selectedHenId = null
                                incubator = true
                            }
                        },
                        optionLeading = { index ->
                            val optionHen = hens.getOrNull(index)
                            if (optionHen != null) ChickenAvatarSmall(optionHen)
                            else if (includeIncubator && index == hens.size) IncubatorAvatarSmall()
                        },
                        selectedLeading = when {
                            incubator && includeIncubator -> ({ IncubatorAvatarSmall() })
                            hen != null -> ({ ChickenAvatarSmall(hen) })
                            else -> null
                        },
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringResource(R.string.clutch_hen_label_colon), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            hen?.name ?: stringResource(R.string.clutch_none),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (ownerName != null) {
                    Text(
                        clutchName(ownerName, start, effectiveEnd, clutchFormat),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val defaultLabel = stringResource(R.string.clutch_21_days)
                    val customLabel = stringResource(R.string.clutch_custom)
                    listOf(false to defaultLabel, true to customLabel).forEach { (isCustom, label) ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (customEnd == isCustom) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { customEnd = isCustom },
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (customEnd == isCustom) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                DateField(
                    label = stringResource(R.string.clutch_start),
                    epochDay = start,
                    onPick = { start = it },
                )
                if (customEnd) {
                    DateField(
                        label = stringResource(R.string.clutch_end),
                        epochDay = end,
                        onPick = { end = it },
                    )
                }
                if (!customEnd) {
                    Text(
                        stringResource(R.string.clutch_end_date, formatDate(effectiveEnd)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CounterField(
                        label = stringResource(R.string.clutch_eggs_label),
                        value = eggs,
                        onChange = { eggs = it },
                        modifier = Modifier.weight(1f),
                    )
                    CounterField(
                        label = stringResource(R.string.clutch_chicks_label),
                        value = chicks,
                        onChange = { chicks = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(R.string.clutch_save),
                enabled = incubator || selectedHenId != null,
                onClick = {
                    val ownerId = if (incubator) null else selectedHenId ?: return@DialogConfirmButton
                    val updated = Clutch(
                        id = existing?.id ?: 0,
                        henId = ownerId,
                        startDay = start,
                        endDay = if (customEnd) end.coerceAtLeast(start) else null,
                        eggs = eggs,
                        chicks = chicks,
                    )
                    if (existing != null && associatedChickens.isNotEmpty() &&
                        clutchBirthDayChanged(existing, updated)
                    ) {
                        pendingConfirm = updated
                    } else {
                        onSave(updated)
                        onDismiss()
                    }
                },
            )
        },
        dismissButton = { DialogDismissButton(stringResource(R.string.clutch_cancel), onDismiss) },
    )
}
