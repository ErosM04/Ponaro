package ErosM04.ponaro.ui.breeds

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.ui.components.BreedAvatar
import ErosM04.ponaro.ui.components.CharacteristicChips
import ErosM04.ponaro.ui.components.PhotoImage
import ErosM04.ponaro.ui.components.PhotoSource
import ErosM04.ponaro.ui.components.rememberBreedPhotos
import ErosM04.ponaro.ui.theme.PonaroShape

/** Scheda espandibile di una razza con foto e caratteristiche. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BreedCard(
    breed: Breed,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onOpenPhoto: (PhotoSource) -> Unit,
) {
    val photos = rememberBreedPhotos(breed)
    val expandable = photos.isNotEmpty()
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = {
            if (expandable) onToggle() else if (!breed.isDefault) onEdit()
        },
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BreedAvatar(breed, Modifier.size(58.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        breed.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (breed.isDefault) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CharacteristicChips(
                        ovaiola = breed.ovaiola,
                        carne = breed.carne,
                        ornamentale = breed.ornamentale,
                        nana = breed.nana,
                        particolarita = breed.particolarita,
                        onlyActive = true,
                        gigante = breed.gigante,
                    )
                }
                if (!breed.isDefault) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.breed_edit_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (expandable) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) stringResource(R.string.breed_collapse_cd) else stringResource(R.string.breed_expand_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
            }
            AnimatedVisibility(visible = expanded && expandable) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    FlowRow(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        photos.forEach { source ->
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(PonaroShape)
                                    .clickable { onOpenPhoto(source) },
                            ) {
                                PhotoImage(
                                    source = source,
                                    contentDescription = breed.name,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
