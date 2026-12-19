package ErosM04.ponaro.ui.conti

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementDefaults
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.PonaroRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Stato UI della schermata Conti. */
data class ContiState(
    val movements: List<Movement> = emptyList(),
    val sortBy: MovementSortBy = MovementSortBy.DATE,
    val ascending: Boolean = false,
)

/** ViewModel dei Conti: osserva i movimenti e gestisce ordinamento e direzione. */
class ContiViewModel(
    repository: PonaroRepository,
    private val defaults: StateFlow<MovementDefaults>,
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

    val state = combine(repository.movements(), sortBy, ascending) { list, sort, asc ->
        ContiState(list, sort, asc)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContiState())

    /** Imposta il criterio di ordinamento. */
    fun setSort(value: MovementSortBy) = sortBy.update { value }

    /** Alterna l'ordine crescente e decrescente. */
    fun toggleOrder() = ascending.update { !it }
}
