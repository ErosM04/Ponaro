package ErosM04.ponaro.ui.clutches

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.LocalBottomBarInset
import ErosM04.ponaro.ui.components.ChickenPhoto
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.ui.theme.ponaroFabColors
import ErosM04.ponaro.util.addClutchToCalendar
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatNameList
import ErosM04.ponaro.util.shortAgeLabel

/** Screen of clutches grouped by hen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClutchesScreen(repository: PonaroRepository, onOpenSettings: () -> Unit, openNew: Boolean = false) {
    val viewModel: ClutchesViewModel = viewModel(factory = viewModelFactory {
        initializer { ClutchesViewModel(repository) }
    })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var pendingNew by rememberSaveable { mutableStateOf(openNew) }
    LaunchedEffect(pendingNew) {
        if (pendingNew) {
            showAdd = true
            pendingNew = false
        }
    }
    var toDelete by remember { mutableStateOf<Clutch?>(null) }
    var editing by remember { mutableStateOf<Clutch?>(null) }
    var hiddenHens by remember { mutableStateOf(setOf<Long>()) }
    var expandedClutches by remember { mutableStateOf(setOf<Long>()) }
    var hideOven by remember { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val snackbar = rememberPonaroSnackbar()
    val hasOven = state.groups.any { it.hen.inOven }
    val groups = (if (hideOven) state.groups.filter { !it.hen.inOven } else state.groups)
        .filter { matchesSearch(it.hen.name, query) }
    val totalClutches = groups.sumOf { it.clutches.size }
    val clutchFormat = stringResource(R.string.clutch_title_format)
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
                        Text(stringResource(R.string.clutch_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.clutch_total, totalClutches),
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
                    if (!searchActive && hasOven) {
                        IconButton(
                            onClick = {
                                val hiding = !hideOven
                                hideOven = hiding
                                snackbar.show(
                                    context.getString(
                                        if (hiding) R.string.clutch_snackbar_hidden else R.string.clutch_snackbar_shown,
                                    ),
                                )
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                if (hideOven) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hideOven) {
                                    stringResource(R.string.clutch_show_oven)
                                } else {
                                    stringResource(R.string.clutch_hide_oven)
                                },
                            )
                        }
                    }
                    SettingsIconButton(onOpenSettings)
                },
            )
            if (searchActive) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.clutch_search_placeholder),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                containerColor = fabContainer,
                contentColor = fabContent,
                shape = PonaroShape,
                modifier = Modifier.padding(bottom = bottomInset),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.clutch_new)) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
        if (state.groups.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(bottom = bottomInset).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("🥚", fontSize = 52.sp) }
                Text(
                    stringResource(R.string.clutch_empty_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    stringResource(R.string.clutch_empty_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        } else if (groups.isEmpty()) {
            NoSearchResults(stringResource(R.string.clutch_no_results), Modifier.padding(padding).padding(bottom = bottomInset))
        } else LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            groups.forEach { group ->
                    item(key = "hen_${group.hen.id}") {
                        val inOven = group.hen.inOven
                        val headerColor = if (inOven) ovenTileColor() else Color(0xFFFFDCC7)
                        val headerContent = if (inOven) MaterialTheme.colorScheme.onSurface else Color(0xFF3A1200)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = headerColor,
                            onClick = {
                                hiddenHens = if (group.hen.id in hiddenHens) {
                                    hiddenHens - group.hen.id
                                } else {
                                    hiddenHens + group.hen.id
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ChickenPhoto(
                                    group.hen,
                                    Modifier.size(40.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    oven = inOven,
                                    emojiSize = 20.sp,
                                    background = if (inOven) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    },
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        group.hen.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = headerContent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        shortAgeLabel(group.hen.birthDate),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = headerContent,
                                    )
                                }
                                if (inOven) {
                                    Icon(
                                        PonaroIcons.OvenGen,
                                        contentDescription = stringResource(R.string.clutch_in_oven),
                                        tint = headerContent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Icon(
                                    if (group.hen.id in hiddenHens) Icons.Rounded.KeyboardArrowDown
                                    else Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = if (group.hen.id in hiddenHens) {
                                        stringResource(R.string.clutch_show_clutches_of, group.hen.name)
                                    } else {
                                        stringResource(R.string.clutch_hide_clutches_of, group.hen.name)
                                    },
                                    tint = headerContent,
                                )
                            }
                        }
                    }
                    if (group.hen.id !in hiddenHens) {
                        items(group.clutches, key = { "clutch_${it.id}" }) { clutch ->
                            ClutchCard(
                                clutch = clutch,
                                henName = group.hen.name,
                                oven = group.hen.inOven,
                                chicks = state.chicksByClutch[clutch.id].orEmpty(),
                                breeds = state.breeds,
                                zones = state.zones,
                                expanded = clutch.id in expandedClutches,
                                onToggle = {
                                    expandedClutches = if (clutch.id in expandedClutches) {
                                        expandedClutches - clutch.id
                                    } else {
                                        expandedClutches + clutch.id
                                    }
                                },
                                onCalendar = {
                                    addClutchToCalendar(
                                        context,
                                        clutchName(group.hen.name, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat),
                                        clutch.startDay,
                                        clutchEnd(clutch.startDay, clutch.endDay),
                                    )
                                },
                                onEdit = { editing = clutch },
                                onDelete = { toDelete = clutch },
                            )
                        }
                    }
                }
            }
            PonaroSnackbarHost(
                snackbar.hostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = padding.calculateTopPadding()),
            )
        }
    }

    if (showAdd) {
        ClutchDialog(
            hens = state.hens,
            initialHenId = state.hens.firstOrNull()?.id,
            onDismiss = { showAdd = false },
            onSave = viewModel::save,
        )
    }

    editing?.let { clutch ->
        state.chickens[clutch.henId]?.let { hen ->
            ClutchDialog(
                hens = listOf(hen),
                initialHenId = hen.id,
                existing = clutch,
                onDismiss = { editing = null },
                onSave = viewModel::save,
                associatedChickens = state.chicksByClutch[clutch.id].orEmpty(),
                breeds = state.breeds,
                zones = state.zones,
                onBirthDateAfterDeparture = { chickens ->
                    val names = formatNameList(
                        chickens.sortedBy { it.name.lowercase() }.map { it.name },
                    )
                    snackbar.show(
                        context.getString(R.string.clutch_birth_dates_after_departure, names),
                        durationMillis = 10_000L,
                        boldText = names,
                    )
                },
                snackbar = snackbar,
            )
        }
    }

    toDelete?.let { clutch ->
        val henName = state.chickens[clutch.henId]?.name ?: stringResource(R.string.clutch_hen_fallback)
        ConfirmDialog(
            title = stringResource(R.string.clutch_delete_title),
            text = clutchName(henName, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay), clutchFormat),
            onConfirm = { viewModel.delete(clutch) },
            onDismiss = { toDelete = null },
        )
    }
}
