package ErosM04.ponaro.ui.oven

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.ChickenFilters
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.filterChickens
import ErosM04.ponaro.ui.components.AgeBadge
import ErosM04.ponaro.ui.components.CharacteristicChips
import ErosM04.ponaro.ui.components.ChickenFilterButton
import ErosM04.ponaro.ui.components.ChickenFilterSheet
import ErosM04.ponaro.ui.components.ChickenFiltersSaver
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.EggBadge
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.PhotoSource
import ErosM04.ponaro.ui.components.PhotoViewerDialog
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.SexBadge
import ErosM04.ponaro.ui.components.ZoneBadge
import ErosM04.ponaro.ui.components.ZoneHeaderTile
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroDarkTheme
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.util.formatDate
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OvenScreen(
    repository: PonaroRepository,
    onEdit: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val viewModel: OvenViewModel = viewModel(factory = viewModelFactory {
        initializer { OvenViewModel(repository, app.ovenDefaults) }
    })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var viewer by remember { mutableStateOf<String?>(null) }
    var pendingResurrect by remember { mutableStateOf<Chicken?>(null) }
    // rememberSaveable: collapsing a zone survives switching tabs.
    var hiddenZones by rememberSaveable { mutableStateOf(listOf<Long>()) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable(stateSaver = ChickenFiltersSaver) {
        mutableStateOf(ChickenFilters())
    }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val filterResult = remember(state.chickens, state.clutchCounts, filters) {
        filterChickens(
            state.chickens,
            filters,
            state.clutchCounts,
            LocalDate.now(),
            includeDeath = true,
        )
    }
    LaunchedEffect(filterResult.filters) {
        if (filterResult.filters != filters) filters = filterResult.filters
    }
    val visibleChickens = filterResult.chickens.filter { matchesSearch(it.name, query) }
    val visibleIds = filterResult.chickens.mapTo(HashSet()) { it.id }
    val visibleGroups = state.zoneGroups.mapNotNull { group ->
        group.chickens.filter { it.id in visibleIds && matchesSearch(it.name, query) }
            .takeIf { it.isNotEmpty() }
            ?.let { group.copy(chickens = it) }
    }

    // Sort and order are restored with the screen, so only a real change scrolls back to the top.
    var lastOrder by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.sortBy, state.ascending) {
        val order = "${state.sortBy}-${state.ascending}"
        if (lastOrder != null && lastOrder != order) {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
        }
        lastOrder = order
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                title = {
                    Column {
                        Text("Forno", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${state.chickens.size} ${if (state.chickens.size == 1) "gallina" else "galline"} in forno",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    SearchIconButton(searchActive) {
                        searchActive = !searchActive
                        if (!searchActive) {
                            query = ""
                            filters = ChickenFilters()
                            showFilters = false
                        }
                    }
                    if (!searchActive) {
                        IconButton(onClick = viewModel::toggleOrder, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (state.ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = if (state.ascending) "Ordine crescente" else "Ordine decrescente",
                            )
                        }
                        SortMenu(
                            selected = state.sortBy,
                            options = SortBy.entries.filter { it != SortBy.ADDED },
                            onSort = viewModel::setSort,
                        )
                        IconButton(onClick = viewModel::toggleGrid, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (state.grid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (state.grid) "Vista a elenco" else "Vista a griglia",
                            )
                        }
                    }
                    SettingsIconButton(onOpenSettings)
                },
            )
            if (searchActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Cerca galline",
                        modifier = Modifier.weight(1f),
                    )
                    ChickenFilterButton(
                        active = filterResult.filters.isActive,
                        onClick = {
                            keyboard?.hide()
                            showFilters = true
                        },
                    )
                }
            }
            }
        },
    ) { padding ->
        if (state.chickens.isEmpty()) {
            EmptyOven(Modifier.padding(padding))
        } else if (visibleChickens.isEmpty()) {
            NoSearchResults("Nessuna gallina trovata.", Modifier.padding(padding))
        } else if (state.grid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (visibleGroups.isNotEmpty()) {
                    visibleGroups.forEach { group ->
                        val zoneKey = group.zone?.id ?: -1L
                        item(key = "zone_$zoneKey", span = { GridItemSpan(maxLineSpan) }) {
                            ZoneHeaderTile(
                                zone = group.zone,
                                count = group.chickens.size,
                                hidden = zoneKey in hiddenZones,
                                pinned = group.zone?.pinned == true,
                                onTogglePin = group.zone?.let { zone -> { viewModel.toggleZonePin(zone) } },
                                onToggle = {
                                    hiddenZones = if (zoneKey in hiddenZones) hiddenZones - zoneKey
                                    else hiddenZones + zoneKey
                                },
                            )
                        }
                        if (zoneKey !in hiddenZones) {
                            items(group.chickens, key = { it.id }) { chicken ->
                                OvenCard(
                                    chicken = chicken,
                                    breed = state.breeds[chicken.breedId],
                                    zone = state.zones[chicken.zoneId],
                                    clutchCount = state.clutchCounts[chicken.id] ?: 0,
                                    grid = true,
                                    expanded = chicken.id in state.expanded,
                                    onToggle = { viewModel.toggleExpanded(chicken.id) },
                                    onResurrect = { pendingResurrect = chicken },
                                    onEdit = { onEdit(chicken.id) },
                                    onOpenPhoto = { viewer = it },
                                )
                            }
                        }
                    }
                } else {
                    items(visibleChickens, key = { it.id }) { chicken ->
                        OvenCard(
                            chicken = chicken,
                            breed = state.breeds[chicken.breedId],
                            zone = state.zones[chicken.zoneId],
                            clutchCount = state.clutchCounts[chicken.id] ?: 0,
                            grid = true,
                            expanded = chicken.id in state.expanded,
                            onToggle = { viewModel.toggleExpanded(chicken.id) },
                            onResurrect = { pendingResurrect = chicken },
                            onEdit = { onEdit(chicken.id) },
                            onOpenPhoto = { viewer = it },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (visibleGroups.isNotEmpty()) {
                    visibleGroups.forEach { group ->
                        val zoneKey = group.zone?.id ?: -1L
                        item(key = "zone_$zoneKey") {
                            ZoneHeaderTile(
                                zone = group.zone,
                                count = group.chickens.size,
                                hidden = zoneKey in hiddenZones,
                                pinned = group.zone?.pinned == true,
                                onTogglePin = group.zone?.let { zone -> { viewModel.toggleZonePin(zone) } },
                                onToggle = {
                                    hiddenZones = if (zoneKey in hiddenZones) hiddenZones - zoneKey
                                    else hiddenZones + zoneKey
                                },
                            )
                        }
                        if (zoneKey !in hiddenZones) {
                            items(group.chickens, key = { it.id }) { chicken ->
                                OvenCard(
                                    chicken = chicken,
                                    breed = state.breeds[chicken.breedId],
                                    zone = state.zones[chicken.zoneId],
                                    clutchCount = state.clutchCounts[chicken.id] ?: 0,
                                    grid = false,
                                    expanded = chicken.id in state.expanded,
                                    onToggle = { viewModel.toggleExpanded(chicken.id) },
                                    onResurrect = { pendingResurrect = chicken },
                                    onEdit = { onEdit(chicken.id) },
                                    onOpenPhoto = { viewer = it },
                                )
                            }
                        }
                    }
                } else {
                    items(visibleChickens, key = { it.id }) { chicken ->
                        OvenCard(
                            chicken = chicken,
                            breed = state.breeds[chicken.breedId],
                            zone = state.zones[chicken.zoneId],
                            clutchCount = state.clutchCounts[chicken.id] ?: 0,
                            grid = false,
                            expanded = chicken.id in state.expanded,
                            onToggle = { viewModel.toggleExpanded(chicken.id) },
                            onResurrect = { pendingResurrect = chicken },
                            onEdit = { onEdit(chicken.id) },
                            onOpenPhoto = { viewer = it },
                        )
                    }
                }
            }
        }
    }

    viewer?.let { path ->
        PhotoViewerDialog(source = PhotoSource.Stored(path), onDismiss = { viewer = null })
    }

    pendingResurrect?.let { chicken ->
        val male = chicken.sex == Sex.MALE
        ConfirmDialog(
            title = buildAnnotatedString {
                append("Riportare ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(chicken.name) }
                append(" in vita?")
            },
            text = "${if (male) "Il gallo" else "La gallina"} tornerà tra quelle vive in Home.",
            confirmLabel = "Riporta in vita",
            onConfirm = { scope.launch { repository.resurrect(chicken) } },
            onDismiss = { pendingResurrect = null },
            destructive = false,
        )
    }

    if (showFilters) {
        ChickenFilterSheet(
            result = filterResult,
            breeds = state.breeds,
            zones = state.zones,
            includeDeparture = true,
            onChange = { filters = it },
            onReset = { filters = ChickenFilters() },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun SortMenu(selected: SortBy, options: List<SortBy>, onSort: (SortBy) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Ordina")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp)) },
                    leadingIcon = {
                        if (option == selected) Icon(Icons.Rounded.Check, contentDescription = null)
                    },
                    onClick = {
                        onSort(option)
                        open = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OvenCard(
    chicken: Chicken,
    breed: Breed?,
    zone: Zone?,
    clutchCount: Int,
    grid: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onResurrect: () -> Unit,
    onEdit: () -> Unit,
    onOpenPhoto: (String) -> Unit,
) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ovenTileColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column {
            if (grid) {
                Box {
                    ChickenPhoto(
                        chicken,
                        Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                        rounded = false,
                        onClick = { chicken.photos.firstOrNull()?.let(onOpenPhoto) },
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f), CircleShape),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            PonaroIcons.HeartPlus,
                            contentDescription = "Riporta in vita",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onResurrect)
                                .padding(7.dp),
                        )
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Modifica",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onEdit)
                                .padding(7.dp),
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Riduci" else "Espandi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggle)
                                .padding(7.dp)
                                .rotate(arrow),
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        chicken.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SexBadge(chicken.sex)
                        if (chicken.sex == Sex.FEMALE) {
                            EggBadge(chicken.laysEggs)
                        }
                        AgeBadge(chicken.birthDate)
                    }
                    Text(
                        breed?.name ?: "Razza ?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ZoneBadge(zone)
                }
            } else {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChickenPhoto(
                        chicken,
                        Modifier.size(68.dp),
                        onClick = { chicken.photos.firstOrNull()?.let(onOpenPhoto) },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                chicken.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onResurrect, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                                Icon(
                                    PonaroIcons.HeartPlus,
                                    contentDescription = "Riporta in vita",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Modifica",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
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
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Riduci" else "Espandi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(arrow),
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    OvenDetails(chicken, clutchCount, grid)
                }
            }
        }
    }
}

@Composable
private fun OvenDetails(
    chicken: Chicken,
    clutchCount: Int,
    grid: Boolean,
) {
    Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // In the 2-column grid each value gets a full row so it can't be clipped.
        if (grid) {
            Detail("Nascita", formatDate(chicken.birthDate), Modifier.fillMaxWidth())
            Detail("Dipartita", formatDate(chicken.deathDate), Modifier.fillMaxWidth())
            if (chicken.sex != Sex.MALE) Detail("Covate", clutchCount.toString(), Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Detail("Nascita", formatDate(chicken.birthDate), Modifier.weight(1f))
                Detail("Dipartita", formatDate(chicken.deathDate), Modifier.weight(1f))
                if (chicken.sex != Sex.MALE) Detail("Covate", clutchCount.toString(), Modifier.weight(0.8f))
            }
        }
        CharacteristicChips(
            ovaiola = chicken.ovaiola,
            carne = chicken.carne,
            ornamentale = chicken.ornamentale,
            nana = chicken.nana,
            particolarita = chicken.particolarita,
            onlyActive = true,
            gigante = chicken.gigante,
        )
        if (chicken.notes.isNotBlank()) {
            Text(
                "Note: ${chicken.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Detail(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ChickenPhoto(
    chicken: Chicken,
    modifier: Modifier,
    rounded: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val shape = if (rounded) PonaroShape else RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text("🍗", fontSize = if (rounded) 30.sp else 44.sp)
        chicken.photos.firstOrNull()?.let { path ->
            AsyncImage(
                model = PhotoStore.thumbFile(context, path),
                contentDescription = chicken.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun EmptyOven(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("🍗", fontSize = 60.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text("Il forno è vuoto", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Le galline mangiate o vendute compariranno qui.",
            style = MaterialTheme.typography.bodyMedium,
            color = if (ponaroDarkTheme()) androidx.compose.ui.graphics.Color.Black
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
