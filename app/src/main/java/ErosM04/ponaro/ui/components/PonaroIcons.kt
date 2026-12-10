package ErosM04.ponaro.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/** Material Symbols used by Ponaro that are not in material-icons-extended. */
object PonaroIcons {
    val HeartPlus: ImageVector by lazy {
        materialSymbol(
            "HeartPlus",
            "M434-494ZM40-621q0-94 63-156.5T260-840q52 0 99 22t81 62q34-40 81-62t99-22" +
                "q71 0 122 35.5t77 91.5q7 15 1 30.5T799-660q-15 7-30.5 1T746-680q-18-40-53-60" +
                "t-73-20q-46 0-84 26t-66 64q-5 8-13 11.5t-17 3.5q-9 0-17-4t-13-11q-28-38-66-64" +
                "t-84-26q-57 0-98.5 39.5T120-621q0 33 14 67t50 78.5q36 44.5 98 104T440-228l89-78" +
                "q12-11 28-10t27 12q12 12 11.5 29.5T582-246l-89 79q-11 10-25 15t-28 5q-14 0-28-5" +
                "t-25-16q-45-40-104.5-91T169-368.5Q115-427 77.5-491T40-621Zm680 221h-80q-17 0-28.5-11.5" +
                "T600-440q0-17 11.5-28.5T640-480h80v-80q0-17 11.5-28.5T760-600q17 0 28.5 11.5T800-560" +
                "v80h80q17 0 28.5 11.5T920-440q0 17-11.5 28.5T880-400h-80v80q0 17-11.5 28.5T760-280" +
                "q-17 0-28.5-11.5T720-320v-80Z",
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
