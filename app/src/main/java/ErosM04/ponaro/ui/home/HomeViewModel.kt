package ErosM04.ponaro.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.AppDefaults
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.ZoneGroup
import ErosM04.ponaro.data.sortChickens
import ErosM04.ponaro.data.zoneGroupsOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state of the Home screen. */
data class HomeState(
    val chickens: List<Chicken> = emptyList(),
    val breeds: Map<Long, Breed> = emptyMap(),
    val zones: Map<Long, Zone> = emptyMap(),
    val clutchCounts: Map<Long, Int> = emptyMap(),
    val zoneGroups: List<ZoneGroup> = emptyList(),
    val sortBy: SortBy = SortBy.NAME,
    val grid: Boolean = true,
    val expanded: Set<Long> = emptySet(),
    val ascending: Boolean = true,
)

/** Home ViewModel: combines the chickens state and manages sorting and view mode. */
class HomeViewModel(
    private val repository: PonaroRepository,
    private val defaults: StateFlow<AppDefaults> = MutableStateFlow(AppDefaults()),
) : ViewModel() {
    private val sortBy = MutableStateFlow(defaults.value.sortBy)
    private val grid = MutableStateFlow(defaults.value.grid)
    private val expanded = MutableStateFlow<Set<Long>>(emptySet())
    private val ascending = MutableStateFlow(defaults.value.ascending)

    init {
        viewModelScope.launch {
            defaults.collect { value ->
                sortBy.value = value.sortBy
                grid.value = value.grid
                ascending.value = value.ascending
            }
        }
    }

    /** Raw data combined from the repository flows. */
    private data class Data(
        val chickens: List<Chicken>,
        val breeds: Map<Long, Breed>,
        val zones: Map<Long, Zone>,
        val clutchCounts: Map<Long, Int>,
    )

    private val data = combine(
        repository.chickens(),
        repository.breeds(),
        repository.zones(),
        repository.clutches(),
    ) { chickens, breeds, zones, clutches ->
        Data(
            chickens = chickens.filter { !it.inOven },
            breeds = breeds.associateBy { it.id },
            zones = zones.associateBy { it.id },
            clutchCounts = clutches.filter { it.henId != null }.groupingBy { it.henId!! }.eachCount(),
        )
    }

    val state = combine(data, combine(sortBy, grid, expanded, ascending) { s, g, e, a ->
        Triple(s, g, e) to a
    }) { d, (options, isAscending) ->
        val (sort, isGrid, expandedIds) = options
        val ordered = sortChickens(d.chickens, sort, isAscending, d.zones, departureSorts = false)
        HomeState(
            chickens = ordered,
            breeds = d.breeds,
            zones = d.zones,
            clutchCounts = d.clutchCounts,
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Sets the sort criterion. */
    fun setSort(value: SortBy) = sortBy.update { value }

    /** Toggles the view between grid and list. */
    fun toggleGrid() = grid.update { !it }

    /** Toggles ascending and descending order. */
    fun toggleOrder() = ascending.update { !it }

    /** Expands or collapses the card of the given chicken. */
    fun toggleExpanded(id: Long) = expanded.update { if (id in it) it - id else it + id }

    /** Pins or unpins the zone. */
    fun toggleZonePin(zone: Zone) {
        viewModelScope.launch { repository.toggleZonePin(zone) }
    }
}
