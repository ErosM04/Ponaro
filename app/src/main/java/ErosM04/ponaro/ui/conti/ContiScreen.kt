package ErosM04.ponaro.ui.conti

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.MovementCsvLabels
import ErosM04.ponaro.data.MovementFilters
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.filterMovements
import ErosM04.ponaro.data.movementDisplayName
import ErosM04.ponaro.data.movementTotals
import ErosM04.ponaro.data.movementYear
import ErosM04.ponaro.data.movementYearReports
import ErosM04.ponaro.data.movementsCsv
import ErosM04.ponaro.data.sortMovements
import java.time.LocalDate
import ErosM04.ponaro.ui.LocalBottomBarInset
import ErosM04.ponaro.ui.components.ChickenFilterButton
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.SortMenu
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroFabColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Conti screen with balance, movement list, search, filters and sorting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContiScreen(
    repository: PonaroRepository,
    onOpenSettings: () -> Unit,
    onAddMovement: (MovementCategory) -> Unit,
    onEditMovement: (Movement) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val viewModel: ContiViewModel = viewModel(factory = viewModelFactory {
        initializer { ContiViewModel(repository, app.contiDefaults) }
    })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val salePrefix = stringResource(R.string.conti_sale_prefix)
    val purchasePrefix = stringResource(R.string.conti_purchase_prefix)
    val categoryLabels = MovementCategory.entries.associateWith { stringResource(it.labelRes) }
    val titleOf = { movement: Movement -> movementDisplayName(movement, salePrefix, purchasePrefix) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable(stateSaver = MovementFiltersSaver) {
        mutableStateOf(MovementFilters())
    }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Movement?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    val filterResult = filterMovements(state.movements, filters, query, titleOf)
    LaunchedEffect(filterResult.filters) {
        if (filterResult.filters != filters) filters = filterResult.filters
    }
    val visible = sortMovements(
        filterResult.movements,
        state.sortBy,
        state.ascending,
        titleOf,
    ) { categoryLabels.getValue(it) }
    val balance = visible.sumOf { it.amountCents }
    val totals = movementTotals(visible)
    val latestMovement = visible.maxWithOrNull(compareBy<Movement> { it.date }.thenBy { it.id })
    val previousBalance = balance - (latestMovement?.amountCents ?: 0L)
    val yearReports = movementYearReports(state.movements, LocalDate.now().year)
    val reportYears = yearReports.map { it.year }.toSet()
    val mainMovements = if (searchActive) visible else visible.filter { movementYear(it) !in reportYears }
    val showYearReports = !searchActive && yearReports.isNotEmpty()
    val (fabContainer, fabContent) = ponaroFabColors()
    val bottomInset = LocalBottomBarInset.current
    val scope = rememberCoroutineScope()
    val csvLabels = MovementCsvLabels(
        headers = listOf(
            stringResource(R.string.conti_csv_header_date),
            stringResource(R.string.conti_csv_header_type),
            stringResource(R.string.conti_csv_header_category),
            stringResource(R.string.conti_csv_header_name),
            stringResource(R.string.conti_csv_header_quantity),
            stringResource(R.string.conti_csv_header_unit),
            stringResource(R.string.conti_csv_header_unit_price),
            stringResource(R.string.conti_csv_header_amount),
        ),
        income = stringResource(R.string.conti_income),
        expense = stringResource(R.string.conti_expense),
        neutral = stringResource(R.string.conti_csv_type_neutral),
        unitKg = stringResource(R.string.conti_unit_kg),
        unitPieces = stringResource(R.string.conti_unit_pieces),
        salePrefix = salePrefix,
        purchasePrefix = purchasePrefix,
    )
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val csv = movementsCsv(state.movements, csvLabels) { categoryLabels.getValue(it) }
        scope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error(context.getString(R.string.backup_error_write))
                }.fold(
                    onSuccess = { context.getString(R.string.conti_csv_exported) },
                    onFailure = { context.getString(R.string.conti_csv_export_failed, it.message.orEmpty()) },
                )
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = {
                        Column {
                            Text(stringResource(R.string.conti_title), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                pluralStringResource(
                                    R.plurals.conti_movement_count,
                                    state.movements.size,
                                    state.movements.size,
                                ),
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
                                filters = MovementFilters()
                                showFilters = false
                            }
                        }
                        IconButton(onClick = viewModel::toggleOrder, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (state.ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = if (state.ascending) {
                                    stringResource(R.string.conti_order_asc)
                                } else {
                                    stringResource(R.string.conti_order_desc)
                                },
                            )
                        }
                        SortMenu(
                        selected = state.sortBy,
                        options = MovementSortBy.entries,
                        labelRes = { it.labelRes },
                        onSort = viewModel::setSort,
                        description = stringResource(R.string.conti_sort),
                    )
                        IconButton(
                            onClick = { exportLauncher.launch("ponaro-movimenti-${LocalDate.now()}.csv") },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(PonaroIcons.FileExport, contentDescription = stringResource(R.string.conti_csv_export_cd))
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
                            placeholder = stringResource(R.string.conti_search_placeholder),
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
            Column(
                modifier = Modifier.padding(bottom = bottomInset),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (menuOpen) {
                    MovementCategory.entries.forEach { category ->
                        ExtendedFloatingActionButton(
                            onClick = {
                                menuOpen = false
                                onAddMovement(category)
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = PonaroShape,
                            elevation = FloatingActionButtonDefaults.elevation(4.dp),
                            icon = { MovementCategoryIcon(category, Modifier.size(24.dp)) },
                            text = { Text(stringResource(category.labelRes)) },
                        )
                    }
                }
                ExtendedFloatingActionButton(
                    onClick = { menuOpen = !menuOpen },
                    containerColor = if (menuOpen) MaterialTheme.colorScheme.secondaryContainer else fabContainer,
                    contentColor = if (menuOpen) MaterialTheme.colorScheme.onSecondaryContainer else fabContent,
                    shape = PonaroShape,
                    elevation = FloatingActionButtonDefaults.elevation(6.dp),
                    icon = {
                        Icon(
                            if (menuOpen) Icons.Rounded.Close else Icons.Rounded.Add,
                            contentDescription = null,
                        )
                    },
                    text = {
                        Text(stringResource(if (menuOpen) R.string.conti_cancel else R.string.conti_add))
                    },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 8.dp,
                bottom = (if (menuOpen) 360.dp else 100.dp) + bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "balance") {
                BalanceCard(balance, previousBalance, totals.incomeCents, totals.expenseCents)
            }
            item(key = "movements_header") {
                Text(
                    stringResource(R.string.conti_movements),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (state.movements.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.conti_no_movements),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    )
                }
            } else if (mainMovements.isEmpty()) {
                item(key = "no_results") {
                    Text(
                        stringResource(R.string.conti_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    )
                }
            } else {
                items(mainMovements, key = { it.id }) { movement ->
                    ContiMovementCard(
                        movement = movement,
                        title = titleOf(movement),
                        chickensById = state.chickensById,
                        onEdit = { onEditMovement(movement) },
                        onDelete = { pendingDelete = movement },
                    )
                }
            }
            if (showYearReports) {
                items(yearReports, key = { "year-${it.year}" }) { report ->
                    var expanded by rememberSaveable(report.year) { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        YearReportCard(
                            report = report,
                            expanded = expanded,
                            onToggle = { expanded = !expanded },
                        )
                        if (expanded) {
                            val yearMovements = sortMovements(
                                report.movements,
                                state.sortBy,
                                state.ascending,
                                titleOf,
                            ) { categoryLabels.getValue(it) }
                            yearMovements.forEach { movement ->
                                ContiMovementCard(
                                    movement = movement,
                                    title = titleOf(movement),
                                    chickensById = state.chickensById,
                                    onEdit = { onEditMovement(movement) },
                                    onDelete = { pendingDelete = movement },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        ContiFilterSheet(
            result = filterResult,
            onChange = { filters = it },
            onReset = { filters = MovementFilters() },
            onDismiss = { showFilters = false },
        )
    }

    pendingDelete?.let { movement ->
        ConfirmDialog(
            title = stringResource(R.string.conti_delete_title),
            text = stringResource(R.string.conti_delete_text),
            onConfirm = { viewModel.delete(movement) },
            onDismiss = { pendingDelete = null },
        )
    }
}
