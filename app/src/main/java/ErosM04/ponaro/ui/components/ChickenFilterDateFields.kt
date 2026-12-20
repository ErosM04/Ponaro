package ErosM04.ponaro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.ChickenFilters
import ErosM04.ponaro.data.FILTER_FOLLOW_MAX_DAY
import ErosM04.ponaro.data.FILTER_FOLLOW_MIN_DAY
import ErosM04.ponaro.data.FilterBounds
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.formatDate

/** Campi "Da" e "A" per filtrare un intervallo di date di nascita o dipartita. */
@Composable
internal fun DateRangeFields(
    title: String,
    bounds: FilterBounds,
    useBirth: Boolean,
    filters: ChickenFilters,
    onChange: (ChickenFilters) -> Unit,
) {
    val min = if (useBirth) bounds.birthMin else bounds.deathMin
    val max = if (useBirth) bounds.birthMax else bounds.deathMax
    val rawFrom = if (useBirth) filters.birthFrom else filters.deathFrom
    val rawTo = if (useBirth) filters.birthTo else filters.deathTo
    val from = resolveDay(rawFrom, min, max)
    val to = resolveDay(rawTo, min, max)
    val enabled = min != null && max != null
    FilterSection(title) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterDateField(
                label = stringResource(R.string.comp_date_from),
                epochDay = from,
                minDay = min,
                maxDay = max,
                defaultDay = min ?: 0L,
                enabled = enabled,
                onPick = { day ->
                    if (useBirth) {
                        val newTo = to?.let { if (it < day) day else it }
                        onChange(filters.copy(birthFrom = day, birthTo = newTo))
                    } else {
                        val fromValue = if (day == min) FILTER_FOLLOW_MIN_DAY else day
                        val newTo = if (to != null && to < day) {
                            if (day == max) FILTER_FOLLOW_MAX_DAY else day
                        } else {
                            rawTo
                        }
                        onChange(filters.copy(deathFrom = fromValue, deathTo = newTo))
                    }
                },
                onClear = {
                    if (useBirth) onChange(filters.copy(birthFrom = null))
                    else onChange(filters.copy(deathFrom = null))
                },
                modifier = Modifier.weight(1f),
            )
            FilterDateField(
                label = stringResource(R.string.comp_date_to),
                epochDay = to,
                minDay = min,
                maxDay = max,
                defaultDay = max ?: 0L,
                enabled = enabled,
                onPick = { day ->
                    if (useBirth) {
                        val newFrom = from?.let { if (it > day) day else it }
                        onChange(filters.copy(birthTo = day, birthFrom = newFrom))
                    } else {
                        val toValue = if (day == max) FILTER_FOLLOW_MAX_DAY else day
                        val newFrom = if (from != null && from > day) {
                            if (day == min) FILTER_FOLLOW_MIN_DAY else day
                        } else {
                            rawFrom
                        }
                        onChange(filters.copy(deathTo = toValue, deathFrom = newFrom))
                    }
                },
                onClear = {
                    if (useBirth) onChange(filters.copy(birthTo = null))
                    else onChange(filters.copy(deathTo = null))
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Risolve i valori sentinella del filtro data nei limiti reali. */
private fun resolveDay(value: Long?, min: Long?, max: Long?): Long? = when (value) {
    FILTER_FOLLOW_MIN_DAY -> min
    FILTER_FOLLOW_MAX_DAY -> max
    else -> value
}

/** Campo data con apertura del date picker e pulsante di rimozione. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterDateField(
    label: String,
    epochDay: Long?,
    minDay: Long?,
    maxDay: Long?,
    defaultDay: Long,
    enabled: Boolean,
    onPick: (Long) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    Surface(
        shape = PonaroShape,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 1f else 0.4f),
        ),
        color = Color.Transparent,
        onClick = { if (enabled) showPicker = true },
        enabled = enabled,
        modifier = modifier.alpha(if (enabled) 1f else 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    epochDay?.let { formatDate(it) } ?: stringResource(R.string.comp_any_date),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (enabled && epochDay != null) {
                IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.comp_remove_date, label),
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Icon(
                    Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (showPicker && enabled && minDay != null && maxDay != null) {
        val selectableDates = remember(minDay, maxDay) {
            object : SelectableDates {
                /** Consente solo le date comprese tra i limiti del filtro. */
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val day = utcTimeMillis / 86_400_000L
                    return day in minDay..maxDay
                }
            }
        }
        val initialDay = (epochDay ?: defaultDay).coerceIn(minDay, maxDay)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initialDay * 86_400_000L,
            selectableDates = selectableDates,
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            shape = PonaroShape,
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.comp_confirm),
                    onClick = {
                        state.selectedDateMillis?.let { onPick(it / 86_400_000L) }
                        showPicker = false
                    },
                )
            },
            dismissButton = {
                DialogDismissButton(stringResource(R.string.comp_cancel), onClick = { showPicker = false })
            },
        ) {
            DatePicker(state = state)
        }
    }
}
