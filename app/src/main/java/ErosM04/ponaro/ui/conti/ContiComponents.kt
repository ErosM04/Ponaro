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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import ErosM04.ponaro.data.MovementSortBy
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
                else -> Icons.Rounded.Category
            },
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    }
}

/** Movement sort menu in the Conti app bar. */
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

/** Row of the yearly report balance table with label and initial/final values. */
@Composable
private fun ReportBalanceRow(label: String, initialCents: Long, finalCents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.2f))
        Text(
            formatSignedEuro(initialCents),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor(initialCents),
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            formatSignedEuro(finalCents),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor(finalCents),
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Collapsible yearly report widget: cumulative balances, totals and per-category stats. */
@Composable
internal fun YearReportCard(
    report: YearReport,
    expanded: Boolean,
    onToggle: () -> Unit,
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
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = PonaroShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth().clickable(onClick = onToggle),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.conti_report_year, report.year),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (dark) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (expanded) R.string.conti_report_collapse_cd else R.string.conti_report_expand_cd,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    pluralStringResource(
                        R.plurals.conti_movement_count,
                        report.movementCount,
                        report.movementCount,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    modifier = Modifier.weight(1.2f),
                )
                Text(
                    stringResource(R.string.conti_report_initial),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.conti_report_final),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            ReportBalanceRow(
                stringResource(R.string.conti_report_balance),
                report.initialBalanceCents,
                report.finalBalanceCents,
            )
            ReportBalanceRow(
                stringResource(R.string.conti_report_income),
                report.incomeInitialCents,
                report.incomeFinalCents,
            )
            ReportBalanceRow(
                stringResource(R.string.conti_report_expense),
                report.expenseInitialCents,
                report.expenseFinalCents,
            )
            Text(
                stringResource(R.string.conti_report_categories),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp),
            )
            report.categories.forEach { summary ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MovementCategoryIcon(summary.category, Modifier.size(20.dp))
                    Text(
                        stringResource(summary.category.labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            formatSignedEuro(summary.balanceCents),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = amountColor(summary.balanceCents),
                            maxLines = 1,
                        )
                        Text(
                            pluralStringResource(
                                R.plurals.conti_movement_count,
                                summary.count,
                                summary.count,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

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
    val isChickenTile = movement.category == MovementCategory.MEAT || movement.category == MovementCategory.CHICKEN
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
