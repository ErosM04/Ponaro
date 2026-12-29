package ErosM04.ponaro.ui.conti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.YearReport
import ErosM04.ponaro.data.formatEuro
import ErosM04.ponaro.data.formatSignedEuro
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.amountColor
import ErosM04.ponaro.ui.theme.ponaroDarkTheme

/** Color of category glyphs: white in dark theme, dark in light theme. */
@Composable
internal fun categoryIconTint(): Color = if (ponaroDarkTheme()) Color.White else Color(0xFF2A1B12)

/** Category icon: Coil asset for Meat and Chicken, vector for the others. */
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
                MovementCategory.EATEN -> Icons.Rounded.Restaurant
                else -> Icons.Rounded.Category
            },
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    }
}

/** Colored box with the current eaten meat value and an info button on the right. */
@Composable
internal fun EatenMeatValueBox(valueCents: Long, onInfo: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = PonaroShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.conti_eaten_value, formatEuro(valueCents)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }
        }
        IconButton(onClick = onInfo) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = stringResource(R.string.conti_eaten_info_cd),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Income and expense totals: on one row if they fit, otherwise one row each. */
@Composable
private fun BalanceTotals(incomeCents: Long, expenseCents: Long, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val incomeColor = amountColor(1)
    val expenseColor = amountColor(-1)
    val separatorColor = if (ponaroDarkTheme()) Color.White else labelColor
    val singleLabel = stringResource(R.string.conti_balance_totals_label)
    val incomeLabel = stringResource(R.string.conti_balance_income_label)
    val expenseLabel = stringResource(R.string.conti_balance_expense_label)
    val incomeText = formatEuro(incomeCents)
    val expenseText = formatEuro(expenseCents)
    val combined = buildAnnotatedString {
        withStyle(SpanStyle(color = incomeColor)) { append(incomeText) }
        withStyle(SpanStyle(color = separatorColor)) { append(" / ") }
        withStyle(SpanStyle(color = expenseColor)) { append(expenseText) }
    }
    SubcomposeLayout(modifier) { constraints ->
        val width = constraints.maxWidth
        val spacing = 12.dp.roundToPx()
        val label = subcompose("label") {
            Text(singleLabel, style = style, color = labelColor, maxLines = 1, softWrap = false)
        }.first().measure(Constraints())
        val value = subcompose("value") {
            Text(combined, style = style, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }.first().measure(Constraints())
        if (label.width + spacing + value.width <= width) {
            val height = maxOf(label.height, value.height)
            layout(width, height) {
                label.placeRelative(0, (height - label.height) / 2)
                value.placeRelative(width - value.width, (height - value.height) / 2)
            }
        } else {
            val stack = subcompose("stack") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(incomeLabel, style = style, color = labelColor, maxLines = 1)
                        Text(incomeText, style = style, fontWeight = FontWeight.SemiBold, color = incomeColor, maxLines = 1)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(expenseLabel, style = style, color = labelColor, maxLines = 1)
                        Text(expenseText, style = style, fontWeight = FontWeight.SemiBold, color = expenseColor, maxLines = 1)
                    }
                }
            }.first().measure(Constraints(maxWidth = width))
            layout(width, stack.height) { stack.placeRelative(0, 0) }
        }
    }
}

/** Widget with the current balance, previous value, variance and income/expense totals. */
@Composable
internal fun BalanceCard(
    balanceCents: Long,
    previousBalanceCents: Long,
    incomeCents: Long,
    expenseCents: Long,
    modifier: Modifier = Modifier,
) {
    val dark = ponaroDarkTheme()
    val containerColor = if (dark) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val borderColor = if (dark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = PonaroShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Layout(
                modifier = Modifier.fillMaxWidth(),
                content = {
                    Text(
                        stringResource(R.string.conti_balance),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (dark) Color.White else MaterialTheme.colorScheme.onSurface,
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
                        title.placeRelative((width - title.width) / 2, 0)
                        values.placeRelative((width - values.width) / 2, title.height + gap)
                    }
                }
            }
            BalanceTotals(incomeCents, expenseCents, Modifier.fillMaxWidth())
        }
    }
}

