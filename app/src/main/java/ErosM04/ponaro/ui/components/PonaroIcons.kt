package ErosM04.ponaro.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/** Material Symbols used by Ponaro that are not in material-icons-extended. */
object PonaroIcons {
    val HealthCross: ImageVector by lazy {
        materialSymbol(
            "HealthCross",
            "M360-120q-17 0-28.5-11.5T320-160v-160H160q-17 0-28.5-11.5T120-360v-240" +
                "q0-17 11.5-28.5T160-640h160v-160q0-17 11.5-28.5T360-840h240q17 0 28.5 11.5" +
                "T640-800v160h160q17 0 28.5 11.5T840-600v240q0 17-11.5 28.5T800-320H640v160" +
                "q0 17-11.5 28.5T600-120H360Zm40-80h160v-200h200v-160H560v-200H400v200H200v160" +
                "h200v200Zm80-280Z",
        )
    }

    val OvenGen: ImageVector by lazy {
        materialSymbol(
            "OvenGen",
            "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5" +
                "T840-760v560q0 33-23.5 56.5T760-120H200Zm0-360v280h560v-280h-80v200H280v-200h-80Z" +
                "m160 120h240v-120H360v120ZM200-560h560v-200H200v200Zm91.5-91.5Q280-663 280-680" +
                "t11.5-28.5Q303-720 320-720t28.5 11.5Q360-697 360-680t-11.5 28.5Q337-640 320-640" +
                "t-28.5-11.5Zm160 0Q440-663 440-680t11.5-28.5Q463-720 480-720t28.5 11.5Q520-697" +
                "520-680t-11.5 28.5Q497-640 480-640t-28.5-11.5Zm160 0Q600-663 600-680t11.5-28.5" +
                "Q623-720 640-720t28.5 11.5Q680-697 680-680t-11.5 28.5Q657-640 640-640t-28.5-11.5Z",
        )
    }
}

private fun materialSymbol(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
    ).apply {
        group(translationY = 960f) {
            addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }
    }.build()
