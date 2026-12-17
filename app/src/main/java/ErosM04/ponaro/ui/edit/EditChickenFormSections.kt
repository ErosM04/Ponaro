package ErosM04.ponaro.ui.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.data.CHICKEN_NAME_MAX_CHARS
import ErosM04.ponaro.data.CHICKEN_NOTES_MAX_CHARS
import ErosM04.ponaro.data.PARTICOLARITA_MAX_CHARS
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.ui.components.BreedAvatarSmall
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.DateField
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.components.PonaroSnackbar
import ErosM04.ponaro.ui.components.TriStateField
import ErosM04.ponaro.ui.components.ZoneSwatch
import ErosM04.ponaro.ui.components.limitText
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate

/** Sezione con i dati anagrafici della gallina: nome, sesso, date, zona e note. */
@Composable
internal fun ChickenIdentitySection(
    state: EditState,
    viewModel: EditChickenViewModel,
    snackbar: PonaroSnackbar,
    deathDateError: String,
) {
    FormSection("Caratteristiche", spacing = 16.dp) {
        OutlinedTextField(
            value = state.name,
            onValueChange = {
                limitText(
                    it,
                    CHICKEN_NAME_MAX_CHARS,
                    viewModel::setName,
                ) { snackbar.show("Raggiunto il limite di $CHICKEN_NAME_MAX_CHARS caratteri") }
            },
            label = { Text("Nome") },
            placeholder = { Text("Automatico se vuoto") },
            singleLine = true,
            shape = PonaroShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (state.isNew) "Se lasci il nome vuoto verrà generato in automatico."
            else "Lascia vuoto per rigenerare il nome automatico.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SexSelector(state.sex, viewModel::setSex)
        DateField(
            label = "Data di nascita",
            epochDay = state.birthDate,
            onPick = { picked ->
                val departure = state.deathDate
                if (departure != null && picked > departure) {
                    viewModel.setDeathDate(null)
                    snackbar.show(deathDateError, long = true)
                }
                viewModel.setBirthDate(picked)
            },
            onClear = { viewModel.setBirthDate(null) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.inOven) {
            DateField(
                label = "Data di dipartita",
                epochDay = state.deathDate,
                onPick = { picked ->
                    val birth = state.birthDate
                    if (birth != null && picked < birth) {
                        viewModel.setDeathDate(null)
                        snackbar.show(deathDateError, long = true)
                    } else {
                        viewModel.setDeathDate(picked)
                    }
                },
                onClear = { viewModel.setDeathDate(null) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Fa uova", style = MaterialTheme.typography.bodyLarge)
                if (state.sex != Sex.FEMALE) {
                    Text(
                        "Disponibile solo per le femmine.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = state.laysEggs,
                onCheckedChange = viewModel::setLaysEggs,
                enabled = state.sex == Sex.FEMALE,
            )
        }
        val zoneIndex = state.zones.indexOfFirst { it.id == state.zoneId }
        PickerField(
            label = "Zona",
            selected = state.zones.getOrNull(zoneIndex)?.name ?: "Nessuna",
            options = listOf("Nessuna") + state.zones.map { it.name },
            onSelect = { index ->
                viewModel.setZone(if (index == 0) null else state.zones[index - 1].id)
            },
            modifier = Modifier.padding(top = 4.dp),
            optionLeading = { index ->
                val zone = state.zones.getOrNull(index - 1)
                ZoneSwatch(zone?.colorIndex)
            },
            selectedLeading = state.zones.getOrNull(zoneIndex)?.let { zone ->
                { ZoneSwatch(zone.colorIndex) }
            },
        )
        OutlinedTextField(
            value = state.notes,
            onValueChange = {
                limitText(
                    it,
                    CHICKEN_NOTES_MAX_CHARS,
                    viewModel::setNotes,
                ) { snackbar.show("Raggiunto il limite di $CHICKEN_NOTES_MAX_CHARS caratteri") }
            },
            label = { Text("Note") },
            placeholder = { Text("Note sulla gallina") },
            minLines = 3,
            shape = PonaroShape,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Sezione per scegliere razza, caratteristiche e particolarità della gallina. */
@Composable
internal fun ChickenBreedSection(
    state: EditState,
    viewModel: EditChickenViewModel,
    snackbar: PonaroSnackbar,
) {
    val breedIndex = state.breeds.indexOfFirst { it.id == state.breedId }
    FormSection("Tipo", spacing = 16.dp) {
        PickerField(
            label = "Razza",
            selected = state.breeds.getOrNull(breedIndex)?.name ?: "Nessuna",
            options = listOf("Nessuna") + state.breeds.map { it.name },
            onSelect = { index ->
                viewModel.setBreed(if (index == 0) null else state.breeds[index - 1].id)
            },
            optionLeading = { index ->
                state.breeds.getOrNull(index - 1)?.let { breedOption ->
                    BreedAvatarSmall(breedOption)
                }
            },
            selectedLeading = state.breeds.getOrNull(breedIndex)?.let { selectedBreed ->
                { BreedAvatarSmall(selectedBreed) }
            },
        )
        TriStateField("Ovaiola", state.ovaiola, viewModel::setOvaiola)
        TriStateField("Da carne", state.carne, viewModel::setCarne)
        TriStateField("Ornamentale", state.ornamentale, viewModel::setOrnamentale)
        TriStateField("Nana", state.nana, viewModel::setNana)
        TriStateField("Gigante", state.gigante, viewModel::setGigante)
        Spacer(Modifier.height(2.dp))
        OutlinedTextField(
            value = state.particolarita,
            onValueChange = {
                limitText(
                    it,
                    PARTICOLARITA_MAX_CHARS,
                    viewModel::setParticolarita,
                ) { snackbar.show("Raggiunto il limite di $PARTICOLARITA_MAX_CHARS caratteri") }
            },
            label = { Text("Particolarità razza") },
            placeholder = { Text("es. Cresta a farfalla") },
            singleLine = true,
            shape = PonaroShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Le modifiche valgono solo per questa gallina, non per la razza.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Sezione per gallina covatrice, covata di origine e ascendenze. */
@Composable
internal fun ChickenLineageSection(
    state: EditState,
    viewModel: EditChickenViewModel,
    snackbar: PonaroSnackbar,
) {
    val breed = state.breeds.find { it.id == state.breedId }
    FormSection("Ascendenza", spacing = 16.dp) {
        val hens = state.chickens.filter { it.id != state.id && it.sex == Sex.FEMALE && !it.inOven }
        val selectedHen = state.chickens.find { it.id == state.broodyHenId }
        PickerField(
            label = "Gallina covatrice",
            selected = selectedHen?.name ?: "Nessuna",
            options = listOf("Nessuna") + hens.map { it.name },
            onSelect = { index ->
                viewModel.setBroodyHen(if (index == 0) null else hens[index - 1].id)
            },
            optionLeading = { index ->
                hens.getOrNull(index - 1)?.let { ChickenAvatarSmall(it) }
            },
            selectedLeading = selectedHen?.let { selected ->
                { ChickenAvatarSmall(selected) }
            },
        )
        val clutchOptions = state.allClutches.filter {
            it.henId != state.id && (state.broodyHenId == null || it.henId == state.broodyHenId)
        }
        val nameById = state.chickens.associateBy { it.id }
        val clutchIndex = clutchOptions.indexOfFirst { it.id == state.originClutchId }
        PickerField(
            label = "Covata di origine",
            selected = clutchOptions.getOrNull(clutchIndex)?.let { clutch ->
                clutchName(nameById[clutch.henId]?.name ?: "?", clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay))
            } ?: "Nessuna",
            options = listOf("Nessuna") + clutchOptions.map { clutch ->
                clutchName(nameById[clutch.henId]?.name ?: "?", clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay)) +
                    " (" + formatDate(clutch.startDay) + ")"
            },
            onSelect = { index ->
                viewModel.setOriginClutch(if (index == 0) null else clutchOptions[index - 1].id)
                if (index > 0) {
                    val clutch = clutchOptions[index - 1]
                    snackbar.show(
                        "Data di nascita impostata a " +
                            formatDate(clutchEnd(clutch.startDay, clutch.endDay)),
                    )
                }
            },
            enabled = clutchOptions.isNotEmpty(),
            optionLeading = if (state.broodyHenId == null) {
                { index ->
                    clutchOptions.getOrNull(index - 1)?.let { clutch ->
                        nameById[clutch.henId]?.let { ChickenAvatarSmall(it) }
                    }
                }
            } else null,
        )
        val ancestryEditable = breed == null || breed.isHybrid
        val ancestry1Selected = if (breed != null && !breed.isHybrid) {
            breed.name
        } else {
            state.breeds.find { it.id == state.ancestry1Id }?.name ?: "Nessuna"
        }
        val ancestry2Selected = if (breed != null && !breed.isHybrid) {
            "Nessuna"
        } else {
            state.breeds.find { it.id == state.ancestry2Id }?.name ?: "Nessuna"
        }
        val ancestry1Index = state.breeds.indexOfFirst { it.id == state.ancestry1Id }
        PickerField(
            label = "Prima ascendenza",
            selected = ancestry1Selected,
            options = listOf("Nessuna") + state.breeds.map { it.name },
            onSelect = { index ->
                viewModel.setAncestry1(if (index == 0) null else state.breeds[index - 1].id)
            },
            enabled = ancestryEditable,
            optionLeading = { index ->
                state.breeds.getOrNull(index - 1)?.let { BreedAvatarSmall(it) }
            },
            selectedLeading = state.breeds.getOrNull(ancestry1Index)?.let { selected ->
                { BreedAvatarSmall(selected) }
            },
        )
        val ancestry2Index = state.breeds.indexOfFirst { it.id == state.ancestry2Id }
        PickerField(
            label = "Seconda ascendenza",
            selected = ancestry2Selected,
            options = listOf("Nessuna") + state.breeds.map { it.name },
            onSelect = { index ->
                viewModel.setAncestry2(if (index == 0) null else state.breeds[index - 1].id)
            },
            enabled = ancestryEditable,
            optionLeading = { index ->
                state.breeds.getOrNull(index - 1)?.let { BreedAvatarSmall(it) }
            },
            selectedLeading = state.breeds.getOrNull(ancestry2Index)?.let { selected ->
                { BreedAvatarSmall(selected) }
            },
        )
    }
}

/** Sezione che elenca le covate della gallina e permette di aggiungerle o eliminarle. */
@Composable
internal fun ChickenClutchesSection(
    state: EditState,
    viewModel: EditChickenViewModel,
    onAddClutch: () -> Unit,
) {
    if (!state.isNew && state.sex == Sex.FEMALE) {
        FormSection("Covate") {
            if (state.ownClutches.isNotEmpty()) {
                Text(
                    "Totale: ${state.ownClutches.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.ownClutches.forEach { clutch ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            clutchName(state.name.ifBlank { "Gallina" }, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${formatDate(clutch.startDay)} → ${formatDate(clutchEnd(clutch.startDay, clutch.endDay))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { viewModel.deleteClutch(clutch) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina covata", modifier = Modifier.size(18.dp))
                    }
                }
            }
            OutlinedButton(
                onClick = onAddClutch,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Aggiungi covata")
            }
        }
    } else if (state.isNew && state.sex != Sex.MALE) {
        FormSection("Covate") {
            Text(
                "Salva la gallina per poter aggiungere le covate.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
