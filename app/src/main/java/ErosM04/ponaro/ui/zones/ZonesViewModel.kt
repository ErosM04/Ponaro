package ErosM04.ponaro.ui.zones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Zone
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ZonesState(
    val zones: List<Zone> = emptyList(),
    val counts: Map<Long, Int> = emptyMap(),
)

class ZonesViewModel(private val repository: PonaroRepository) : ViewModel() {
    val state = combine(repository.zones(), repository.chickens()) { zones, chickens ->
        ZonesState(
            zones,
            chickens.filter { !it.inOven }.groupingBy { it.zoneId }.eachCount().mapKeys { it.key ?: -1L },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ZonesState())

    fun save(zone: Zone, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveZone(zone)
            onDone()
        }
    }

    fun delete(zone: Zone) {
        viewModelScope.launch { repository.deleteZone(zone) }
    }
}
