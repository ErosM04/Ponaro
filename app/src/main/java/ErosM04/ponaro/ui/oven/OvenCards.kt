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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.formatCompactEuro
import ErosM04.ponaro.ui.components.AgeBadge
import ErosM04.ponaro.ui.components.CharacteristicChips
import ErosM04.ponaro.ui.components.HybridAncestry
import ErosM04.ponaro.ui.components.ChickenPhoto
import ErosM04.ponaro.ui.components.Detail
import ErosM04.ponaro.ui.components.EggBadge
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.SexBadge
import ErosM04.ponaro.ui.components.ZoneBadge
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.amountColor
import ErosM04.ponaro.ui.theme.ponaroDarkTheme
import ErosM04.ponaro.ui.theme.ovenTileColor
import ErosM04.ponaro.util.formatDate

/** Card for a chicken in the oven, shown in grid or list view. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OvenCard(
    chicken: Chicken,
    breed: Breed?,
    breeds: Map<Long, Breed>,
    zone: Zone?,
    clutchCount: Int,
    movementAmount: Long?,
    grid: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onResurrect: () -> Unit,
    onEdit: () -> Unit,
    onOpenPhoto: (String, Int) -> Unit,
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
                        onClick = { chicken.photos.firstOrNull()?.let { onOpenPhoto(it, 1) } },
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
                            contentDescription = stringResource(R.string.oven_resurrect),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onResurrect)
                                .padding(7.dp),
                        )
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.oven_edit),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onEdit)
                                .padding(7.dp),
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) stringResource(R.string.oven_collapse) else stringResource(R.string.oven_expand),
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
                        movementAmount?.let { MovementAmountBadge(it) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            breed?.name ?: stringResource(R.string.oven_breed_unknown),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (expanded) HybridAncestry(chicken, breed, breeds)
                    }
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
                        onClick = { chicken.photos.firstOrNull()?.let { onOpenPhoto(it, 1) } },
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
                                    contentDescription = stringResource(R.string.oven_resurrect),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.oven_edit),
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
                            movementAmount?.let { MovementAmountBadge(it) }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    breed?.name ?: stringResource(R.string.oven_breed_unknown),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                ZoneBadge(zone)
                            }
                            if (expanded) HybridAncestry(chicken, breed, breeds)
                        }
                    }
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) stringResource(R.string.oven_collapse) else stringResource(R.string.oven_expand),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(arrow),
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    OvenDetails(chicken, clutchCount, grid, onOpenPhoto)
                }
            }
        }
    }
}

/** Badge showing the amount of the associated movement, colored by its sign. */
@Composable
private fun MovementAmountBadge(cents: Long) {
    val color = amountColor(cents)
    Surface(
        modifier = Modifier.height(28.dp),
        shape = CircleShape,
        color = color.copy(alpha = if (cents == 0L) 0.10f else 0.16f),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                formatCompactEuro(cents),
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
            )
        }
    }
}

/** Expanded details for a chicken in the oven, including secondary photos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OvenDetails(
    chicken: Chicken,
    clutchCount: Int,
    grid: Boolean,
    onOpenPhoto: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // In the 2-column grid each value gets a full row so it can't be clipped.
        if (grid) {
            Detail(stringResource(R.string.oven_birth), formatDate(chicken.birthDate), Modifier.fillMaxWidth())
            Detail(stringResource(R.string.oven_death), formatDate(chicken.deathDate), Modifier.fillMaxWidth())
            if (chicken.sex != Sex.MALE) Detail(stringResource(R.string.oven_clutches), clutchCount.toString(), Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Detail(stringResource(R.string.oven_birth), formatDate(chicken.birthDate), Modifier.weight(1f))
                Detail(stringResource(R.string.oven_death), formatDate(chicken.deathDate), Modifier.weight(1f))
                if (chicken.sex != Sex.MALE) Detail(stringResource(R.string.oven_clutches), clutchCount.toString(), Modifier.weight(0.8f))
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
                stringResource(R.string.oven_notes, chicken.notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val extraPhotos = chicken.photos.drop(1)
        if (extraPhotos.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                extraPhotos.forEachIndexed { index, path ->
                    AsyncImage(
                        model = PhotoStore.thumbFile(context, path),
                        contentDescription = chicken.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (grid) 62.dp else 82.dp)
                            .clip(PonaroShape)
                            .clickable { onOpenPhoto(path, index + 2) },
                    )
                }
            }
        }
    }
}

/** Empty state for the Oven screen. */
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
        Text(stringResource(R.string.oven_empty_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.oven_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = if (ponaroDarkTheme()) androidx.compose.ui.graphics.Color.Black
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
