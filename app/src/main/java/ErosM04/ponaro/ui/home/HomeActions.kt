package ErosM04.ponaro.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape

/** Floating action buttons shown on the Home screen: Trend, Forno and Add. */
@Composable
internal fun HomeActionButtons(
    bottomInset: Dp,
    canAdd: Boolean,
    onOpenTrend: () -> Unit,
    onOpenOven: () -> Unit,
    onAdd: () -> Unit,
    fabContainer: androidx.compose.ui.graphics.Color,
    fabContent: androidx.compose.ui.graphics.Color,
) {
    Column(
        modifier = Modifier.padding(bottom = bottomInset),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExtendedFloatingActionButton(
            onClick = onOpenTrend,
            containerColor = fabContainer,
            contentColor = fabContent,
            shape = PonaroShape,
            elevation = FloatingActionButtonDefaults.elevation(6.dp),
            icon = { Icon(PonaroIcons.Monitoring, contentDescription = null) },
            text = { Text(stringResource(R.string.home_trend)) },
        )
        ExtendedFloatingActionButton(
            onClick = onOpenOven,
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            shape = PonaroShape,
            elevation = FloatingActionButtonDefaults.elevation(6.dp),
            icon = { Icon(PonaroIcons.OvenGen, contentDescription = null) },
            text = { Text(stringResource(R.string.nav_oven)) },
        )
        if (canAdd) {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                containerColor = fabContainer,
                contentColor = fabContent,
                shape = PonaroShape,
                elevation = FloatingActionButtonDefaults.elevation(6.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.home_add)) },
            )
        }
    }
}
