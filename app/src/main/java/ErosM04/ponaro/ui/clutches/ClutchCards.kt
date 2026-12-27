package ErosM04.ponaro.ui.clutches

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.components.AgeBadge
import ErosM04.ponaro.ui.components.ChickenPhoto
import ErosM04.ponaro.ui.components.EggBadge
import ErosM04.ponaro.ui.components.SexBadge
import ErosM04.ponaro.ui.components.ZoneBadge
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.util.ageLabelChanged
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate

/** Compact tile action; the outer box is the touch target, the padding sets the glyph size. */
@Composable
private fun TileAction(icon: ImageVector, description: String, tint: Color, onClick: () -> Unit) {
    Icon(
        icon,
        contentDescription = description,
        tint = tint,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(6.dp),
    )
}

/** Expandable card for a clutch with actions and associated chicks. */
@Composable
internal fun ClutchCard(
    clutch: Clutch,
    henName: String,
    oven: Boolean,
    chicks: List<Chicken>,
    breeds: Map<Long, Breed>,
    zones: Map<Long, Zone>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val end = clutchEnd(clutch.startDay, clutch.endDay)
    val clutchFormat = stringResource(R.string.clutch_title_format)
    Surface(
        shape = PonaroShape,
        color = if (oven) ovenTileColor() else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("🥚", fontSize = 22.sp) }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            clutchName(henName, clutch.startDay, end, clutchFormat),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TileAction(
                            icon = Icons.Rounded.CalendarMonth,
                            description = stringResource(R.string.clutch_add_calendar),
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onCalendar,
                        )
                        TileAction(
                            icon = Icons.Rounded.Delete,
                            description = stringResource(R.string.clutch_delete),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = onDelete,
                        )
                        TileAction(
                            icon = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            description = if (expanded) stringResource(R.string.clutch_hide_hens) else stringResource(R.string.clutch_show_hens),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onToggle,
                        )
                    }
                    Text(
                        stringResource(R.string.clutch_date_range, formatDate(clutch.startDay), formatDate(end)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            stringResource(R.string.clutch_eggs, clutch.eggs?.toString() ?: "?"),
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(
                            stringResource(R.string.clutch_chicks, clutch.chicks?.toString() ?: "?"),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    if (chicks.isEmpty()) {
                        Text(
                            stringResource(R.string.clutch_no_chicks),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        chicks.forEach { chick ->
                            ChickTile(
                                chicken = chick,
                                breed = breeds[chick.breedId],
                                zone = zones[chick.zoneId],
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        shape = PonaroShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.clutch_edit))
                    }
                }
            }
        }
    }
}

/** Read-only copy of the compact Home/Oven tile shown inside an expanded clutch and date-change dialog. */
@Composable
internal fun ChickTile(
    chicken: Chicken,
    breed: Breed?,
    zone: Zone?,
    newBirthDate: Long? = null,
) {
    val oven = chicken.inOven
    val ageChanged = newBirthDate != null && ageLabelChanged(chicken.birthDate, newBirthDate)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (oven) ovenTileColor() else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChickenPhoto(
                chicken,
                Modifier.size(68.dp),
                oven = oven,
                background = if (oven) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    chicken.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    SexBadge(chicken.sex)
                    if (chicken.sex == Sex.FEMALE) {
                        EggBadge(chicken.laysEggs)
                    }
                    if (!ageChanged) AgeBadge(chicken.birthDate)
                }
                if (ageChanged && newBirthDate != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AgeBadge(chicken.birthDate, strikethrough = true)
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        AgeBadge(newBirthDate)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        breed?.name ?: stringResource(R.string.clutch_breed_unknown),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    ZoneBadge(zone)
                }
            }
        }
    }
}
