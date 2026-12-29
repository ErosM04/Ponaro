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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.formatEuro
import ErosM04.ponaro.data.formatQuantityInput
import ErosM04.ponaro.data.formatSignedEuro
import ErosM04.ponaro.data.movementPricePerKgCents
import ErosM04.ponaro.data.movementUnitPriceCents
import ErosM04.ponaro.ui.theme.amountColor
import ErosM04.ponaro.util.formatDate

/** Date, quantity and unit price: on one row if they fit, otherwise one item per row. */
@Composable
private fun MovementDetail(items: List<String>, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    SubcomposeLayout(modifier) { constraints ->
        val width = constraints.maxWidth
        val joined = subcompose("joined") {
            Text(items.joinToString(" · "), style = style, color = color, maxLines = 1, softWrap = false)
        }.first().measure(Constraints())
        if (joined.width <= width) {
            layout(width, joined.height) { joined.placeRelative(0, 0) }
        } else {
            val lines = subcompose("lines") {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    items.forEach { item ->
                        Text(item, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }.first().measure(Constraints(maxWidth = width))
            layout(width, lines.height) { lines.placeRelative(0, 0) }
        }
    }
}

/** Movement row with category icon, name, date, quantity, amount and edit action. */
@Composable
internal fun MovementCard(
    movement: Movement,
    title: String,
    detailItems: List<String>,
    chicken: Chicken?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isChickenTile = movement.category == MovementCategory.MEAT ||
        movement.category == MovementCategory.EATEN || movement.category == MovementCategory.CHICKEN
    val chickenPhotos = chicken?.photos?.takeIf { isChickenTile && it.isNotEmpty() }
    val tileShape = RoundedCornerShape(14.dp)
    val tileBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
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
            Box(
                modifier = Modifier.size(46.dp).clip(tileShape).background(tileBackground),
                contentAlignment = Alignment.Center,
            ) {
                if (chickenPhotos != null) {
                    val context = LocalContext.current
                    AsyncImage(
                        model = PhotoStore.thumbFile(context, chickenPhotos.first()),
                        contentDescription = chicken?.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.45f),
                    )
                }
                MovementCategoryIcon(movement.category, Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        formatSignedEuro(movement.amountCents),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor(movement.amountCents),
                        maxLines = 1,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.weight(1f)) {
                        MovementDetail(detailItems, Modifier.fillMaxWidth())
                    }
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
}

/** Movement card with formatted date, quantity and unit price details. */
@Composable
internal fun ContiMovementCard(
    movement: Movement,
    title: String,
    chickensById: Map<Long, Chicken>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isChickenTile = movement.category == MovementCategory.MEAT ||
        movement.category == MovementCategory.EATEN || movement.category == MovementCategory.CHICKEN
    val hideQuantity = movement.category == MovementCategory.CHICKEN
    val unit = stringResource(
        if (movement.isKg) R.string.conti_unit_kg else R.string.conti_unit_pieces,
    )
    val priceText = when {
        hideQuantity -> null
        movement.isKg -> movementPricePerKgCents(movement)?.let { perKg ->
            stringResource(R.string.conti_unit_price_kg, formatEuro(perKg))
        }
        else -> movementUnitPriceCents(movement)?.let { perUnit ->
            stringResource(R.string.conti_unit_price_piece, formatEuro(perUnit))
        }
    }
    val detailItems = if (hideQuantity) {
        listOf(formatDate(movement.date))
    } else {
        listOfNotNull(
            formatDate(movement.date),
            "${formatQuantityInput(movement.quantity)} $unit",
            priceText,
        )
    }
    MovementCard(
        movement = movement,
        title = title,
        detailItems = detailItems,
        chicken = if (isChickenTile) movement.chickenId?.let(chickensById::get) else null,
        onEdit = onEdit,
        onDelete = onDelete,
    )
}
