package ErosM04.ponaro.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.theme.PonaroShape
import kotlin.math.roundToInt

/** Confirmation dialog to move a chicken to the oven, choosing how many photos to keep. */
@Composable
internal fun OvenSendDialog(
    chicken: Chicken,
    onConfirm: (keepPhotos: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val male = chicken.sex == Sex.MALE
    val photoCount = chicken.photos.size
    var keepPhotos by remember(chicken.id) { mutableIntStateOf(1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.home_oven_title, chicken.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(
                        if (male) R.string.home_oven_text_male else R.string.home_oven_text_female,
                    ),
                )
                if (photoCount > 1) {
                    Text(
                        stringResource(
                            if (male) R.string.home_oven_photos_male
                            else R.string.home_oven_photos_female,
                        ),
                    )
                    Text(
                        stringResource(R.string.home_oven_keep_photos, keepPhotos),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = keepPhotos.toFloat(),
                        onValueChange = { value ->
                            keepPhotos = value.roundToInt().coerceIn(1, photoCount)
                        },
                        valueRange = 1f..photoCount.toFloat(),
                        steps = (photoCount - 2).coerceAtLeast(0),
                    )
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(R.string.home_oven_confirm),
                onClick = {
                    onConfirm(keepPhotos)
                    onDismiss()
                },
                destructive = true,
            )
        },
        dismissButton = {
            DialogDismissButton(
                text = stringResource(R.string.comp_cancel),
                onClick = onDismiss,
            )
        },
    )
}
