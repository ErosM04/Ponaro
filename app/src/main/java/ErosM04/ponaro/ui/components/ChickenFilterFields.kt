package ErosM04.ponaro.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.TriFilter
import ErosM04.ponaro.ui.theme.PonaroShape

/** Sezione del pannello filtri con titolo e contenuto. */
@Composable
internal fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** Chip selezionabile con spunta quando attiva. */
@Composable
internal fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = PonaroShape,
        leadingIcon = if (selected) {
            {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

/** Riga di chip per un filtro tri-stato (tutti, sì, no, sconosciuto). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TriFilterRow(label: String, value: TriFilter, onChange: (TriFilter) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                TriFilter.ANY to stringResource(R.string.comp_all),
                TriFilter.YES to stringResource(R.string.comp_yes),
                TriFilter.NO to stringResource(R.string.comp_no),
                TriFilter.UNKNOWN to "?",
            ).forEach { (option, text) ->
                ChoiceChip(text, value == option) { onChange(option) }
            }
        }
    }
}
