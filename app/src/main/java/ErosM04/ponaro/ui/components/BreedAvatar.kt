package ErosM04.ponaro.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.breedAssetFile
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Breed thumbnail: asset image for default breeds, stored photo for user breeds, emoji fallback. */
@Composable
fun BreedAvatar(
    breed: Breed,
    modifier: Modifier = Modifier,
    shape: Shape = PonaroShape,
    emojiSize: TextUnit = 26.sp,
    photo: String? = breed.photo,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Text("🐓", fontSize = emojiSize)
        if (breed.isDefault) {
            DefaultBreedAsset(breed.name, Modifier.fillMaxSize())
        } else {
            photo?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = breed.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun BreedAvatarSmall(breed: Breed, modifier: Modifier = Modifier) {
    BreedAvatar(breed, modifier, shape = RoundedCornerShape(7.dp), emojiSize = 14.sp)
}

@Composable
private fun DefaultBreedAsset(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(initialValue = null, name) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("breeds/${breedAssetFile(name)}").use {
                    BitmapFactory.decodeStream(it)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    image?.let {
        Image(
            bitmap = it,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}
