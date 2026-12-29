package ErosM04.ponaro.ui.conti

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.DEFAULT_EATEN_MEAT_VALUE_CENTS
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.assignedChickenIds
import ErosM04.ponaro.data.centsToInput
import ErosM04.ponaro.data.chickenMovementName
import ErosM04.ponaro.data.defaultIncome
import ErosM04.ponaro.data.defaultIsKg
import ErosM04.ponaro.data.eatenMeatAmountCents
import ErosM04.ponaro.data.eatenMeatPriceCents
import ErosM04.ponaro.data.feedMovementName
import ErosM04.ponaro.data.feedProductName
import ErosM04.ponaro.data.feedTypeDisplay
import ErosM04.ponaro.data.formatQuantityInput
import ErosM04.ponaro.data.movementSignedCents
import ErosM04.ponaro.data.normalizeFeedType
import ErosM04.ponaro.data.parseEuroToCents
import ErosM04.ponaro.data.parseQuantity
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** State of the movement editor. */
data class MovementEditorState(
    val loading: Boolean = false,
    val id: Long = 0,
    val category: MovementCategory = MovementCategory.OTHER,
    val name: String = "",
    val feedType: String = "",
    val chickenId: Long? = null,
    val quantity: String = "",
    val isKg: Boolean = false,
    val amount: String = "",
    val income: Boolean = true,
    val date: Long = LocalDate.now().toEpochDay(),
    val ovenChickens: List<Chicken> = emptyList(),
    val feedTypeSuggestions: List<String> = emptyList(),
    val eatenMeatValueCents: Long = DEFAULT_EATEN_MEAT_VALUE_CENTS,
    val nameError: String? = null,
    val quantityError: String? = null,
    val amountError: String? = null,
    val saving: Boolean = false,
    val error: String? = null,
)

