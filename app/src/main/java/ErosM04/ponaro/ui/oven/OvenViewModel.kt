package ErosM04.ponaro.ui.oven

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.AppDefaults
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.OvenAppDefaults
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.ZoneGroup
import ErosM04.ponaro.data.assignedChickenIds
import ErosM04.ponaro.data.sortChickens
import ErosM04.ponaro.data.zoneGroupsOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Stato UI della schermata Forno. */
data class OvenState(
    val chickens: List<Chicken> = emptyList(),
    val breeds: Map<Long, Breed> = emptyMap(),
    val zones: Map<Long, Zone> = emptyMap(),
    val clutchCounts: Map<Long, Int> = emptyMap(),
    val movementChickenIds: Set<Long> = emptySet(),
    /** Importo in centesimi del movimento Carne/Pollo associato a ogni gallina. */
    val movementAmounts: Map<Long, Long> = emptyMap(),
    val zoneGroups: List<ZoneGroup> = emptyList(),
    val sortBy: SortBy = SortBy.DEPARTURE,
    val grid: Boolean = false,
    val expanded: Set<Long> = emptySet(),
    val ascending: Boolean = false,
)

/** ViewModel del Forno: compone lo stato delle galline in forno e gestisce ordinamento e vista. */
class OvenViewModel(
    private val repository: PonaroRepository,
    private val defaults: StateFlow<AppDefaults> = MutableStateFlow(OvenAppDefaults),
) : ViewModel() {
    private val sortBy = MutableStateFlow(defaults.value.sortBy)
    private val grid = MutableStateFlow(defaults.value.grid)
    private val expanded = MutableStateFlow<Set<Long>>(emptySet())
    private val ascending = MutableStateFlow(defaults.value.ascending)

    init {
        viewModelScope.launch {
            defaults.collect { value ->
                // Old saved defaults can still carry "Data di aggiunta", no longer offered in Forno.
                sortBy.value = if (value.sortBy == SortBy.ADDED) SortBy.NAME else value.sortBy
                grid.value = value.grid
                ascending.value = value.ascending
            }
        }
    }

    /** Dati grezzi combinati dai flussi del repository. */
    private data class Data(
        val chickens: List<Chicken>,
        val breeds: Map<Long, Breed>,
        val zones: Map<Long, Zone>,
        val clutchCounts: Map<Long, Int>,
        val movementChickenIds: Set<Long>,
        val movementAmounts: Map<Long, Long>,
    )

    private val data = combine(
        repository.chickens(),
        repository.breeds(),
        repository.zones(),
        repository.clutches(),
        repository.movements(),
    ) { chickens, breeds, zones, clutches, movements ->
        Data(
            chickens = chickens.filter { it.inOven },
            breeds = breeds.associateBy { it.id },
            zones = zones.associateBy { it.id },
            clutchCounts = clutches.groupingBy { it.henId }.eachCount(),
            movementChickenIds = assignedChickenIds(movements),
            movementAmounts = movements.asSequence()
                .filter {
                    it.chickenId != null &&
                        (it.category == MovementCategory.MEAT || it.category == MovementCategory.CHICKEN)
                }
                .associate { it.chickenId!! to it.amountCents },
        )
    }

    val state = combine(data, combine(sortBy, grid, expanded, ascending) { s, g, e, a ->
        Triple(s, g, e) to a
    }) { d, (options, isAscending) ->
        val (sort, isGrid, expandedIds) = options
        // Old saved defaults can still carry "Data di aggiunta", sorted by name as a fallback.
        val ordered = sortChickens(
            d.chickens,
            sort,
            isAscending,
            d.zones,
            addedSortsByName = true,
        )
        OvenState(
            chickens = ordered,
            breeds = d.breeds,
            zones = d.zones,
            clutchCounts = d.clutchCounts,
            movementChickenIds = d.movementChickenIds,
            movementAmounts = d.movementAmounts,
            zoneGroups = if (sort == SortBy.ZONE) {
                zoneGroupsOf(ordered, d.zones)
            } else {
                emptyList()
            },
            sortBy = sort,
            grid = isGrid,
            expanded = expandedIds,
            ascending = isAscending,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OvenState())

    /** Imposta il criterio di ordinamento. */
    fun setSort(value: SortBy) = sortBy.update { value }

    /** Alterna la vista tra griglia ed elenco. */
    fun toggleGrid() = grid.update { !it }

    /** Alterna l'ordine crescente e decrescente. */
    fun toggleOrder() = ascending.update { !it }

    /** Espande o comprime la scheda della gallina indicata. */
    fun toggleExpanded(id: Long) = expanded.update { if (id in it) it - id else it + id }

    /** Fissa o sblocca la zona. */
    fun toggleZonePin(zone: Zone) {
        viewModelScope.launch { repository.toggleZonePin(zone) }
    }
}
