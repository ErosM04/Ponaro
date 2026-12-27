package ErosM04.ponaro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.theme.FemaleRose
import ErosM04.ponaro.ui.theme.MaleBlue
import ErosM04.ponaro.ui.theme.zoneColor
import ErosM04.ponaro.util.shortAgeLabel

/** Circular badge that shows the sex symbol. */
@Composable
fun SexBadge(sex: Sex?, modifier: Modifier = Modifier) {
    val (color, content) = when (sex) {
        Sex.MALE -> MaleBlue to "♂"
        Sex.FEMALE -> FemaleRose to "♀"
        null -> MaterialTheme.colorScheme.onSurfaceVariant to "?"
    }
    Surface(
        modifier = modifier.size(28.dp),
        shape = CircleShape,
        color = color.copy(alpha = 0.16f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            val symbolSize = if (sex == null) 18.sp else 22.sp
            // The serif glyphs sit slightly low inside the circle.
            val offsetY = when (sex) {
                Sex.MALE -> (-4).dp
                Sex.FEMALE -> (-2).dp
                null -> 0.dp
            }
            Text(
                content,
                modifier = Modifier.offset(y = offsetY),
                style = TextStyle(
                    color = color,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontSize = symbolSize,
                    lineHeight = symbolSize,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
            )
        }
    }
}

/** Badge that shows the age in short form, optionally struck through for the previous value. */
@Composable
fun AgeBadge(birthDay: Long?, modifier: Modifier = Modifier, strikethrough: Boolean = false) {
    val label = shortAgeLabel(birthDay)
    Surface(
        modifier = modifier.height(28.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Rounded.Cake,
                contentDescription = stringResource(R.string.comp_age),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(15.dp),
            )
            Text(
                label,
                style = if (label == "?") {
                    MaterialTheme.typography.labelMedium.copy(fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                textDecoration = if (strikethrough) TextDecoration.LineThrough else null,
            )
        }
    }
}

/** Badge indicating whether the hen lays eggs. */
@Composable
fun EggBadge(laysEggs: Boolean, modifier: Modifier = Modifier) {
    val color = if (laysEggs) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Surface(
        modifier = modifier.size(28.dp),
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Egg, contentDescription = if (laysEggs) stringResource(R.string.comp_lays_eggs) else stringResource(R.string.comp_not_lays_eggs), tint = color, modifier = Modifier.size(17.dp))
        }
    }
}

/** Coloured badge with the zone name. */
@Composable
fun ZoneBadge(zone: Zone?, modifier: Modifier = Modifier) {
    val color = zone?.let { zoneColor(it.colorIndex) } ?: MaterialTheme.colorScheme.outline
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(
                zone?.name ?: stringResource(R.string.comp_no_zone),
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
            )
        }
    }
}

/** Coloured square shown beside a zone name in pickers and filter menus. */
@Composable
fun ZoneSwatch(colorIndex: Int?) {
    if (colorIndex == null) return
    Box(
        Modifier
            .size(18.dp)
            .background(zoneColor(colorIndex), RoundedCornerShape(5.dp)),
    )
}