/** ViewModel that creates or edits a movement and applies the chosen sign. */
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
            name = when (category) {
                MovementCategory.EGGS, MovementCategory.FEED -> application.getString(category.labelRes)
                else -> ""
            },
            isKg = defaultIsKg(category),
            income = defaultIncome(category),
        ),
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.chickens(), repository.movements()) { chickens, movements ->
                val assigned = assignedChickenIds(movements, movementId)
                chickens.filter { it.inOven && it.id !in assigned }
            }.collect { list ->
                _state.update { it.copy(ovenChickens = list) }
            }
        }
        viewModelScope.launch {
            repository.feedTypes().collect { list ->
                _state.update { it.copy(feedTypeSuggestions = list.map(::feedTypeDisplay)) }
            }
        }
        viewModelScope.launch {
            repository.settings().collect { settings ->
                _state.update { it.copy(eatenMeatValueCents = eatenMeatPriceCents(settings)) }
            }
        }
        if (movementId != 0L) {
            viewModelScope.launch {
                val movement = repository.movementOnce(movementId)
                _state.update { previous ->
                    if (movement == null) {
                        previous.copy(loading = false)
                    } else {
                        val isFeed = movement.category == MovementCategory.FEED
                        previous.copy(
                            loading = false,
                            id = movement.id,
                            category = movement.category,
                            name = if (isFeed) {
                                feedProductName(movement.name, movement.feedType.orEmpty())
                            } else {
                                movement.name
                            },
                            feedType = if (isFeed) feedTypeDisplay(movement.feedType.orEmpty()) else "",
                            chickenId = movement.chickenId,
                            quantity = formatQuantityInput(movement.quantity),
                            isKg = movement.isKg,
                            amount = centsToInput(movement.amountCents),
                            income = if (movement.amountCents > 0) true
                            else if (movement.amountCents < 0) false
                            else defaultIncome(movement.category),
                            date = movement.date,
                        )
                    }
                }
            }
        }
    }

    /** Sets the product name. */
    fun setName(value: String) = _state.update { it.copy(name = value, nameError = null) }

    /** Sets the feed type (Feed category only). */
    fun setFeedType(value: String) = _state.update { it.copy(feedType = value) }

    /** Associates the chosen chicken in the oven (Meat/Eaten/Chicken) and builds its movement name. */
    fun selectChicken(chicken: Chicken?) = _state.update { state ->
        state.copy(
            chickenId = chicken?.id,
            name = chicken?.let { chickenMovementName(state.category, it.name) }.orEmpty(),
            nameError = null,
        )
    }

    /** Sets the quantity text. */
    fun setQuantity(value: String) = _state.update { it.copy(quantity = value, quantityError = null) }

    /** Sets whether the quantity is expressed in kg (Other category only). */
    fun setQuantityType(isKg: Boolean) = _state.update { it.copy(isKg = isKg, quantityError = null) }

    /** Sets the amount text in euros, without a sign. */
    fun setAmount(value: String) = _state.update { it.copy(amount = value, amountError = null) }

    /** Chooses between income (positive value) and expense (negative value). */
    fun setIncome(value: Boolean) = _state.update { it.copy(income = value) }

    /** Sets the movement date (epoch day). */
    fun setDate(day: Long) = _state.update { it.copy(date = day) }

    /** Validates and saves the movement, then invokes [onSaved]. */
    fun save(onSaved: () -> Unit) {
        val s = _state.value
        if (s.saving) return
        val name = s.name.trim()
        val hideQuantity = s.category == MovementCategory.CHICKEN
        val quantity = if (hideQuantity) 1.0 else parseQuantity(s.quantity)
        val isEaten = s.category == MovementCategory.EATEN
        val cents = if (isEaten) null else parseEuroToCents(s.amount)
        val app = getApplication<Application>()
        val pickerChicken = s.category == MovementCategory.MEAT ||
            s.category == MovementCategory.EATEN || s.category == MovementCategory.CHICKEN
        val isFeed = s.category == MovementCategory.FEED
        val feedType = if (isFeed) normalizeFeedType(s.feedType).takeIf { it.isNotEmpty() } else null
        val movementName = if (isFeed) feedMovementName(name, feedType.orEmpty()) else name
        val nameError = if (name.isEmpty() || (pickerChicken && s.chickenId == null)) {
            app.getString(R.string.conti_error_name)
        } else {
            null
        }
        val quantityError = if (quantity == null) app.getString(R.string.conti_error_quantity) else null
        val amountError = if (!isEaten && cents == null) app.getString(R.string.conti_error_amount) else null
        if (nameError != null || quantityError != null || amountError != null) {
            _state.update {
                it.copy(
                    nameError = nameError,
                    quantityError = quantityError,
                    amountError = amountError,
                    error = null,
                )
            }
            return
        }
        _state.update {
            it.copy(
                saving = true,
                nameError = null,
                quantityError = null,
                amountError = null,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val isKg = when (s.category) {
                    MovementCategory.MEAT, MovementCategory.EATEN, MovementCategory.FEED -> true
                    MovementCategory.OTHER -> s.isKg
                    else -> false
                }
                val movement = Movement(
                    id = s.id,
                    category = s.category,
                    name = movementName,
                    quantity = quantity!!,
                    isKg = isKg,
                    amountCents = if (isEaten) {
                        eatenMeatAmountCents(quantity!!, s.eatenMeatValueCents)
                    } else {
                        movementSignedCents(cents!!, s.income)
                    },
                    date = s.date,
                    chickenId = if (pickerChicken) s.chickenId else null,
                    feedType = feedType,
                )
                repository.saveMovement(movement)
                withContext(Dispatchers.Main) { onSaved() }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, error = e.message ?: app.getString(R.string.conti_error_save)) }
            }
        }
    }

    /** Deletes the existing movement and invokes [onDeleted]. */
    fun delete(onDeleted: () -> Unit) {
        val s = _state.value
        if (s.id == 0L) return
        viewModelScope.launch {
            try {
                repository.movementOnce(s.id)?.let { repository.deleteMovement(it) }
                withContext(Dispatchers.Main) { onDeleted() }
            } catch (e: Exception) {
                _state.update {
                    it.copy(error = e.message ?: getApplication<Application>().getString(R.string.conti_error_save))
                }
            }
        }
    }
}
