package ErosM04.ponaro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R

/** Incubator icon loaded from the app drawable and tinted for the current theme. */
@Composable
fun IncubatorIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(R.drawable.ic_incubator),
        contentDescription = contentDescription,
        tint = tint,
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
