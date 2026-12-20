package ErosM04.ponaro.ui.conti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.R
import ErosM04.ponaro.data.MOVEMENT_NAME_MAX_CHARS
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.DateField
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.limitText
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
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

/** Pallino mostrato dentro la barra dal lato dell'opzione non selezionata. */
@Composable
private fun SliderDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(7.dp).background(color, CircleShape))
}

/** Slider a due opzioni con barra sempre colorata e pallino sull'opzione non selezionata. */
@Composable
private fun MovementOptionSlider(
    leftLabel: String,
    rightLabel: String,
    rightSelected: Boolean,
    color: Color,
    onSelectedChange: (Boolean) -> Unit,
    contentDesc: String,
    modifier: Modifier = Modifier,
) {
    val inactiveColor = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface, color, 0.28f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                leftLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (!rightSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (!rightSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                rightLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (rightSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (rightSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = if (rightSelected) 1f else 0f,
                onValueChange = { onSelectedChange(it >= 0.5f) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = color,
                    activeTrackColor = color,
                    inactiveTrackColor = color,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = contentDesc },
            )
            SliderDot(
                inactiveColor,
                Modifier
                    .align(if (rightSelected) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 12.dp),
            )
        }
    }
}

/** Campo libero del tipo di mangime con i valori gia usati come suggerimenti. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedTypeField(
    value: String,
    suggestions: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, suggestions) {
        if (value.isBlank()) suggestions
        else suggestions.filter { it.contains(value.trim(), ignoreCase = true) }
    }
    val showMenu = expanded && filtered.isNotEmpty()
    ExposedDropdownMenuBox(
        expanded = showMenu,
        onExpandedChange = { if (suggestions.isNotEmpty()) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(stringResource(R.string.conti_feed_type_label)) },
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(showMenu) },
            shape = PonaroShape,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true)
                .fillMaxWidth(),
        )
        if (filtered.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { expanded = false },
            ) {
                filtered.forEach { suggestion ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                suggestion,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                            )
                        },
                        onClick = {
                            onValueChange(suggestion)
                            expanded = false
                        },
                    )
                }
            }
        }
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
    val snackbar = rememberPonaroSnackbar()
    val nameLimitMessage = stringResource(R.string.edit_limit_chars, MOVEMENT_NAME_MAX_CHARS)
    var confirmDelete by remember { mutableStateOf(false) }
    val quantitySliderCd = stringResource(R.string.conti_quantity_slider_cd)
    val amountSliderCd = stringResource(R.string.conti_amount_slider_cd)
    val quantityLabel = stringResource(
        if (state.isKg) R.string.conti_quantity_label_kg else R.string.conti_quantity_label,
    )
    val amountSignColor = if (state.income) amountColor(1) else amountColor(-1)
    val pickerChicken = state.category == MovementCategory.MEAT || state.category == MovementCategory.CHICKEN
    val hideQuantity = state.category == MovementCategory.CHICKEN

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
        Box(Modifier.fillMaxSize()) {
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
                    val selectedChicken = state.ovenChickens.find { it.id == state.chickenId }
                    PickerField(
                        label = stringResource(R.string.conti_chicken_label),
                        selected = selectedChicken?.name ?: choose,
                        options = listOf(choose) + state.ovenChickens.map { it.name },
                        onSelect = { index ->
                            viewModel.selectChicken(state.ovenChickens.getOrNull(index - 1))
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
                        onValueChange = {
                            limitText(
                                it,
                                MOVEMENT_NAME_MAX_CHARS,
                                viewModel::setName,
                            ) { snackbar.show(nameLimitMessage) }
                        },
                        label = { Text(stringResource(R.string.conti_product_label)) },
                        readOnly = state.category == MovementCategory.FEED,
                        singleLine = true,
                        shape = PonaroShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldError(state.nameError)
                }
                if (state.category == MovementCategory.FEED) {
                    FeedTypeField(
                        value = state.feedType,
                        suggestions = state.feedTypeSuggestions,
                        onValueChange = viewModel::setFeedType,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!hideQuantity) {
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
                        MovementOptionSlider(
                            leftLabel = stringResource(R.string.conti_quantity_number),
                            rightLabel = stringResource(R.string.conti_quantity_kg),
                            rightSelected = state.isKg,
                            color = MaterialTheme.colorScheme.primary,
                            onSelectedChange = viewModel::setQuantityType,
                            contentDesc = quantitySliderCd,
                        )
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
                MovementOptionSlider(
                    leftLabel = stringResource(R.string.conti_expense),
                    rightLabel = stringResource(R.string.conti_income),
                    rightSelected = state.income,
                    color = amountSignColor,
                    onSelectedChange = viewModel::setIncome,
                    contentDesc = amountSliderCd,
                )
                DateField(
                    label = stringResource(R.string.conti_date_label),
                    epochDay = state.date,
                    onPick = viewModel::setDate,
                    modifier = Modifier.fillMaxWidth(),
                )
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
            if (state.id != 0L) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = PonaroShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        stringResource(R.string.conti_delete_button),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
        PonaroSnackbarHost(
            snackbar.hostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = padding.calculateTopPadding()),
        )
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.conti_delete_title),
            text = stringResource(R.string.conti_delete_text),
            onConfirm = { viewModel.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
}

