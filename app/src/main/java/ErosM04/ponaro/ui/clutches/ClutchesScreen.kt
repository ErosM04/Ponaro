package ErosM04.ponaro.ui.clutches

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.components.AgeBadge
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.EggBadge
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.SexBadge
import ErosM04.ponaro.ui.components.ZoneBadge
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.ui.theme.ponaroFabColors
import ErosM04.ponaro.util.addClutchToCalendar
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate
import ErosM04.ponaro.util.shortAgeLabel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClutchesScreen(repository: PonaroRepository, onOpenSettings: () -> Unit) {
    val viewModel: ClutchesViewModel = viewModel(factory = viewModelFactory {
        initializer { ClutchesViewModel(repository) }
    })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Clutch?>(null) }
    var editing by remember { mutableStateOf<Clutch?>(null) }
    var hiddenHens by remember { mutableStateOf(setOf<Long>()) }
    var expandedClutches by remember { mutableStateOf(setOf<Long>()) }
    var hideOven by remember { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val hasOven = state.groups.any { it.hen.inOven }
    val groups = (if (hideOven) state.groups.filter { !it.hen.inOven } else state.groups)
        .filter { matchesSearch(it.hen.name, query) }
    val totalClutches = groups.sumOf { it.clutches.size }
    val (fabContainer, fabContent) = ponaroFabColors()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text("Covate", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Totale: $totalClutches",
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
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        if (hiding) "Nascoste galline in forno" else "Mostrate galline in forno",
                                    )
                                }
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                if (hideOven) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hideOven) {
                                    "Mostra galline in forno"
                                } else {
                                    "Nascondi galline in forno"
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
                    placeholder = "Cerca covate",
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
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Nuova covata") },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
        if (state.groups.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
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
                    "Nessuna covata",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    "Aggiungi una covata scegliendo la gallina covatrice.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        } else if (groups.isEmpty()) {
            NoSearchResults("Nessuna covata trovata.", Modifier.padding(padding))
        } else LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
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
                                HenPhoto(group.hen, Modifier.size(40.dp))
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
                                        contentDescription = "In forno",
                                        tint = headerContent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Icon(
                                    if (group.hen.id in hiddenHens) Icons.Rounded.KeyboardArrowDown
                                    else Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = if (group.hen.id in hiddenHens) {
                                        "Mostra covate di ${group.hen.name}"
                                    } else {
                                        "Nascondi covate di ${group.hen.name}"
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
                                        clutchName(group.hen.name, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay)),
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
                snackbarHostState,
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
            )
        }
    }

    toDelete?.let { clutch ->
        val henName = state.chickens[clutch.henId]?.name ?: "gallina"
        ConfirmDialog(
            title = "Eliminare la covata?",
            text = clutchName(henName, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay)),
            onConfirm = { viewModel.delete(clutch) },
            onDismiss = { toDelete = null },
        )
    }
}

/** Compact tile action; the outer box is the touch target, the padding sets the glyph size. */
@Composable
private fun TileAction(icon: ImageVector, description: String, tint: Color, onClick: () -> Unit) {
    Icon(
        icon,
        contentDescription = description,
        tint = tint,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(6.dp),
    )
}

@Composable
private fun ClutchCard(    clutch: Clutch,
    henName: String,
    oven: Boolean,
    chicks: List<Chicken>,
    breeds: Map<Long, Breed>,
    zones: Map<Long, Zone>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val end = clutchEnd(clutch.startDay, clutch.endDay)
    Surface(
        shape = PonaroShape,
        color = if (oven) ovenTileColor() else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("🥚", fontSize = 22.sp) }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            clutchName(henName, clutch.startDay, end),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TileAction(
                            icon = Icons.Rounded.CalendarMonth,
                            description = "Aggiungi al calendario",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onCalendar,
                        )
                        TileAction(
                            icon = Icons.Rounded.Delete,
                            description = "Elimina covata",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = onDelete,
                        )
                        TileAction(
                            icon = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            description = if (expanded) "Nascondi galline" else "Mostra galline",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onToggle,
                        )
                    }
                    Text(
                        "${formatDate(clutch.startDay)} → ${formatDate(end)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Uova: ${clutch.eggs?.toString() ?: "?"}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(
                            "Pulcini: ${clutch.chicks?.toString() ?: "?"}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    if (chicks.isEmpty()) {
                        Text(
                            "Nessuna gallina associata a questa covata.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        chicks.forEach { chick ->
                            ChickTile(
                                chicken = chick,
                                breed = breeds[chick.breedId],
                                zone = zones[chick.zoneId],
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        shape = PonaroShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Modifica covata")
                    }
                }
            }
        }
    }
}

/** Read-only copy of the compact Home/Forno tile shown inside an expanded clutch. */
@Composable
private fun ChickTile(chicken: Chicken, breed: Breed?, zone: Zone?) {
    val oven = chicken.inOven
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (oven) ovenTileColor() else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HenPhoto(chicken, Modifier.size(68.dp), oven = oven, large = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    chicken.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    SexBadge(chicken.sex)
                    if (chicken.sex == Sex.FEMALE) {
                        EggBadge(chicken.laysEggs)
                    }
                    AgeBadge(chicken.birthDate)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        breed?.name ?: "Razza ?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    ZoneBadge(zone)
                }
            }
        }
    }
}

@Composable
private fun HenPhoto(
    hen: Chicken,
    modifier: Modifier,
    oven: Boolean = hen.inOven,
    large: Boolean = false,
) {
    val context = LocalContext.current
    val shape = if (large) PonaroShape else RoundedCornerShape(12.dp)
    val background = if (oven) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (oven) "🍗" else "🐔", fontSize = if (large) 30.sp else 20.sp)
        hen.photos.firstOrNull()?.let { path ->
            AsyncImage(
                model = PhotoStore.thumbFile(context, path),
                contentDescription = hen.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
