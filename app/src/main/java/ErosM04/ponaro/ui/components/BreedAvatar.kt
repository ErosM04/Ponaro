package ErosM04.ponaro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.defaultBreedAssetPaths

/** Breed thumbnail: first default asset, first stored photo, or an emoji fallback. */
@Composable
fun BreedAvatar(
    breed: Breed,
    modifier: Modifier = Modifier,
    shape: Shape = PonaroShape,
    emojiSize: TextUnit = 26.sp,
    photos: List<String> = breed.photos,
) {
    val context = LocalContext.current
    val assets by produceState(emptyList<PhotoSource>(), breed.name, breed.isDefault) {
        value = if (breed.isDefault) {
            defaultBreedAssetPaths(context, breed.name).map { PhotoSource.Asset(it) }
        } else {
            emptyList()
        }
    }
    val first = if (breed.isDefault) assets.firstOrNull() else photos.firstOrNull()?.let { PhotoSource.Stored(it) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Text("🐓", fontSize = emojiSize)
        first?.let {
            PhotoImage(
                source = it,
                contentDescription = breed.name,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Miniatura compatta della razza per menu e selettori. */
@Composable
fun BreedAvatarSmall(breed: Breed, modifier: Modifier = Modifier) {
    BreedAvatar(breed, modifier.size(34.dp), shape = RoundedCornerShape(7.dp), emojiSize = 18.sp)
}
