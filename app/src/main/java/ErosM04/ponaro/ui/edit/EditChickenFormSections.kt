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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.CHICKEN_NAME_MAX_CHARS
import ErosM04.ponaro.data.CHICKEN_NOTES_MAX_CHARS
import ErosM04.ponaro.data.PARTICOLARITA_MAX_CHARS
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.clutchIsFull
import ErosM04.ponaro.ui.components.BreedAvatarSmall
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.DateField
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.components.PonaroSnackbar
import ErosM04.ponaro.ui.components.SuggestionField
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
    val nameLimitMessage = stringResource(R.string.edit_limit_chars, CHICKEN_NAME_MAX_CHARS)
    val notesLimitMessage = stringResource(R.string.edit_limit_chars, CHICKEN_NOTES_MAX_CHARS)
    FormSection(stringResource(R.string.edit_section_characteristics), spacing = 16.dp) {
        OutlinedTextField(
            value = state.name,
            onValueChange = {
                limitText(
                    it,
                    CHICKEN_NAME_MAX_CHARS,
                    viewModel::setName,
                ) { snackbar.show(nameLimitMessage) }
            },
            label = { Text(stringResource(R.string.edit_name_label)) },
            placeholder = { Text(stringResource(R.string.edit_name_placeholder)) },
            singleLine = true,
            shape = PonaroShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (state.isNew) stringResource(R.string.edit_name_hint_new)
            else stringResource(R.string.edit_name_hint_edit),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SexSelector(state.sex, viewModel::setSex)
        DateField(
            label = stringResource(R.string.edit_birth_date),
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
                label = stringResource(R.string.edit_death_date),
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
                Text(stringResource(R.string.edit_lays_eggs), style = MaterialTheme.typography.bodyLarge)
                if (state.sex != Sex.FEMALE) {
                    Text(
                        stringResource(R.string.edit_lays_eggs_hint),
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
        val none = stringResource(R.string.edit_none)
        PickerField(
            label = stringResource(R.string.edit_zone_label),
            selected = state.zones.getOrNull(zoneIndex)?.name ?: none,
            options = listOf(none) + state.zones.map { it.name },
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
                ) { snackbar.show(notesLimitMessage) }
            },
            label = { Text(stringResource(R.string.edit_notes_label)) },
            placeholder = { Text(stringResource(R.string.edit_notes_placeholder)) },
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
    val particolaritaLimitMessage = stringResource(R.string.edit_limit_chars, PARTICOLARITA_MAX_CHARS)
    FormSection(stringResource(R.string.edit_section_type), spacing = 16.dp) {
        val none = stringResource(R.string.edit_none)
        PickerField(
            label = stringResource(R.string.edit_breed_label),
            selected = state.breeds.getOrNull(breedIndex)?.name ?: none,
            options = listOf(none) + state.breeds.map { it.name },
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
        TriStateField(stringResource(R.string.edit_trait_ovaiola), state.ovaiola, viewModel::setOvaiola)
        TriStateField(stringResource(R.string.edit_trait_carne), state.carne, viewModel::setCarne)
        TriStateField(stringResource(R.string.edit_trait_ornamentale), state.ornamentale, viewModel::setOrnamentale)
        TriStateField(stringResource(R.string.edit_trait_nana), state.nana, viewModel::setNana)
        TriStateField(stringResource(R.string.edit_trait_gigante), state.gigante, viewModel::setGigante)
        Spacer(Modifier.height(2.dp))
        val hybrid = state.breeds.find { it.id == state.breedId }?.isHybrid == true
        SuggestionField(
            value = state.particolarita,
            suggestions = if (hybrid) state.hybridTraitSuggestions else emptyList(),
            onValueChange = {
                limitText(
                    it,
                    PARTICOLARITA_MAX_CHARS,
                    viewModel::setParticolarita,
                ) { snackbar.show(particolaritaLimitMessage) }
            },
            label = { Text(stringResource(R.string.edit_particolarita_label)) },
            placeholder = { Text(stringResource(R.string.edit_particolarita_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.edit_particolarita_hint),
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
    val context = LocalContext.current
    val clutchFormat = stringResource(R.string.clutch_title_format)
    val breed = state.breeds.find { it.id == state.breedId }
    FormSection(stringResource(R.string.edit_section_lineage), spacing = 16.dp) {
        val none = stringResource(R.string.edit_none)
        val hens = state.chickens.filter { it.id != state.id && it.sex == Sex.FEMALE && !it.inOven }
        val selectedHen = state.chickens.find { it.id == state.broodyHenId }
        PickerField(
            label = stringResource(R.string.edit_broody_hen_label),
            selected = selectedHen?.name ?: none,
            options = listOf(none) + hens.map { it.name },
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
            label = stringResource(R.string.edit_origin_clutch_label),
            selected = clutchOptions.getOrNull(clutchIndex)?.let { clutch ->
                clutchName(nameById[clutch.henId]?.name ?: "?", clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat)
            } ?: none,
            options = listOf(none) + clutchOptions.map { clutch ->
                stringResource(
                    R.string.edit_origin_clutch_option,
                    clutchName(nameById[clutch.henId]?.name ?: "?", clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat),
                    formatDate(clutch.startDay),
                )
            },
            onSelect = { index ->
                viewModel.setOriginClutch(if (index == 0) null else clutchOptions[index - 1].id)
                if (index > 0) {
                    val clutch = clutchOptions[index - 1]
                    val clutchTitle = clutchName(
                        nameById[clutch.henId]?.name ?: "?",
                        clutch.startDay,
                        clutchEnd(clutch.startDay, clutch.endDay),
                        clutchFormat,
                    )
                    val associated = state.chickens.count {
                        it.id != state.id && it.originClutchId == clutch.id
                    }
                    if (clutchIsFull(clutch.chicks, associated)) {
                        snackbar.show(
                            context.getString(R.string.edit_origin_clutch_full, clutchTitle),
                            durationMillis = 8_000L,
                        )
                    } else {
                        snackbar.show(
                            context.getString(
                                R.string.edit_birth_date_set,
                                formatDate(clutchEnd(clutch.startDay, clutch.endDay)),
                            ),
                        )
                    }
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
            state.breeds.find { it.id == state.ancestry1Id }?.name ?: none
        }
        val ancestry2Selected = if (breed != null && !breed.isHybrid) {
            none
        } else {
            state.breeds.find { it.id == state.ancestry2Id }?.name ?: none
        }
        val ancestry1Options = state.breeds.filter { it.id != state.ancestry2Id }
        val ancestry2Options = state.breeds.filter { it.id != state.ancestry1Id }
        val ancestry1Index = state.breeds.indexOfFirst { it.id == state.ancestry1Id }
        PickerField(
            label = stringResource(R.string.edit_ancestry1_label),
            selected = ancestry1Selected,
            options = listOf(none) + ancestry1Options.map { it.name },
            onSelect = { index ->
                viewModel.setAncestry1(if (index == 0) null else ancestry1Options[index - 1].id)
            },
            enabled = ancestryEditable,
            optionLeading = { index ->
                ancestry1Options.getOrNull(index - 1)?.let { BreedAvatarSmall(it) }
            },
            selectedLeading = state.breeds.getOrNull(ancestry1Index)?.let { selected ->
                { BreedAvatarSmall(selected) }
            },
        )
        val ancestry2Index = state.breeds.indexOfFirst { it.id == state.ancestry2Id }
        PickerField(
            label = stringResource(R.string.edit_ancestry2_label),
            selected = ancestry2Selected,
            options = listOf(none) + ancestry2Options.map { it.name },
            onSelect = { index ->
                viewModel.setAncestry2(if (index == 0) null else ancestry2Options[index - 1].id)
            },
            enabled = ancestryEditable,
            optionLeading = { index ->
                ancestry2Options.getOrNull(index - 1)?.let { BreedAvatarSmall(it) }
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
    val defaultChickenName = stringResource(R.string.edit_default_chicken_name)
    val clutchFormat = stringResource(R.string.clutch_title_format)
    if (!state.isNew && state.sex == Sex.FEMALE) {
        FormSection(stringResource(R.string.edit_section_clutches)) {
            if (state.ownClutches.isNotEmpty()) {
                Text(
                    stringResource(R.string.edit_clutches_total, state.ownClutches.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.ownClutches.forEach { clutch ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            clutchName(state.name.ifBlank { defaultChickenName }, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            stringResource(
                                R.string.edit_clutch_dates,
                                formatDate(clutch.startDay),
                                formatDate(clutchEnd(clutch.startDay, clutch.endDay)),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { viewModel.deleteClutch(clutch) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.edit_clutch_delete_cd), modifier = Modifier.size(18.dp))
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
                Text(stringResource(R.string.edit_add_clutch))
            }
        }
    } else if (state.isNew && state.sex != Sex.MALE) {
        FormSection(stringResource(R.string.edit_section_clutches)) {
            Text(
                stringResource(R.string.edit_clutches_save_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
