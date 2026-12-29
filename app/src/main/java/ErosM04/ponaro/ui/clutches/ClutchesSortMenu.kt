package ErosM04.ponaro.ui.clutches

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.ClutchSortBy

/** Sort menu in the Covate app bar. */
@Composable
internal fun ClutchesSortMenu(selected: ClutchSortBy, onSort: (ClutchSortBy) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = stringResource(R.string.clutch_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ClutchSortBy.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp)) },
                    leadingIcon = { if (option == selected) Icon(Icons.Rounded.Check, contentDescription = null) },
                    onClick = {
                        onSort(option)
                        open = false
                    },
                )
            }
        }
    }
}
