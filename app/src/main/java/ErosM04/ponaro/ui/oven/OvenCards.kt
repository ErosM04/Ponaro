package ErosM04.ponaro.ui.oven

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.ui.components.AgeBadge
import ErosM04.ponaro.ui.components.CharacteristicChips
import ErosM04.ponaro.ui.components.ChickenPhoto
import ErosM04.ponaro.ui.components.Detail
import ErosM04.ponaro.ui.components.EggBadge
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.SexBadge
import ErosM04.ponaro.ui.components.ZoneBadge
import ErosM04.ponaro.ui.theme.ponaroDarkTheme
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.util.formatDate

/** Scheda di una gallina nel forno, in vista griglia o elenco. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OvenCard(
    chicken: Chicken,
    breed: Breed?,
    zone: Zone?,
    clutchCount: Int,
    grid: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onResurrect: () -> Unit,
    onEdit: () -> Unit,
    onOpenPhoto: (String) -> Unit,
) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ovenTileColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column {
            if (grid) {
                Box {
                    ChickenPhoto(
                        chicken,
                        Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                        oven = true,
                        emojiSize = 44.sp,
                        onClick = { chicken.photos.firstOrNull()?.let(onOpenPhoto) },
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f), CircleShape),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            PonaroIcons.HeartPlus,
                            contentDescription = "Riporta in vita",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onResurrect)
                                .padding(7.dp),
                        )
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Modifica",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onEdit)
                                .padding(7.dp),
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Riduci" else "Espandi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggle)
                                .padding(7.dp)
                                .rotate(arrow),
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        chicken.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SexBadge(chicken.sex)
                        if (chicken.sex == Sex.FEMALE) {
                            EggBadge(chicken.laysEggs)
                        }
                        AgeBadge(chicken.birthDate)
                    }
                    Text(
                        breed?.name ?: "Razza ?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ZoneBadge(zone)
                }
            } else {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChickenPhoto(
                        chicken,
                        Modifier.size(68.dp),
                        oven = true,
                        onClick = { chicken.photos.firstOrNull()?.let(onOpenPhoto) },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                chicken.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onResurrect, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                                Icon(
                                    PonaroIcons.HeartPlus,
                                    contentDescription = "Riporta in vita",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Modifica",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            SexBadge(chicken.sex)
                            if (chicken.sex == Sex.FEMALE) {
                                EggBadge(chicken.laysEggs)
                            }
                            AgeBadge(chicken.birthDate)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                breed?.name ?: "Razza ?",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            ZoneBadge(zone)
                        }
                    }
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Riduci" else "Espandi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(arrow),
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    OvenDetails(chicken, clutchCount, grid)
                }
            }
        }
    }
}

/** Dettagli espansi di una gallina nel forno. */
@Composable
private fun OvenDetails(
    chicken: Chicken,
    clutchCount: Int,
    grid: Boolean,
) {
    Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // In the 2-column grid each value gets a full row so it can't be clipped.
        if (grid) {
            Detail("Nascita", formatDate(chicken.birthDate), Modifier.fillMaxWidth())
            Detail("Dipartita", formatDate(chicken.deathDate), Modifier.fillMaxWidth())
            if (chicken.sex != Sex.MALE) Detail("Covate", clutchCount.toString(), Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Detail("Nascita", formatDate(chicken.birthDate), Modifier.weight(1f))
                Detail("Dipartita", formatDate(chicken.deathDate), Modifier.weight(1f))
                if (chicken.sex != Sex.MALE) Detail("Covate", clutchCount.toString(), Modifier.weight(0.8f))
            }
        }
        CharacteristicChips(
            ovaiola = chicken.ovaiola,
            carne = chicken.carne,
            ornamentale = chicken.ornamentale,
            nana = chicken.nana,
            particolarita = chicken.particolarita,
            onlyActive = true,
            gigante = chicken.gigante,
        )
        if (chicken.notes.isNotBlank()) {
            Text(
                "Note: ${chicken.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Stato vuoto della schermata Forno. */
@Composable
internal fun EmptyOven(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("🍗", fontSize = 60.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text("Il forno è vuoto", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Le galline mangiate o vendute compariranno qui.",
            style = MaterialTheme.typography.bodyMedium,
            color = if (ponaroDarkTheme()) androidx.compose.ui.graphics.Color.Black
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
