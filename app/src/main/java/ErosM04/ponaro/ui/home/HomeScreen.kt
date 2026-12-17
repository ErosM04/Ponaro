package ErosM04.ponaro.ui.home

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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import ErosM04.ponaro.ui.theme.ponaroFabColors
import ErosM04.ponaro.util.formatDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: ErosM04.ponaro.data.PonaroRepository,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val viewModel: HomeViewModel = viewModel(factory = viewModelFactory {
        initializer { HomeViewModel(repository, app.homeDefaults) }
    })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var viewer by remember { mutableStateOf<String?>(null) }
    var pendingOven by remember { mutableStateOf<Chicken?>(null) }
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
        filterChickens(state.chickens, filters, state.clutchCounts, LocalDate.now())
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
    val (fabContainer, fabContent) = ponaroFabColors()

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
                        Text("Ponaro", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${state.chickens.size} ${if (state.chickens.size == 1) "gallina" else "galline"} nel pollaio",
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
                            state.sortBy,
                            listOf(SortBy.NAME, SortBy.BIRTH, SortBy.ADDED, SortBy.ZONE),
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
        floatingActionButton = {
            if (state.chickens.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAdd,
                    containerColor = fabContainer,
                    contentColor = fabContent,
                    shape = PonaroShape,
                    elevation = FloatingActionButtonDefaults.elevation(6.dp),
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Aggiungi") },
                )
            }
        },
    ) { padding ->
        if (state.chickens.isEmpty()) {
            EmptyHome(onAdd, Modifier.padding(padding))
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
                                ChickenGridCard(
                                    chicken = chicken,
                                    breed = state.breeds[chicken.breedId],
                                    zone = state.zones[chicken.zoneId],
                                    clutchCount = state.clutchCounts[chicken.id] ?: 0,
                                    expanded = chicken.id in state.expanded,
                                    onToggle = { viewModel.toggleExpanded(chicken.id) },
                                    onEdit = { onEdit(chicken.id) },
                                    onOven = { pendingOven = chicken },
                                    onOpenPhoto = { viewer = it },
                                )
                            }
                        }
                    }
                } else {
                    items(visibleChickens, key = { it.id }) { chicken ->
                        ChickenGridCard(
                            chicken = chicken,
                            breed = state.breeds[chicken.breedId],
                            zone = state.zones[chicken.zoneId],
                            clutchCount = state.clutchCounts[chicken.id] ?: 0,
                            expanded = chicken.id in state.expanded,
                            onToggle = { viewModel.toggleExpanded(chicken.id) },
                            onEdit = { onEdit(chicken.id) },
                            onOven = { pendingOven = chicken },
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
                                ChickenListCard(
                                    chicken = chicken,
                                    breed = state.breeds[chicken.breedId],
                                    zone = state.zones[chicken.zoneId],
                                    clutchCount = state.clutchCounts[chicken.id] ?: 0,
                                    expanded = chicken.id in state.expanded,
                                    onToggle = { viewModel.toggleExpanded(chicken.id) },
                                    onEdit = { onEdit(chicken.id) },
                                    onOven = { pendingOven = chicken },
                                    onOpenPhoto = { viewer = it },
                                )
                            }
                        }
                    }
                } else {
                    items(visibleChickens, key = { it.id }) { chicken ->
                        ChickenListCard(
                            chicken = chicken,
                            breed = state.breeds[chicken.breedId],
                            zone = state.zones[chicken.zoneId],
                            clutchCount = state.clutchCounts[chicken.id] ?: 0,
                            expanded = chicken.id in state.expanded,
                            onToggle = { viewModel.toggleExpanded(chicken.id) },
                            onEdit = { onEdit(chicken.id) },
                            onOven = { pendingOven = chicken },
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

    pendingOven?.let { chicken ->
        val male = chicken.sex == Sex.MALE
        ConfirmDialog(
            title = "Mettere ${chicken.name} in forno?",
            text = "${if (male) "Il gallo" else "La gallina"} sarà ${if (male) "spostato" else "spostata"} " +
                "nella schermata Forno. Verranno eliminate tutte le foto tranne la principale.",
            confirmLabel = "In forno",
            onConfirm = {
                scope.launch {
                    val extra = repository.sendToOven(chicken, LocalDate.now().toEpochDay())
                    extra.forEach { PhotoStore.delete(context, it) }
                }
            },
            onDismiss = { pendingOven = null },
        )
    }

    if (showFilters) {
        ChickenFilterSheet(
            result = filterResult,
            breeds = state.breeds,
            zones = state.zones,
            includeDeparture = false,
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

@Composable
private fun ChickenListCard(
    chicken: Chicken,
    breed: Breed?,
    zone: Zone?,
    clutchCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onOven: () -> Unit,
    onOpenPhoto: (String) -> Unit,
) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column {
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
                        IconButton(onClick = onOven, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                            Icon(
                                Icons.Rounded.Whatshot,
                                contentDescription = "Metti in forno",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.error,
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
            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExpandedDetails(chicken, clutchCount, compact = false, onOpenPhoto = onOpenPhoto)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChickenGridCard(
    chicken: Chicken,
    breed: Breed?,
    zone: Zone?,
    clutchCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onOven: () -> Unit,
    onOpenPhoto: (String) -> Unit,
) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column {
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
                        Icons.Rounded.Whatshot,
                        contentDescription = "Metti in forno",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOven)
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
            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExpandedDetails(chicken, clutchCount, compact = true, onOpenPhoto = onOpenPhoto)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandedDetails(
    chicken: Chicken,
    clutchCount: Int,
    compact: Boolean,
    onOpenPhoto: (String) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val addedDay = Instant.ofEpochMilli(chicken.addedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        // In the 2-column grid each value gets a full row so it can't be clipped.
        if (compact) {
            Detail("Nascita", formatDate(chicken.birthDate), Modifier.fillMaxWidth())
            Detail("Aggiunta", formatDate(addedDay), Modifier.fillMaxWidth())
            if (chicken.sex != Sex.MALE) Detail("Covate", clutchCount.toString(), Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Detail("Nascita", formatDate(chicken.birthDate), Modifier.weight(0.9f))
                Detail("Aggiunta", formatDate(addedDay), Modifier.weight(1.4f))
                if (chicken.sex != Sex.MALE) Detail("Covate", clutchCount.toString(), Modifier.weight(0.9f))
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
        val extraPhotos = chicken.photos.drop(1)
        if (extraPhotos.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                extraPhotos.forEach { path ->
                    AsyncImage(
                        model = PhotoStore.thumbFile(context, path),
                        contentDescription = chicken.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (compact) 62.dp else 82.dp)
                            .clip(PonaroShape)
                            .clickable { onOpenPhoto(path) },
                    )
                }
            }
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
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text("🐔", fontSize = if (rounded) 30.sp else 44.sp)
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
private fun EmptyHome(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val (fabContainer, fabContent) = ponaroFabColors()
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
            Text("🐔", fontSize = 60.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text("Il pollaio è vuoto", style = MaterialTheme.typography.headlineSmall, color = Color.Black)
        Text(
            "Aggiungi la tua prima gallina per iniziare a tenerne traccia.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Black,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(18.dp))
        ExtendedFloatingActionButton(
            onClick = onAdd,
            containerColor = fabContainer,
            contentColor = fabContent,
            shape = PonaroShape,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Aggiungi gallina") },
        )
    }
}
