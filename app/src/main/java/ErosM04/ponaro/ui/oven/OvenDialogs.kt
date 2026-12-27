package ErosM04.ponaro.ui.oven

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.ui.components.ConfirmDialog

/** Confirmation dialog to move a chicken back from the oven to Home. */
@Composable
internal fun ResurrectDialog(
    chicken: Chicken,
    hasMovement: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val male = chicken.sex == Sex.MALE
    ConfirmDialog(
        title = buildAnnotatedString {
            val full = stringResource(R.string.oven_resurrect_title, chicken.name)
            val start = full.indexOf(chicken.name)
            append(full.substring(0, start))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(chicken.name) }
            append(full.substring(start + chicken.name.length))
        },
        text = stringResource(
            when {
                male && hasMovement -> R.string.oven_resurrect_text_male_movement
                male -> R.string.oven_resurrect_text_male
                hasMovement -> R.string.oven_resurrect_text_female_movement
                else -> R.string.oven_resurrect_text_female
            },
        ),
        confirmLabel = stringResource(R.string.oven_resurrect_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = false,
    )
}
