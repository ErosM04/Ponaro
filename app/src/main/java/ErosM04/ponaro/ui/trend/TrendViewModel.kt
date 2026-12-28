package ErosM04.ponaro.ui.trend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.PonaroRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Trend ViewModel exposing all clutches for the distribution charts. */
class TrendViewModel(repository: PonaroRepository) : ViewModel() {
    /** All saved clutches, updated live. */
    val clutches: StateFlow<List<Clutch>> = repository.clutches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
