package ErosM04.ponaro.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.ClutchDefaults
import ErosM04.ponaro.data.ClutchSortBy
import ErosM04.ponaro.data.DefaultTarget
import ErosM04.ponaro.data.MovementDefaults
import ErosM04.ponaro.data.formatEuro
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ThemeMode

/** Theme radio list section. */
@Composable
internal fun ThemeSettingsSection(current: ThemeMode, onSelect: (ThemeMode) -> Unit) {
            FormSection(stringResource(R.string.settings_section_theme), spacing = 2.dp) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PonaroShape)
                            .clickable { onSelect(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        RadioButton(
                            selected = current == mode,
                            onClick = { onSelect(mode) },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(mode.labelRes), style = MaterialTheme.typography.bodyLarge)
                            if (mode == ThemeMode.SYSTEM) {
                                Text(
                                    stringResource(R.string.settings_theme_system_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
}

/** Settings section to choose where downloaded photos are saved. */
@Composable
internal fun PhotoSaveSettingsSection(
    folderName: String,
    custom: Boolean,
    onChoose: () -> Unit,
    onReset: () -> Unit,
    onInfo: () -> Unit,
) {
    FormSection(
        stringResource(R.string.settings_section_photo_save),
        spacing = 2.dp,
        headerTrailing = {
            Icon(
                Icons.Rounded.Info,
                contentDescription = stringResource(R.string.settings_photo_info_cd),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onInfo)
                    .padding(4.dp),
            )
        },
    ) {
        SettingsAction(
            icon = Icons.Rounded.FolderOpen,
            title = stringResource(R.string.settings_photo_folder_title),
            subtitle = folderName,
            onClick = onChoose,
        )
        if (custom) {
            SettingsAction(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.settings_photo_folder_reset),
                subtitle = stringResource(R.string.settings_photo_folder_reset_subtitle),
                onClick = onReset,
            )
        }
    }
}

/** Settings section to edit the value per kg of eaten chicken meat. */
@Composable
internal fun EatenMeatSettingsSection(
    valueCents: Long,
    onEdit: () -> Unit,
    onInfo: () -> Unit,
) {
    FormSection(
        stringResource(R.string.settings_section_eaten_meat),
        spacing = 2.dp,
        headerTrailing = {
            Icon(
                Icons.Rounded.Info,
                contentDescription = stringResource(R.string.settings_eaten_meat_info_cd),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onInfo)
                    .padding(4.dp),
            )
        },
    ) {
        SettingsAction(
            icon = Icons.Rounded.Restaurant,
            title = stringResource(R.string.settings_eaten_meat_row_title),
            subtitle = stringResource(R.string.settings_eaten_meat_row_subtitle, formatEuro(valueCents)),
            onClick = onEdit,
        )
    }
}

/** Screen selector with sort, order and layout defaults. */
@Composable
internal fun DefaultSettingsSection(
    app: PonaroApp,
    target: DefaultTarget,
    onTargetChange: (DefaultTarget) -> Unit,
    homeDefaults: ErosM04.ponaro.data.AppDefaults,
    ovenDefaults: ErosM04.ponaro.data.AppDefaults,
    contiDefaults: MovementDefaults,
    clutchesDefaults: ClutchDefaults,
) {
    val defaults = if (target == DefaultTarget.OVEN) ovenDefaults else homeDefaults
            Surface(
                shape = PonaroShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FormSection(stringResource(R.string.settings_section_screen), spacing = 2.dp) {
                        DefaultTarget.entries.forEach { option ->
                            SettingsRadio(
                                selected = target == option,
                                title = stringResource(option.labelRes),
                                subtitle = stringResource(
                                    when (option) {
                                        DefaultTarget.HOME -> R.string.settings_target_home_subtitle
                                        DefaultTarget.OVEN -> R.string.settings_target_oven_subtitle
                                        DefaultTarget.CONTI -> R.string.settings_target_conti_subtitle
                                        DefaultTarget.CLUTCHES -> R.string.settings_target_clutches_subtitle
                                    },
                                ),
                                onClick = { onTargetChange(option) },
                            )
                        }
                    }
                    val subSectionModifier = Modifier.fillMaxWidth(0.93f)
                    FormSection(
                        stringResource(R.string.settings_section_sort),
                        modifier = subSectionModifier,
                        spacing = 2.dp,
                    ) {
                        when (target) {
                            DefaultTarget.CONTI -> MovementSortBy.entries.forEach { option ->
                                SettingsRadio(
                                    selected = contiDefaults.sortBy == option,
                                    title = stringResource(option.labelRes),
                                    onClick = { app.setDefaultMovementSort(option) },
                                )
                            }
                            DefaultTarget.CLUTCHES -> ClutchSortBy.entries.forEach { option ->
                                SettingsRadio(
                                    selected = clutchesDefaults.sortBy == option,
                                    title = stringResource(option.labelRes),
                                    onClick = { app.setDefaultClutchSort(option) },
                                )
                            }
                            else -> SortBy.entries.filter {
                                if (target == DefaultTarget.OVEN) it != SortBy.ADDED else it != SortBy.DEPARTURE
                            }.forEach { option ->
                                SettingsRadio(
                                    selected = defaults.sortBy == option,
                                    title = stringResource(option.labelRes),
                                    onClick = { app.setDefaultSort(target, option) },
                                )
                            }
                        }
                    }
                    FormSection(
                        stringResource(R.string.settings_section_order),
                        modifier = subSectionModifier,
                        spacing = 2.dp,
                    ) {
                        val ascending = when (target) {
                            DefaultTarget.CONTI -> contiDefaults.ascending
                            DefaultTarget.CLUTCHES -> clutchesDefaults.ascending
                            else -> defaults.ascending
                        }
                        val setOrder: (Boolean) -> Unit = { value ->
                            when (target) {
                                DefaultTarget.CONTI -> app.setDefaultMovementOrder(value)
                                DefaultTarget.CLUTCHES -> app.setDefaultClutchOrder(value)
                                else -> app.setDefaultOrder(target, value)
                            }
                        }
                        SettingsRadio(
                            selected = ascending,
                            title = stringResource(R.string.settings_order_ascending),
                            onClick = { setOrder(true) },
                        )
                        SettingsRadio(
                            selected = !ascending,
                            title = stringResource(R.string.settings_order_descending),
                            onClick = { setOrder(false) },
                        )
                    }
                    if (target != DefaultTarget.CONTI && target != DefaultTarget.CLUTCHES) {
                        FormSection(
                            stringResource(R.string.settings_section_layout),
                            modifier = subSectionModifier,
                            spacing = 2.dp,
                        ) {
                            SettingsRadio(
                                selected = !defaults.grid,
                                title = stringResource(R.string.settings_layout_list),
                                subtitle = stringResource(R.string.settings_layout_list_subtitle),
                                onClick = { app.setDefaultLayout(target, false) },
                            )
                            SettingsRadio(
                                selected = defaults.grid,
                                title = stringResource(R.string.settings_layout_grid),
                                subtitle = stringResource(R.string.settings_layout_grid_subtitle),
                                onClick = { app.setDefaultLayout(target, true) },
                            )
                        }
                    }
                }
            }
}