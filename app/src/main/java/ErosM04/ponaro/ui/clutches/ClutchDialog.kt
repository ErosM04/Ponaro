package ErosM04.ponaro.ui.clutches

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.CounterField
import ErosM04.ponaro.ui.components.DateField
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate
import java.time.LocalDate

@Composable
fun ClutchDialog(
    hens: List<Chicken>,
    initialHenId: Long?,
    onDismiss: () -> Unit,
    onSave: (Clutch) -> Unit,
    existing: Clutch? = null,
) {
    var henId by remember { mutableStateOf(initialHenId ?: existing?.henId ?: hens.firstOrNull()?.id) }
    var start by remember { mutableLongStateOf(existing?.startDay ?: LocalDate.now().toEpochDay()) }
    var customEnd by remember { mutableStateOf(existing?.endDay != null) }
    var end by remember { mutableLongStateOf(existing?.endDay ?: (LocalDate.now().toEpochDay() + 20)) }
    var eggs by remember { mutableIntStateOf(existing?.eggs ?: 0) }
    var chicks by remember { mutableIntStateOf(existing?.chicks ?: 0) }

    val hen = hens.find { it.id == henId }
    val effectiveEnd = clutchEnd(start, if (customEnd) end else null)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (existing == null) "Nuova covata" else "Modifica covata") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (hens.size > 1) {
                    PickerField(
                        label = "Covatrice",
                        selected = hen?.name ?: "Scegli",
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
                        Text("Covatrice:", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            hen?.name ?: "nessuna",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (hen != null) {
                    Text(
                        clutchName(hen.name, start, effectiveEnd),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "21 giorni", true to "Personalizzata").forEach { (isCustom, label) ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (customEnd == isCustom) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { customEnd = isCustom },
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
                    label = "Inizio",
                    epochDay = start,
                    onPick = { start = it },
                )
                if (customEnd) {
                    DateField(
                        label = "Fine",
                        epochDay = end,
                        onPick = { end = it },
                    )
                }
                if (!customEnd) {
                    Text(
                        "Fine: ${formatDate(effectiveEnd)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CounterField(
                        label = "Uova",
                        value = eggs,
                        onChange = { eggs = it },
                        modifier = Modifier.weight(1f),
                    )
                    CounterField(
                        label = "Pulcini",
                        value = chicks,
                        onChange = { chicks = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = "Salva",
                enabled = henId != null,
                onClick = {
                    val id = henId ?: return@DialogConfirmButton
                    onSave(
                        Clutch(
                            id = existing?.id ?: 0,
                            henId = id,
                            startDay = start,
                            endDay = if (customEnd) end else null,
                            eggs = eggs,
                            chicks = chicks,
                        ),
                    )
                    onDismiss()
                },
            )
        },
        dismissButton = { DialogDismissButton("Annulla", onDismiss) },
    )
}
