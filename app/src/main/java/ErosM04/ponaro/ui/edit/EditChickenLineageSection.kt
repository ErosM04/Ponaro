package ErosM04.ponaro.ui.edit

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.INCUBATOR_HEN_ID
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.clutchIsFull
import ErosM04.ponaro.ui.components.BreedAvatarSmall
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.IncubatorAvatarSmall
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.components.PonaroSnackbar
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate

/** Section for broody hen, origin clutch and ancestry. */
@Composable
internal fun ChickenLineageSection(
    state: EditState,
    viewModel: EditChickenViewModel,
    snackbar: PonaroSnackbar,
) {
    val context = LocalContext.current
    val clutchFormat = stringResource(R.string.clutch_title_format)
    val incubatorLabel = stringResource(R.string.clutch_incubator)
    val breed = state.breeds.find { it.id == state.breedId }
    FormSection(stringResource(R.string.edit_section_lineage), spacing = 16.dp) {
        val none = stringResource(R.string.edit_none)
        val hens = state.chickens.filter { it.id != state.id && it.sex == Sex.FEMALE && !it.inOven }
        val incubatorSelected = state.broodyHenId == INCUBATOR_HEN_ID
        val selectedHen = state.chickens.find { it.id == state.broodyHenId }
        PickerField(
            label = stringResource(R.string.edit_broody_hen_label),
            selected = when {
                incubatorSelected -> incubatorLabel
                selectedHen != null -> selectedHen.name
                else -> none
            },
            options = listOf(none) + hens.map { it.name } + incubatorLabel,
            onSelect = { index ->
                val selected = when {
                    index == 0 -> null
                    index <= hens.size -> hens[index - 1].id
                    else -> INCUBATOR_HEN_ID
                }
                viewModel.setBroodyHen(selected)
            },
            optionLeading = { index ->
                val optionHen = hens.getOrNull(index - 1)
                if (optionHen != null) ChickenAvatarSmall(optionHen)
                else if (index == hens.size + 1) IncubatorAvatarSmall()
            },
            selectedLeading = when {
                incubatorSelected -> ({ IncubatorAvatarSmall() })
                selectedHen != null -> ({ ChickenAvatarSmall(selectedHen) })
                else -> null
            },
        )
        val broody = state.broodyHenId
        val clutchOptions = state.allClutches.filter {
            it.henId != state.id && when {
                broody == null -> true
                broody == INCUBATOR_HEN_ID -> it.henId == null
                else -> it.henId == broody
            }
        }
        val nameById = state.chickens.associateBy { it.id }
        val clutchOwnerName = { clutch: Clutch ->
            clutch.henId?.let { nameById[it]?.name } ?: incubatorLabel
        }
        val clutchIndex = clutchOptions.indexOfFirst { it.id == state.originClutchId }
        PickerField(
            label = stringResource(R.string.edit_origin_clutch_label),
            selected = clutchOptions.getOrNull(clutchIndex)?.let { clutch ->
                clutchName(clutchOwnerName(clutch), clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat)
            } ?: none,
            options = listOf(none) + clutchOptions.map { clutch ->
                stringResource(
                    R.string.edit_origin_clutch_option,
                    clutchName(clutchOwnerName(clutch), clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat),
                    formatDate(clutch.startDay),
                )
            },
            onSelect = { index ->
                viewModel.setOriginClutch(if (index == 0) null else clutchOptions[index - 1].id)
                if (index > 0) {
                    val clutch = clutchOptions[index - 1]
                    val clutchTitle = clutchName(
                        clutchOwnerName(clutch),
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
                        val owner = clutch.henId?.let { nameById[it] }
                        if (owner != null) ChickenAvatarSmall(owner) else IncubatorAvatarSmall()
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
