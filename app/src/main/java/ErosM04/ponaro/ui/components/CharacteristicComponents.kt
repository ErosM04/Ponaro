package ErosM04.ponaro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin as OutlinedPushPin
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.theme.zoneColor

/** Coloured zone header used by Home and Forno when sorting by zone. */
@Composable
fun ZoneHeaderTile(
    zone: Zone?,
    count: Int,
    hidden: Boolean,
    onToggle: () -> Unit,
    pinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
) {
    val container = zone?.let { zoneColor(it.colorIndex) } ?: MaterialTheme.colorScheme.surfaceVariant
    val content = when {
        zone == null -> MaterialTheme.colorScheme.onSurfaceVariant
        container.luminance() > 0.3f -> Color(0xFF2A1B12)
        else -> Color.White
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (onTogglePin != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (pinned) Icons.Rounded.PushPin else Icons.Outlined.OutlinedPushPin,
                        contentDescription = if (pinned) stringResource(R.string.comp_unpin_zone) else stringResource(R.string.comp_pin_zone),
                        tint = content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                zone?.name ?: stringResource(R.string.comp_no_zone_header),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                pluralStringResource(R.plurals.comp_zone_chicken_count, count, count),
                style = MaterialTheme.typography.labelSmall,
                color = content,
            )
            Icon(
                if (hidden) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                contentDescription = if (hidden) stringResource(R.string.comp_show_zone_chickens) else stringResource(R.string.comp_hide_zone_chickens),
                tint = content,
            )
        }
    }
}

/** A characteristic value shown as a small chip: true, false or unknown. */
@Composable
fun CharacteristicChip(label: String, value: Boolean?) {
    val (bg, fg) = when (value) {
        true -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        false -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        null -> Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (value == null) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
    ) {
        Text(
            text = label + if (value == null) " ?" else "",
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .alpha(if (value == false) 0.7f else 1f),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            textDecoration = if (value == false) TextDecoration.LineThrough else null,
        )
    }
}

/** Insieme di chip con le caratteristiche della gallina e le particolarità. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacteristicChips(
    ovaiola: Boolean?,
    carne: Boolean?,
    ornamentale: Boolean?,
    nana: Boolean?,
    particolarita: String?,
    modifier: Modifier = Modifier,
    onlyActive: Boolean = false,
    gigante: Boolean? = null,
) {
    val values = listOf(
        stringResource(R.string.comp_char_ovaiola) to ovaiola,
        stringResource(R.string.comp_char_meat) to carne,
        stringResource(R.string.comp_char_ornamental) to ornamentale,
        stringResource(R.string.comp_char_bantam) to nana,
        stringResource(R.string.comp_char_giant) to gigante,
    ).filter { !onlyActive || it.second == true }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (values.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                values.forEach { (label, value) -> CharacteristicChip(label, value) }
            }
        }
        if (!particolarita.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    particolarita,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

/** Rami con gli antenati di una gallina ibrida, da mostrare sotto il nome della razza. */
@Composable
fun AncestryTree(
    ancestors: List<String>,
    modifier: Modifier = Modifier,
) {
    if (ancestors.isEmpty()) return
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier) {
        ancestors.forEachIndexed { index, name ->
            val isLast = index == ancestors.lastIndex
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.width(22.dp).height(20.dp)) {
                    val x = 3.dp.toPx()
                    val midY = size.height / 2f
                    val stroke = 1.2.dp.toPx()
                    // Vertical connector continues through every row down to the last branch.
                    drawLine(
                        color = lineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, if (isLast) midY else size.height),
                        strokeWidth = stroke,
                    )
                    drawLine(
                        color = lineColor,
                        start = Offset(x, midY),
                        end = Offset(size.width - 4.dp.toPx(), midY),
                        strokeWidth = stroke,
                    )
                }
                Text(
                    name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = lineColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Albero delle ascendenze da mostrare sotto il nome della razza di una gallina ibrida. */
@Composable
fun HybridAncestry(
    chicken: Chicken,
    breed: Breed?,
    breeds: Map<Long, Breed>,
    modifier: Modifier = Modifier,
) {
    if (breed == null || !breed.isHybrid) return
    val ancestors = listOfNotNull(chicken.ancestry1Id, chicken.ancestry2Id)
        .mapNotNull { breeds[it]?.name }
    AncestryTree(ancestors = ancestors, modifier = modifier)
}

/** Campo a tre stati (Sì, No, sconosciuto) per una caratteristica. */
@Composable
fun TriStateField(
    label: String,
    value: Boolean?,
    onChange: (Boolean?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(true to stringResource(R.string.comp_yes), false to stringResource(R.string.comp_no), null to "?").forEach { (option, text) ->
                val selected = value == option
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { onChange(option) },
                ) {
                    Text(
                        text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
