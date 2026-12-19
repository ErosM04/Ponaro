package ErosM04.ponaro.ui.conti

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.R
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.amountColor

/** Testo piccolo rosso mostrato sotto il campo che non ha superato la validazione. */
@Composable
private fun FieldError(message: String?) {
    if (message != null) {
        Text(
            message,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Schermata di creazione o modifica di un movimento. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovementEditorScreen(
    repository: PonaroRepository,
    category: MovementCategory,
    movementId: Long,
    onBack: () -> Unit,
) {
    val viewModel: MovementEditorViewModel = viewModel(
        key = "movement_${category.name}_$movementId",
        factory = viewModelFactory {
            initializer {
                MovementEditorViewModel(
                    repository,
                    this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!,
                    category,
                    movementId,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val quantitySliderCd = stringResource(R.string.conti_quantity_slider_cd)
    val amountSliderCd = stringResource(R.string.conti_amount_slider_cd)
    val quantityLabel = stringResource(
        if (state.isKg) R.string.conti_quantity_label_kg else R.string.conti_quantity_label,
    )
    val amountSignColor = if (state.income) amountColor(1) else amountColor(-1)
    val pickerChicken = state.category == MovementCategory.MEAT || state.category == MovementCategory.CHICKEN

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.conti_back),
                        )
                    }
                },
                title = {
                    Text(
                        stringResource(
                            if (state.id == 0L) R.string.conti_editor_new else R.string.conti_editor_edit,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormSection(stringResource(state.category.labelRes), spacing = 16.dp) {
                if (pickerChicken) {
                    val choose = stringResource(R.string.conti_chicken_choose)
                    val selectedChicken = state.ovenChickens.find { it.name == state.name }
                    PickerField(
                        label = stringResource(R.string.conti_chicken_label),
                        selected = state.name.ifBlank { choose },
                        options = listOf(choose) + state.ovenChickens.map { it.name },
                        onSelect = { index ->
                            viewModel.setName(if (index == 0) "" else state.ovenChickens[index - 1].name)
                        },
                        optionLeading = { index ->
                            state.ovenChickens.getOrNull(index - 1)?.let { ChickenAvatarSmall(it) }
                        },
                        selectedLeading = selectedChicken?.let { chicken ->
                            { ChickenAvatarSmall(chicken) }
                        },
                    )
                    FieldError(state.nameError)
                } else {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = viewModel::setName,
                        label = { Text(stringResource(R.string.conti_product_label)) },
                        singleLine = true,
                        shape = PonaroShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldError(state.nameError)
                }
                OutlinedTextField(
                    value = state.quantity,
                    onValueChange = viewModel::setQuantity,
                    label = { Text(quantityLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                FieldError(state.quantityError)
                if (state.category == MovementCategory.OTHER) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(stringResource(R.string.conti_quantity_number), style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = if (state.isKg) 1f else 0f,
                            onValueChange = { viewModel.setQuantityType(it >= 0.5f) },
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = quantitySliderCd },
                        )
                        Text(stringResource(R.string.conti_quantity_kg), style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedTextField(
                    value = state.amount,
                    onValueChange = viewModel::setAmount,
                    label = { Text(stringResource(R.string.conti_amount_label)) },
                    prefix = { Text(if (state.income) "+" else "-") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                FieldError(state.amountError)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(R.string.conti_expense),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (!state.income) FontWeight.Bold else FontWeight.Normal,
                            color = if (!state.income) amountColor(-1)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.conti_income),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (state.income) FontWeight.Bold else FontWeight.Normal,
                            color = if (state.income) amountColor(1)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Slider(
                        value = if (state.income) 1f else 0f,
                        onValueChange = { viewModel.setIncome(it >= 0.5f) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = amountSignColor,
                            activeTrackColor = amountSignColor,
                            inactiveTrackColor = amountSignColor.copy(alpha = 0.28f),
                            activeTickColor = amountSignColor,
                            inactiveTickColor = amountSignColor.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = amountSliderCd },
                    )
                }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = { viewModel.save(onBack) },
                enabled = !state.saving,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.conti_confirm))
            }
        }
    }
}
