package ErosM04.ponaro.ui.conti

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.centsToInput
import ErosM04.ponaro.data.defaultIncome
import ErosM04.ponaro.data.defaultIsKg
import ErosM04.ponaro.data.formatQuantityInput
import ErosM04.ponaro.data.movementSignedCents
import ErosM04.ponaro.data.parseEuroToCents
import ErosM04.ponaro.data.parseQuantity
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Stato dell'editor di un movimento. */
data class MovementEditorState(
    val loading: Boolean = false,
    val id: Long = 0,
    val category: MovementCategory = MovementCategory.OTHER,
    val name: String = "",
    val quantity: String = "1",
    val isKg: Boolean = false,
    val amount: String = "",
    val income: Boolean = true,
    val date: Long = LocalDate.now().toEpochDay(),
    val saving: Boolean = false,
    val error: String? = null,
)

/** ViewModel che crea o modifica un movimento e applica il segno scelto. */
class MovementEditorViewModel(
    private val repository: PonaroRepository,
    application: Application,
    category: MovementCategory,
    private val movementId: Long,
) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(
        MovementEditorState(
            loading = movementId != 0L,
            category = category,
            name = if (category == MovementCategory.OTHER) "" else application.getString(category.labelRes),
            isKg = defaultIsKg(category),
            income = defaultIncome(category),
        ),
    )
    val state = _state.asStateFlow()

    init {
        if (movementId != 0L) {
            viewModelScope.launch {
                repository.movementOnce(movementId)?.let { movement ->
                    _state.value = MovementEditorState(
                        loading = false,
                        id = movement.id,
                        category = movement.category,
                        name = movement.name,
                        quantity = formatQuantityInput(movement.quantity),
                        isKg = movement.isKg,
                        amount = centsToInput(movement.amountCents),
                        income = if (movement.amountCents > 0) true
                        else if (movement.amountCents < 0) false
                        else defaultIncome(movement.category),
                        date = movement.date,
                    )
                } ?: _state.update { it.copy(loading = false) }
            }
        }
    }

    /** Imposta il nome prodotto. */
    fun setName(value: String) = _state.update { it.copy(name = value) }

    /** Imposta il testo della quantita. */
    fun setQuantity(value: String) = _state.update { it.copy(quantity = value, error = null) }

    /** Imposta se la quantita e espressa in kg (solo categoria Altro). */
    fun setQuantityType(isKg: Boolean) = _state.update { it.copy(isKg = isKg, error = null) }

    /** Imposta il testo dell'importo in euro, senza segno. */
    fun setAmount(value: String) = _state.update { it.copy(amount = value, error = null) }

    /** Sceglie tra entrata (valore positivo) e uscita (valore negativo). */
    fun setIncome(value: Boolean) = _state.update { it.copy(income = value) }

    /** Valida e salva il movimento, poi invoca [onSaved]. */
    fun save(onSaved: () -> Unit) {
        val s = _state.value
        if (s.saving) return
        val name = s.name.trim()
        val quantity = parseQuantity(s.quantity)
        val cents = parseEuroToCents(s.amount)
        val app = getApplication<Application>()
        val error = when {
            name.isEmpty() -> app.getString(R.string.conti_error_name)
            quantity == null -> app.getString(R.string.conti_error_quantity)
            cents == null -> app.getString(R.string.conti_error_amount)
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val isKg = when (s.category) {
                    MovementCategory.MEAT -> true
                    MovementCategory.OTHER -> s.isKg
                    else -> false
                }
                val movement = Movement(
                    id = s.id,
                    category = s.category,
                    name = name,
                    quantity = quantity!!,
                    isKg = isKg,
                    amountCents = movementSignedCents(cents!!, s.income),
                    date = s.date,
                )
                repository.saveMovement(movement)
                withContext(Dispatchers.Main) { onSaved() }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, error = e.message ?: app.getString(R.string.conti_error_save)) }
            }
        }
    }
}
