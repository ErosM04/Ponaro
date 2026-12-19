package ErosM04.ponaro.ui.conti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.formatSignedEuro
import ErosM04.ponaro.ui.components.ChickenPhoto
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.amountColor
import ErosM04.ponaro.ui.theme.ponaroDarkTheme

/** Colore dei glifi delle categorie: bianco in tema scuro, scuro in tema chiaro. */
@Composable
internal fun categoryIconTint(): Color = if (ponaroDarkTheme()) Color.White else Color(0xFF2A1B12)

/** Icona della categoria: asset Coil per Carne e Pollo, vettoriale per le altre. */
@Composable
internal fun MovementCategoryIcon(
    category: MovementCategory,
    modifier: Modifier = Modifier,
    tint: Color = categoryIconTint(),
) {
    val asset = when (category) {
        MovementCategory.MEAT -> "file:///android_asset/icons/meat.png"
        MovementCategory.CHICKEN -> "file:///android_asset/icons/chicken.png"
        else -> null
    }
    if (asset != null) {
        AsyncImage(
            model = asset,
            contentDescription = null,
            modifier = modifier,
            colorFilter = ColorFilter.tint(tint),
            contentScale = ContentScale.Fit,
        )
    } else {
        Icon(
            when (category) {
                MovementCategory.EGGS -> Icons.Rounded.Egg
                MovementCategory.FEED -> PonaroIcons.Wheat
                else -> Icons.Rounded.Category
            },
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    }
}

/** Menu di ordinamento dei movimenti nell'app bar dei Conti. */
@Composable
internal fun MovementSortMenu(selected: MovementSortBy, onSort: (MovementSortBy) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = stringResource(R.string.conti_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MovementSortBy.entries.forEach { option ->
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

/** Widget con il bilancio attuale, il valore precedente e la varianza. */
@Composable
internal fun BalanceCard(balanceCents: Long, previousBalanceCents: Long, modifier: Modifier = Modifier) {
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Layout(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            content = {
                Text(
                    stringResource(R.string.conti_balance),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (ponaroDarkTheme()) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            formatSignedEuro(balanceCents),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = amountColor(balanceCents),
                        )
                        if (balanceCents > previousBalanceCents) {
                            Icon(
                                Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = amountColor(1),
                                modifier = Modifier.size(26.dp),
                            )
                        } else if (balanceCents < previousBalanceCents) {
                            Icon(
                                Icons.AutoMirrored.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = amountColor(-1),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Text(
                        formatSignedEuro(previousBalanceCents),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        ) { measurables, constraints ->
            val title = measurables[0].measure(Constraints())
            val values = measurables[1].measure(Constraints())
            val spacing = 12.dp.roundToPx()
            val width = constraints.maxWidth
            if (title.width + spacing + values.width <= width) {
                val height = maxOf(title.height, values.height)
                layout(width, height) {
                    title.placeRelative(0, (height - title.height) / 2)
                    values.placeRelative(width - values.width, (height - values.height) / 2)
                }
            } else {
                val gap = 4.dp.roundToPx()
                val height = title.height + gap + values.height
                layout(width, height) {
                    title.placeRelative(0, 0)
                    values.placeRelative(0, title.height + gap)
                }
            }
        }
    }
}

/** Riga di un movimento con icona categoria, nome, data, quantita, importo e modifica. */
@Composable
internal fun MovementCard(
    movement: Movement,
    title: String,
    dateText: String,
    quantityText: String?,
    chicken: Chicken?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isChickenTile = movement.category == MovementCategory.MEAT || movement.category == MovementCategory.CHICKEN
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isChickenTile && chicken != null) {
                ChickenPhoto(
                    chicken,
                    Modifier.size(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    oven = chicken.inOven,
                    emojiSize = 22.sp,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MovementCategoryIcon(movement.category, Modifier.size(24.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (quantityText != null) "$dateText · $quantityText" else dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatSignedEuro(movement.amountCents),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = amountColor(movement.amountCents),
                    maxLines = 1,
                )
                Row {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.conti_delete_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.conti_edit_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
