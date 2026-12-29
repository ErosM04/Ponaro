package ErosM04.ponaro.ui.clutches

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.components.ChickenPhoto
import ErosM04.ponaro.ui.components.IncubatorIcon
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.ui.theme.ponaroDarkTheme
import ErosM04.ponaro.util.shortAgeLabel

/** Header of a Covate group with hen/incubator avatar, count or age, oven badge and collapse arrow. */
@Composable
internal fun ClutchGroupHeader(
    group: ClutchGroup,
    incubatorLabel: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
) {
    val hen = group.hen
    val ownerName = hen?.name ?: incubatorLabel
    val inOven = hen?.inOven == true
    val headerColor = if (inOven) ovenTileColor() else Color(0xFFFFDCC7)
    val headerContent = if (inOven) MaterialTheme.colorScheme.onSurface else Color(0xFF3A1200)
    val iconBackground = if (inOven) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else if (ponaroDarkTheme()) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = headerColor,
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
            if (hen == null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(iconBackground, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    IncubatorIcon(
                        modifier = Modifier.size(28.dp),
                        tint = headerContent,
                        contentDescription = incubatorLabel,
                    )
                }
            } else {
                ChickenPhoto(
                    hen,
                    Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    oven = inOven,
                    emojiSize = 20.sp,
                    background = iconBackground,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    ownerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = headerContent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (hen != null) shortAgeLabel(hen.birthDate)
                    else stringResource(R.string.clutch_incubator_count, group.clutches.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = headerContent,
                )
            }
            if (inOven) {
                Icon(
                    PonaroIcons.OvenGen,
                    contentDescription = stringResource(R.string.clutch_in_oven),
                    tint = headerContent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Icon(
                if (collapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                contentDescription = if (collapsed) {
                    stringResource(R.string.clutch_show_clutches_of, ownerName)
                } else {
                    stringResource(R.string.clutch_hide_clutches_of, ownerName)
                },
                tint = headerContent,
            )
        }
    }
}
