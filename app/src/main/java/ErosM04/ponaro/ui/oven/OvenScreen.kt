package ErosM04.ponaro.ui.oven

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.ChickenFilters
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.data.filterChickens
import ErosM04.ponaro.ui.components.ChickenFilterButton
import ErosM04.ponaro.ui.components.ChickenFilterSheet
import ErosM04.ponaro.ui.components.ChickenFiltersSaver
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.PhotoSource
import ErosM04.ponaro.ui.components.PhotoViewerDialog
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.SortMenu
import ErosM04.ponaro.ui.components.ZoneHeaderTile
import ErosM04.ponaro.ui.LocalBottomBarInset
import ErosM04.ponaro.ui.components.filterZoneGroups
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroFabColors
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Oven screen listing the chickens in the oven, with search, filters and sorting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OvenScreen(
    repository: PonaroRepository,
    onEdit: (Long) -> Unit,
    onHome: () -> Unit,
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
    val (fabContainer, fabContent) = ponaroFabColors()
    val bottomInset = LocalBottomBarInset.current
    val filterResult = remember(state.chickens, state.breeds, state.clutchCounts, filters) {
        filterChickens(
            state.chickens,
            filters,
            state.clutchCounts,
            LocalDate.now(),
            includeDeath = true,
            breeds = state.breeds,
        )
    }
    LaunchedEffect(filterResult.filters) {
        if (filterResult.filters != filters) filters = filterResult.filters
    }
    val visibleChickens = filterResult.chickens.filter { matchesSearch(it.name, query) }
    val visibleIds = filterResult.chickens.mapTo(HashSet()) { it.id }
    val visibleGroups = filterZoneGroups(state.zoneGroups, visibleIds, query)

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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                title = {
                    Column {
                        Text(stringResource(R.string.oven_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            pluralStringResource(R.plurals.oven_hen_count, state.chickens.size, state.chickens.size),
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
                                contentDescription = if (state.ascending) stringResource(R.string.oven_order_asc) else stringResource(R.string.oven_order_desc),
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
                                contentDescription = if (state.grid) stringResource(R.string.oven_view_list) else stringResource(R.string.oven_view_grid),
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
                        placeholder = stringResource(R.string.oven_search_placeholder),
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
            ExtendedFloatingActionButton(
                onClick = onHome,
                containerColor = fabContainer,
                contentColor = fabContent,
                shape = PonaroShape,
                elevation = FloatingActionButtonDefaults.elevation(6.dp),
                modifier = Modifier.padding(bottom = bottomInset),
                icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                text = { Text(stringResource(R.string.nav_home)) },
            )
        },
    ) { padding ->
        if (state.chickens.isEmpty()) {
            EmptyOven(Modifier.padding(padding).padding(bottom = bottomInset))
        } else if (visibleChickens.isEmpty()) {
            NoSearchResults(stringResource(R.string.oven_no_results), Modifier.padding(padding).padding(bottom = bottomInset))
        } else if (state.grid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp + bottomInset),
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
                                    breeds = state.breeds,
                                    zone = state.zones[chicken.zoneId],
                                    clutchCount = state.clutchCounts[chicken.id] ?: 0,
                                    movementAmount = state.movementAmounts[chicken.id],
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
                                    breeds = state.breeds,
                            zone = state.zones[chicken.zoneId],
                            clutchCount = state.clutchCounts[chicken.id] ?: 0,
                            movementAmount = state.movementAmounts[chicken.id],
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
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp + bottomInset),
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
                                    breeds = state.breeds,
                                    zone = state.zones[chicken.zoneId],
                                    clutchCount = state.clutchCounts[chicken.id] ?: 0,
                                    movementAmount = state.movementAmounts[chicken.id],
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
                                    breeds = state.breeds,
                            zone = state.zones[chicken.zoneId],
                            clutchCount = state.clutchCounts[chicken.id] ?: 0,
                            movementAmount = state.movementAmounts[chicken.id],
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
        val hasMovement = chicken.id in state.movementChickenIds
        ConfirmDialog(
            title = buildAnnotatedString {
                val full = stringResource(R.string.oven_resurrect_title, chicken.name)
                val start = full.indexOf(chicken.name)
                append(full.substring(0, start))
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(chicken.name) }
                append(full.substring(start + chicken.name.length))
            },
            text = stringResource(
                when {
                    male && hasMovement -> R.string.oven_resurrect_text_male_movement
                    male -> R.string.oven_resurrect_text_male
                    hasMovement -> R.string.oven_resurrect_text_female_movement
                    else -> R.string.oven_resurrect_text_female
                },
            ),
            confirmLabel = stringResource(R.string.oven_resurrect_confirm),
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
