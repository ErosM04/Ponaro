package ErosM04.ponaro.ui.clutches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.ClutchDefaults
import ErosM04.ponaro.data.ClutchSortBy
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.naturalNameComparator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Group of clutches belonging to the same hen, or to the incubator when [hen] is null. */
data class ClutchGroup(val hen: Chicken?, val clutches: List<Clutch>)

/** UI state of the clutches screen. */
data class ClutchesState(
    val groups: List<ClutchGroup> = emptyList(),
    val hens: List<Chicken> = emptyList(),
    val chickens: Map<Long, Chicken> = emptyMap(),
    val breeds: Map<Long, Breed> = emptyMap(),
    val zones: Map<Long, Zone> = emptyMap(),
    val chicksByClutch: Map<Long, List<Chicken>> = emptyMap(),
    val sortBy: ClutchSortBy = ClutchSortBy.LAST_START,
    val ascending: Boolean = false,
)

/** Clutches ViewModel: combines the state and manages sorting, saving and deletion. */
class ClutchesViewModel(
    private val repository: PonaroRepository,
    defaults: StateFlow<ClutchDefaults> = MutableStateFlow(ClutchDefaults()),
) : ViewModel() {
    private val sortBy = MutableStateFlow(defaults.value.sortBy)
    private val ascending = MutableStateFlow(defaults.value.ascending)

    init {
        viewModelScope.launch {
            defaults.collect { value ->
                sortBy.value = value.sortBy
                ascending.value = value.ascending
            }
        }
    }

    /** Raw data combined from the repository flows, before sorting hen groups. */
    private data class Data(
        val incubatorGroup: ClutchGroup?,
        val henGroups: List<ClutchGroup>,
        val hens: List<Chicken>,
        val chickens: Map<Long, Chicken>,
        val breeds: Map<Long, Breed>,
        val zones: Map<Long, Zone>,
        val chicksByClutch: Map<Long, List<Chicken>>,
    )

    private val data = combine(
        repository.clutches(),
        repository.chickens(),
        repository.breeds(),
        repository.zones(),
    ) { clutches, chickens, breeds, zones ->
        val byId = chickens.associateBy { it.id }
        val byHen = clutches.groupBy { it.henId }
        val newestFirst = compareByDescending<Clutch> { it.startDay }.thenByDescending { it.id }
        val incubatorGroup = byHen[null]?.let { list -> ClutchGroup(null, list.sortedWith(newestFirst)) }
        val henGroups = byHen
            .mapNotNull { (henId, list) ->
                henId?.let { id -> byId[id]?.let { hen -> ClutchGroup(hen, list.sortedWith(newestFirst)) } }
            }
        val chicksByOrigin = chickens
            .filter { it.originClutchId != null }
            .groupBy { it.originClutchId }
            .mapValues { (_, list) -> list.sortedWith(naturalNameComparator { it.name }) }
        Data(
            incubatorGroup = incubatorGroup,
            henGroups = henGroups,
            hens = chickens.filter { it.sex == Sex.FEMALE && !it.inOven }
                .sortedWith(naturalNameComparator { it.name }),
            chickens = byId,
            breeds = breeds.associateBy { it.id },
            zones = zones.associateBy { it.id },
            chicksByClutch = clutches.associate { it.id to chicksByOrigin[it.id].orEmpty() },
        )
    }

    val state = combine(data, sortBy, ascending) { d, sort, isAscending ->
        ClutchesState(
            groups = listOfNotNull(d.incubatorGroup) + sortClutchGroups(d.henGroups, sort, isAscending),
            hens = d.hens,
            chickens = d.chickens,
            breeds = d.breeds,
            zones = d.zones,
            chicksByClutch = d.chicksByClutch,
            sortBy = sort,
            ascending = isAscending,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClutchesState())

    /** Sets the sort criterion. */
    fun setSort(value: ClutchSortBy) = sortBy.update { value }

    /** Toggles ascending and descending order. */
    fun toggleOrder() = ascending.update { !it }

    /** Saves the clutch. */
    fun save(clutch: Clutch) {
        viewModelScope.launch { repository.saveClutch(clutch) }
    }

    /** Deletes the clutch. */
    fun delete(clutch: Clutch) {
        viewModelScope.launch { repository.deleteClutch(clutch) }
    }
}

/** Sorts hen groups by the selected criterion; the last clutch is the one with the latest start day. */
fun sortClutchGroups(
    groups: List<ClutchGroup>,
    sortBy: ClutchSortBy,
    ascending: Boolean,
): List<ClutchGroup> {
    /** Returns the most recent clutch of the group by start day and id. */
    fun latest(group: ClutchGroup): Clutch? =
        group.clutches.maxWithOrNull(compareBy<Clutch> { it.startDay }.thenBy { it.id })
    val byName = naturalNameComparator<ClutchGroup> { it.hen?.name.orEmpty() }
    val sorted = when (sortBy) {
        ClutchSortBy.NAME -> groups.sortedWith(byName.thenBy { it.hen?.id ?: 0L })
        ClutchSortBy.HEN_BIRTH -> groups.sortedWith(
            compareBy<ClutchGroup> { it.hen?.birthDate ?: Long.MAX_VALUE }.then(byName),
        )
        ClutchSortBy.LAST_START -> groups.sortedWith(
            compareBy<ClutchGroup> { latest(it)?.startDay ?: Long.MIN_VALUE }.then(byName),
        )
        ClutchSortBy.LAST_END -> groups.sortedWith(
            compareBy<ClutchGroup> {
                latest(it)?.let { clutch -> clutchEnd(clutch.startDay, clutch.endDay) } ?: Long.MIN_VALUE
            }.then(byName),
        )
    }
    return if (ascending) sorted else sorted.reversed()
}
