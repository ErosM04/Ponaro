package ErosM04.ponaro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

/** Bundled asset icon loaded through Coil so it shares the image cache and can be tinted. */
@Composable
fun AssetIcon(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    AsyncImage(
        model = "file:///android_asset/$path",
        contentDescription = contentDescription,
        colorFilter = tint?.let(ColorFilter::tint),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}
