package ErosM04.ponaro.ui.clutches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.CounterField
import ErosM04.ponaro.ui.components.DateField
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.components.PonaroSnackbar
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.clutchBirthDayChanged
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate
import java.time.LocalDate

/** Dialog to create or edit a clutch, including the confirmation for changing chick birth dates. */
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
    onBirthDateAfterDeparture: (List<Chicken>) -> Unit = {},
    snackbar: PonaroSnackbar? = null,
) {
    var henId by remember { mutableStateOf(initialHenId ?: existing?.henId ?: hens.firstOrNull()?.id) }
    var start by remember { mutableLongStateOf(existing?.startDay ?: LocalDate.now().toEpochDay()) }
    var customEnd by remember { mutableStateOf(existing?.endDay != null) }
    var end by remember { mutableLongStateOf(existing?.endDay ?: (LocalDate.now().toEpochDay() + 20)) }
    var eggs by remember { mutableIntStateOf(existing?.eggs ?: 0) }
    var chicks by remember { mutableIntStateOf(existing?.chicks ?: 0) }
    var pendingConfirm by remember { mutableStateOf<Clutch?>(null) }

    val hen = hens.find { it.id == henId }
    val effectiveEnd = clutchEnd(start, if (customEnd) end else null)
    val clutchFormat = stringResource(R.string.clutch_title_format)
    val maxDialogHeight = LocalConfiguration.current.screenHeightDp.dp * 0.8f
    val pending = pendingConfirm

    Dialog(
        onDismissRequest = { if (pendingConfirm != null) pendingConfirm = null else onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = PonaroShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight),
            ) {
                if (pending != null) {
                    val newBirthDate = clutchEnd(pending.startDay, pending.endDay)
                    val orderedChicks = associatedChickens.sortedBy { it.name.lowercase() }
                    Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                        Text(
                            stringResource(R.string.clutch_birth_dates_title),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            stringResource(R.string.clutch_birth_dates_text, formatDate(newBirthDate)),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(top = 10.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            orderedChicks.forEach { chick ->
                                ChickTile(
                                    chicken = chick,
                                    breed = breeds[chick.breedId],
                                    zone = zones[chick.zoneId],
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        ) {
                            DialogDismissButton(
                                text = stringResource(R.string.comp_cancel),
                                onClick = { pendingConfirm = null },
                            )
                            DialogConfirmButton(
                                text = stringResource(R.string.comp_confirm),
                                onClick = {
                                    onSave(pending)
                                    onDismiss()
                                },
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                        Text(
                            stringResource(if (existing == null) R.string.clutch_new else R.string.clutch_edit),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(top = 12.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (hens.size > 1) {
                                PickerField(
                                    label = stringResource(R.string.clutch_hen_label),
                                    selected = hen?.name ?: stringResource(R.string.clutch_choose),
                                    options = hens.map { it.name },
                                    onSelect = { henId = hens[it].id },
                                    optionLeading = { index ->
                                        hens.getOrNull(index)?.let { ChickenAvatarSmall(it) }
                                    },
                                    selectedLeading = hen?.let { selectedHen ->
                                        { ChickenAvatarSmall(selectedHen) }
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

                            if (hen != null) {
                                Text(
                                    clutchName(hen.name, start, effectiveEnd, clutchFormat),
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
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        ) {
                            DialogDismissButton(
                                text = stringResource(R.string.clutch_cancel),
                                onClick = onDismiss,
                            )
                            DialogConfirmButton(
                                text = stringResource(R.string.clutch_save),
                                enabled = henId != null,
                                onClick = {
                                    val id = henId ?: return@DialogConfirmButton
                                    val updated = Clutch(
                                        id = existing?.id ?: 0,
                                        henId = id,
                                        startDay = start,
                                        endDay = if (customEnd) end.coerceAtLeast(start) else null,
                                        eggs = eggs,
                                        chicks = chicks,
                                    )
                                    if (existing != null && associatedChickens.isNotEmpty() &&
                                        clutchBirthDayChanged(existing, updated)
                                    ) {
                                        val newBirthDay = clutchEnd(updated.startDay, updated.endDay)
                                        val afterDeparture = associatedChickens.filter { chicken ->
                                            chicken.deathDate != null && newBirthDay > chicken.deathDate
                                        }
                                        if (afterDeparture.isNotEmpty()) {
                                            onBirthDateAfterDeparture(afterDeparture)
                                        } else {
                                            pendingConfirm = updated
                                        }
                                    } else {
                                        onSave(updated)
                                        onDismiss()
                                    }
                                },
                            )
                        }
                    }
                }
            }
            snackbar?.let {
                PonaroSnackbarHost(
                    it.hostState,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}
