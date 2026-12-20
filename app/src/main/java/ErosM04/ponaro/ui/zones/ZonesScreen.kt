package ErosM04.ponaro.ui.zones

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.R
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.LocalBottomBarInset
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ZoneColors
import ErosM04.ponaro.ui.theme.ponaroFabColors
import ErosM04.ponaro.ui.theme.zoneColor

/** Schermata delle zone del pollaio con ricerca, modifica ed eliminazione. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZonesScreen(repository: PonaroRepository, onOpenSettings: () -> Unit) {
    val viewModel: ZonesViewModel = viewModel(factory = viewModelFactory {
        initializer { ZonesViewModel(repository) }
    })
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf<Zone?>(null) }
    var toDelete by remember { mutableStateOf<Zone?>(null) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val visibleZones = state.zones.filter { matchesSearch(it.name, query) }
    val mainZoneName = state.zones.firstOrNull { it.isMain }?.name ?: stringResource(R.string.zone_main_default)
    val (fabContainer, fabContent) = ponaroFabColors()
    val bottomInset = LocalBottomBarInset.current

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text(stringResource(R.string.zone_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            pluralStringResource(R.plurals.zone_count, state.zones.size, state.zones.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    SearchIconButton(searchActive) {
                        searchActive = !searchActive
                        if (!searchActive) query = ""
                    }
                    SettingsIconButton(onOpenSettings)
                },
            )
            if (searchActive) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.zone_search_placeholder),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editor = Zone(name = "") },
                containerColor = fabContainer,
                contentColor = fabContent,
                shape = PonaroShape,
                modifier = Modifier.padding(bottom = bottomInset),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.zone_new)) },
            )
        },
    ) { padding ->
        if (visibleZones.isEmpty()) {
            NoSearchResults(
                if (state.zones.isEmpty()) stringResource(R.string.zone_empty) else stringResource(R.string.zone_no_results),
                Modifier.padding(padding).padding(bottom = bottomInset),
            )
        } else LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visibleZones, key = { it.id }) { zone ->
                val isMain = zone.isMain
                Surface(
                    shape = PonaroShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(zoneColor(zone.colorIndex), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            val count = state.counts[zone.id] ?: 0
                            Text(
                                count.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                zone.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val chickenCount = state.counts[zone.id] ?: 0
                            Text(
                                if (isMain) stringResource(R.string.zone_chickens_count_main, chickenCount)
                                else stringResource(R.string.zone_chickens_count, chickenCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { editor = zone }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.zone_edit),
                                modifier = Modifier.size(19.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (!isMain) {
                            IconButton(onClick = { toDelete = zone }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.zone_delete_cd),
                                    modifier = Modifier.size(19.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = PonaroShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(R.string.zone_info_text, mainZoneName),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    editor?.let { zone ->
        ZoneEditorDialog(
            zone = zone,
            onDismiss = { editor = null },
            onSave = { saved ->
                viewModel.save(saved) { editor = null }
            },
        )
    }

    toDelete?.let { zone ->
        ConfirmDialog(
            title = stringResource(R.string.zone_delete_dialog_title, zone.name),
            text = stringResource(R.string.zone_delete_dialog_text, mainZoneName),
            onConfirm = { viewModel.delete(zone) },
            onDismiss = { toDelete = null },
        )
    }
}

/** Dialogo per creare o modificare una zona con scelta del colore. */
@Composable
private fun ZoneEditorDialog(
    zone: Zone,
    onDismiss: () -> Unit,
    onSave: (Zone) -> Unit,
) {
    var name by remember(zone.id) { mutableStateOf(zone.name) }
    var colorIndex by remember(zone.id) { mutableIntStateOf(zone.colorIndex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (zone.id == 0L) stringResource(R.string.zone_new) else stringResource(R.string.zone_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.zone_name_label)) },
                    singleLine = true,
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.zone_color), style = MaterialTheme.typography.labelLarge)
                    ZoneColors.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { color ->
                                val globalIndex = ZoneColors.indexOf(color)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(color, CircleShape)
                                        .then(
                                            if (colorIndex == globalIndex) {
                                                Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { colorIndex = globalIndex },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (colorIndex == globalIndex) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(R.string.zone_save),
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(Zone(id = zone.id, name = name.trim(), colorIndex = colorIndex, isMain = zone.isMain, pinned = zone.pinned, pinOrder = zone.pinOrder))
                    onDismiss()
                },
            )
        },
        dismissButton = { DialogDismissButton(stringResource(R.string.zone_cancel), onDismiss) },
    )
}
