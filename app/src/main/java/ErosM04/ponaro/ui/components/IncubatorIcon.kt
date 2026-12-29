package ErosM04.ponaro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/** Incubator icon loaded from the bundled asset and tinted for the current theme. */
@Composable
fun IncubatorIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = null,
) {
    AsyncImage(
        model = "file:///android_asset/icons/egg-incubator.png",
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(tint),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/** Small incubator avatar for dropdowns and pickers, matching [ChickenAvatarSmall]. */
@Composable
fun IncubatorAvatarSmall(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(34.dp)
            .background(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                RoundedCornerShape(7.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        IncubatorIcon(
            modifier = Modifier.size(26.dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
