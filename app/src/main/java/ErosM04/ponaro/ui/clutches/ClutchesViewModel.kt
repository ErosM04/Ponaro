package ErosM04.ponaro.ui.clutches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.util.naturalNameComparator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
)

/** Clutches ViewModel: combines the state and manages saving and deletion. */
class ClutchesViewModel(private val repository: PonaroRepository) : ViewModel() {
    val state = combine(
        repository.clutches(),
        repository.chickens(),
        repository.breeds(),
        repository.zones(),
    ) { clutches, chickens, breeds, zones ->
        val byId = chickens.associateBy { it.id }
        val byHen = clutches.groupBy { it.henId }
        val incubatorGroup = byHen[null]?.let { list ->
            ClutchGroup(null, list.sortedByDescending { clutch -> clutch.startDay })
        }
        val henGroups = byHen
            .mapNotNull { (henId, list) ->
                henId?.let { id ->
                    byId[id]?.let { ClutchGroup(it, list.sortedByDescending { clutch -> clutch.startDay }) }
                }
            }
            .sortedWith(naturalNameComparator { it.hen?.name.orEmpty() })
        val groups = listOfNotNull(incubatorGroup) + henGroups
        val chicksByOrigin = chickens
            .filter { it.originClutchId != null }
            .groupBy { it.originClutchId }
            .mapValues { (_, list) -> list.sortedWith(naturalNameComparator { it.name }) }
        ClutchesState(
            groups = groups,
            hens = chickens.filter { it.sex == Sex.FEMALE && !it.inOven }
                .sortedWith(naturalNameComparator { it.name }),
            chickens = byId,
            breeds = breeds.associateBy { it.id },
            zones = zones.associateBy { it.id },
            chicksByClutch = clutches.associate { it.id to chicksByOrigin[it.id].orEmpty() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClutchesState())

    /** Saves the clutch. */
    fun save(clutch: Clutch) {
        viewModelScope.launch { repository.saveClutch(clutch) }
    }

    /** Deletes the clutch. */
    fun delete(clutch: Clutch) {
        viewModelScope.launch { repository.deleteClutch(clutch) }
    }
}
