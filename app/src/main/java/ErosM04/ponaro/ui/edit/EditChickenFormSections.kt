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

/** Section with the chicken's identity data: name, sex, dates, zone and notes. */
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

/** Section to choose the chicken's breed, traits and peculiarities. */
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

/** Section listing the chicken's clutches and allowing them to be added or deleted. */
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