package ErosM04.ponaro.ui.conti

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.FILTER_FOLLOW_MAX_DAY
import ErosM04.ponaro.data.FILTER_FOLLOW_MIN_DAY
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.MovementFilterResult
import ErosM04.ponaro.data.MovementFilters
import ErosM04.ponaro.data.MovementTypeFilter
import ErosM04.ponaro.data.decodeMovementFilters
import ErosM04.ponaro.data.encode
import ErosM04.ponaro.data.formatEuro
import ErosM04.ponaro.data.resolveMovementFilterDay
import ErosM04.ponaro.ui.components.ChoiceChip
import ErosM04.ponaro.ui.components.FilterDateField
import ErosM04.ponaro.ui.components.FilterSection
import ErosM04.ponaro.ui.theme.PonaroShape
import kotlin.math.roundToLong

/** Salva e ripristina i filtri dei movimenti codificandoli in una stringa. */
val MovementFiltersSaver: Saver<MovementFilters, String> = Saver(
    save = { it.encode() },
    restore = { decodeMovementFilters(it) },
)

/** Bottom sheet con tipo, categoria e range di importo dei movimenti. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContiFilterSheet(
    result: MovementFilterResult,
    onChange: (MovementFilters) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val filters = result.filters
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.comp_filters),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onReset, enabled = filters.isActive) {
                    Text(stringResource(R.string.comp_reset))
                }
            }

            FilterSection(stringResource(R.string.conti_filter_type)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        MovementTypeFilter.ALL to stringResource(R.string.conti_filter_all),
                        MovementTypeFilter.INCOME to stringResource(R.string.conti_filter_income),
                        MovementTypeFilter.EXPENSE to stringResource(R.string.conti_filter_expense),
                    ).forEach { (value, label) ->
                        ChoiceChip(label, filters.type == value) {
                            onChange(filters.copy(type = value))
                        }
                    }
                }
            }

            FilterSection(stringResource(R.string.conti_filter_category)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MovementCategory.entries.forEach { category ->
                        val selected = category in filters.categories
                        ChoiceChip(stringResource(category.labelRes), selected) {
                            onChange(
                                filters.copy(
                                    categories = if (selected) filters.categories - category
                                    else filters.categories + category,
                                ),
                            )
                        }
                    }
                }
            }

            FilterSection(stringResource(R.string.conti_filter_period)) {
                val minDay = result.dateMin
                val maxDay = result.dateMax
                val from = resolveMovementFilterDay(filters.dateFrom, minDay, maxDay)
                val to = resolveMovementFilterDay(filters.dateTo, minDay, maxDay)
                val enabled = minDay != null && maxDay != null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterDateField(
                        label = stringResource(R.string.comp_date_from),
                        epochDay = from,
                        minDay = minDay,
                        maxDay = maxDay,
                        defaultDay = minDay ?: 0L,
                        enabled = enabled,
                        onPick = { day ->
                            val fromValue = if (day == minDay) FILTER_FOLLOW_MIN_DAY else day
                            val newTo = if (to != null && to < day) {
                                if (day == maxDay) FILTER_FOLLOW_MAX_DAY else day
                            } else {
                                filters.dateTo
                            }
                            onChange(filters.copy(dateFrom = fromValue, dateTo = newTo))
                        },
                        onClear = { onChange(filters.copy(dateFrom = null)) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterDateField(
                        label = stringResource(R.string.comp_date_to),
                        epochDay = to,
                        minDay = minDay,
                        maxDay = maxDay,
                        defaultDay = maxDay ?: 0L,
                        enabled = enabled,
                        onPick = { day ->
                            val toValue = if (day == maxDay) FILTER_FOLLOW_MAX_DAY else day
                            val newFrom = if (from != null && from > day) {
                                if (day == minDay) FILTER_FOLLOW_MIN_DAY else day
                            } else {
                                filters.dateFrom
                            }
                            onChange(filters.copy(dateTo = toValue, dateFrom = newFrom))
                        },
                        onClear = { onChange(filters.copy(dateTo = null)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            FilterSection(stringResource(R.string.conti_filter_amount)) {
                val minAbs = result.minAbsCents
                val maxAbs = result.maxAbsCents
                if (maxAbs > 0L) {
                    val minSelected = (filters.minAbsCents ?: minAbs).coerceIn(minAbs, maxAbs)
                    val maxSelected = (filters.maxAbsCents ?: maxAbs).coerceIn(minSelected, maxAbs)
                    Text(
                        stringResource(
                            R.string.conti_filter_amount_range,
                            formatEuro(minSelected),
                            formatEuro(maxSelected),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (minAbs < maxAbs) {
                        RangeSlider(
                            value = minSelected.toFloat()..maxSelected.toFloat(),
                            onValueChange = { range ->
                                val newMin = range.start.roundToLong().coerceIn(minAbs, maxAbs)
                                val newMax = range.endInclusive.roundToLong().coerceIn(newMin, maxAbs)
                                onChange(
                                    filters.copy(
                                        minAbsCents = newMin.takeIf { it > minAbs },
                                        maxAbsCents = newMax.takeIf { it < maxAbs },
                                    ),
                                )
                            },
                            valueRange = minAbs.toFloat()..maxAbs.toFloat(),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        )
                    }
                }
                Text(
                    stringResource(R.string.conti_filter_amount_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = onDismiss,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.comp_apply)) }
        }
    }
}
