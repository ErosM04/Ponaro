package ErosM04.ponaro.ui.oven

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.AppDefaults
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.pinnedZonesFirst
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OvenZoneGroup(val zone: Zone?, val chickens: List<Chicken>)

data class OvenState(
    val chickens: List<Chicken> = emptyList(),
    val breeds: Map<Long, Breed> = emptyMap(),
    val zones: Map<Long, Zone> = emptyMap(),
    val clutchCounts: Map<Long, Int> = emptyMap(),
    val zoneGroups: List<OvenZoneGroup> = emptyList(),
    val sortBy: SortBy = SortBy.DEPARTURE,
    val grid: Boolean = false,
    val expanded: Set<Long> = emptySet(),
    val ascending: Boolean = true,
)

class OvenViewModel(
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
                // Old saved defaults can still carry "Data di aggiunta", no longer offered in Forno.
                sortBy.value = if (value.sortBy == SortBy.ADDED) SortBy.NAME else value.sortBy
                grid.value = value.grid
                ascending.value = value.ascending
            }
        }
    }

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
            chickens = chickens.filter { it.inOven },
            breeds = breeds.associateBy { it.id },
            zones = zones.associateBy { it.id },
            clutchCounts = clutches.groupingBy { it.henId }.eachCount(),
        )
    }

    val state = combine(data, combine(sortBy, grid, expanded, ascending) { s, g, e, a ->
        Triple(s, g, e) to a
    }) { d, (options, isAscending) ->
        val (sort, isGrid, expandedIds) = options
        val sorted = when (sort) {
            SortBy.NAME -> d.chickens.sortedBy { it.name.lowercase() }
            SortBy.BIRTH -> d.chickens.sortedBy { it.birthDate ?: Long.MAX_VALUE }
            SortBy.ADDED -> d.chickens.sortedBy { it.name.lowercase() } // fallback: no longer offered in Forno
            SortBy.ZONE -> d.chickens.sortedWith(
                compareBy<Chicken> { d.zones[it.zoneId]?.name?.lowercase() ?: "\uFFFF" }
                    .thenBy { it.name.lowercase() },
            )
            SortBy.DEPARTURE -> d.chickens.sortedBy { it.deathDate ?: Long.MAX_VALUE }
        }
        val ordered = if (isAscending) sorted else sorted.reversed()
        OvenState(
            chickens = ordered,
            breeds = d.breeds,
            zones = d.zones,
            clutchCounts = d.clutchCounts,
            zoneGroups = if (sort == SortBy.ZONE) {
                ordered.groupBy { it.zoneId }
                    .map { (zoneId, list) -> OvenZoneGroup(d.zones[zoneId], list) }
                    .sortedWith(pinnedZonesFirst { it.zone })
            } else {
                emptyList()
            },
            sortBy = sort,
            grid = isGrid,
            expanded = expandedIds,
            ascending = isAscending,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OvenState())

    fun setSort(value: SortBy) = sortBy.update { value }

    fun toggleGrid() = grid.update { !it }

    fun toggleOrder() = ascending.update { !it }

    fun toggleExpanded(id: Long) = expanded.update { if (id in it) it - id else it + id }

    fun toggleZonePin(zone: Zone) {
        viewModelScope.launch { repository.toggleZonePin(zone) }
    }
}
