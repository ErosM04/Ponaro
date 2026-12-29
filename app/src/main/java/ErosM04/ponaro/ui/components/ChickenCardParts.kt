package ErosM04.ponaro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.ZoneGroup
import ErosM04.ponaro.ui.theme.PonaroShape

/** Keeps only the chickens matching the name search and active filters inside each zone group. */
fun filterZoneGroups(groups: List<ZoneGroup>, visibleIds: Set<Long>, query: String): List<ZoneGroup> =
    groups.mapNotNull { group ->
        group.chickens.filter { it.id in visibleIds && matchesSearch(it.name, query) }
            .takeIf { it.isNotEmpty() }
            ?.let { group.copy(chickens = it) }
    }

/** Sort selector shared by Home, Forno, Conti and Covate app bars. */
@Composable
fun <T> SortMenu(
    selected: T,
    options: List<T>,
    labelRes: (T) -> Int,
    onSort: (T) -> Unit,
    description: String,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = description)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(labelRes(option)), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp)) },
                    leadingIcon = {
                        if (option == selected) Icon(Icons.Rounded.Check, contentDescription = null)
                    },
                    onClick = {
                        onSort(option)
                        open = false
                    },
                )
            }
        }
    }
}

/** Labelled value used inside the expanded chicken tiles. */
@Composable
fun Detail(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Main chicken photo with emoji fallback, shared by Home, Forno and clutch tiles. */
@Composable
fun ChickenPhoto(
    chicken: Chicken,
    modifier: Modifier,
    shape: Shape = PonaroShape,
    oven: Boolean = chicken.inOven,
    emojiSize: TextUnit = 30.sp,
    background: Color = if (oven) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    },
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (oven) "🍗" else "🐔", fontSize = emojiSize)
        chicken.photos.firstOrNull()?.let { path ->
            AsyncImage(
                model = PhotoStore.thumbFile(context, path),
                contentDescription = chicken.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
