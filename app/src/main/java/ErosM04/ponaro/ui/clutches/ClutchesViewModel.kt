package ErosM04.ponaro.ui.clutches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Gruppo di covate appartenenti alla stessa gallina. */
data class ClutchGroup(val hen: Chicken, val clutches: List<Clutch>)

/** Stato UI della schermata covate. */
data class ClutchesState(
    val groups: List<ClutchGroup> = emptyList(),
    val hens: List<Chicken> = emptyList(),
    val chickens: Map<Long, Chicken> = emptyMap(),
    val breeds: Map<Long, Breed> = emptyMap(),
    val zones: Map<Long, Zone> = emptyMap(),
    val chicksByClutch: Map<Long, List<Chicken>> = emptyMap(),
)

/** ViewModel delle covate: compone lo stato e gestisce salvataggio ed eliminazione. */
class ClutchesViewModel(private val repository: PonaroRepository) : ViewModel() {
    val state = combine(
        repository.clutches(),
        repository.chickens(),
        repository.breeds(),
        repository.zones(),
    ) { clutches, chickens, breeds, zones ->
        val byId = chickens.associateBy { it.id }
        val groups = clutches
            .groupBy { it.henId }
            .mapNotNull { (henId, list) ->
                byId[henId]?.let { ClutchGroup(it, list.sortedByDescending { clutch -> clutch.startDay }) }
            }
            .sortedBy { it.hen.name.lowercase() }
        val chicksByOrigin = chickens
            .filter { it.originClutchId != null }
            .groupBy { it.originClutchId }
            .mapValues { (_, list) -> list.sortedBy { it.name.lowercase() } }
        ClutchesState(
            groups = groups,
            hens = chickens.filter { it.sex == Sex.FEMALE && !it.inOven }
                .sortedBy { it.name.lowercase() },
            chickens = byId,
            breeds = breeds.associateBy { it.id },
            zones = zones.associateBy { it.id },
            chicksByClutch = clutches.associate { it.id to chicksByOrigin[it.id].orEmpty() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClutchesState())

    /** Salva la covata. */
    fun save(clutch: Clutch) {
        viewModelScope.launch { repository.saveClutch(clutch) }
    }

    /** Elimina la covata. */
    fun delete(clutch: Clutch) {
        viewModelScope.launch { repository.deleteClutch(clutch) }
    }
}
