package ErosM04.ponaro.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/** Material Symbols used by Ponaro that are not in material-icons-extended. */
object PonaroIcons {
    /** Icona cuore con più. */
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

    /** Icona regalo in evidenza. */
    val FeaturedSeasonalAndGifts: ImageVector by lazy {
        materialSymbol(
            "FeaturedSeasonalAndGifts",
            "M160-160v-360q-33 0-56.5-23.5T80-600v-80q0-33 23.5-56.5T160-760h128q-5-9-6.5-19" +
                "t-1.5-21q0-50 35-85t85-35q23 0 43 8.5t37 23.5q17-16 37-24t43-8q50 0 85 35t35 85" +
                "q0 11-2 20.5t-6 19.5h128q33 0 56.5 23.5T880-680v80q0 33-23.5 56.5T800-520v360" +
                "q0 33-23.5 56.5T720-80H240q-33 0-56.5-23.5T160-160Zm400-680q-17 0-28.5 11.5" +
                "T520-800q0 17 11.5 28.5T560-760q17 0 28.5-11.5T600-800q0-17-11.5-28.5T560-840Z" +
                "m-200 40q0 17 11.5 28.5T400-760q17 0 28.5-11.5T440-800q0-17-11.5-28.5T400-840" +
                "q-17 0-28.5 11.5T360-800ZM160-680v80h280v-80H160Zm280 520v-360H240v360h200Z" +
                "m80 0h200v-360H520v360Zm280-440v-80H520v80h280Z",
        )
    }

    /** Icona riquadro con insetto. */
    val FrameBug: ImageVector by lazy {
        materialSymbol(
            "FrameBug",
            "M480-120q-65 0-120.5-32T272-240h-72q-17 0-28.5-11.5T160-280q0-17 11.5-28.5T200-320h44q-3-20-3.5-40t-.5-40h-40q" +
                "-17 0-28.5-11.5T160-440q0-17 11.5-28.5T200-480h40q0-20 .5-40t3.5-40h-44q-17 0-28.5-11.5T160-600q0-17 11.5-28.5" +
                "T200-640h72q14-23 31.5-43t40.5-35l-37-38q-11-11-11-27.5t12-28.5q11-11 28-11t28 11l58 58q28-9 57-9t57 9l60-59q1" +
                "1-11 27.5-11t28.5 12q11 11 11 28t-11 28l-38 38q23 15 41.5 34.5T688-640h72q17 0 28.5 11.5T800-600q0 17-11.5 28." +
                "5T760-560h-44q3 20 3.5 40t.5 40h40q17 0 28.5 11.5T800-440q0 17-11.5 28.5T760-400h-40q0 20-.5 40t-3.5 40h44q17 " +
                "0 28.5 11.5T800-280q0 17-11.5 28.5T760-240h-72q-32 56-87.5 88T480-120Zm0-80q66 0 113-47t47-113v-160q0-66-47-11" +
                "3t-113-47q-66 0-113 47t-47 113v160q0 66 47 113t113 47Zm-40-120h80q17 0 28.5-11.5T560-360q0-17-11.5-28.5T520-40" +
                "0h-80q-17 0-28.5 11.5T400-360q0 17 11.5 28.5T440-320Zm0-160h80q17 0 28.5-11.5T560-520q0-17-11.5-28.5T520-560h-" +
                "80q-17 0-28.5 11.5T400-520q0 17 11.5 28.5T440-480Zm40 40ZM80-720q-17 0-28.5-11.5T40-760v-80q0-33 23.5-56.5T120" +
                "-920h80q17 0 28.5 11.5T240-880q0 17-11.5 28.5T200-840h-80v80q0 17-11.5 28.5T80-720Zm40 680q-33 0-56.5-23.5T40-" +
                "120v-80q0-17 11.5-28.5T80-240q17 0 28.5 11.5T120-200v80h80q17 0 28.5 11.5T240-80q0 17-11.5 28.5T200-40h-80Zm72" +
                "0 0h-80q-17 0-28.5-11.5T720-80q0-17 11.5-28.5T760-120h80v-80q0-17 11.5-28.5T880-240q17 0 28.5 11.5T920-200v80q" +
                "0 33-23.5 56.5T840-40Zm40-680q-17 0-28.5-11.5T840-760v-80h-80q-17 0-28.5-11.5T720-880q0-17 11.5-28.5T760-920h8" +
                "0q33 0 56.5 23.5T920-840v80q0 17-11.5 28.5T880-720Z",
        )
    }

    /** Icona freccia con tacca finale. */
    val LineEndArrowNotch: ImageVector by lazy {
        materialSymbol(
            "LineEndArrowNotch",
            "M508-243q-14 8-25-2.5t-3-24.5l97-170H120q-17 0-28.5-11.5T80-480q0-17 11.5-28.5" +
                "T120-520h457l-97-170q-8-14 3-24.5t25-2.5l319 203q19 12 19 34t-19 34L508-243Z",
        )
    }

    /** Icona telefono mobile. */
    val Mobile: ImageVector by lazy {
        materialSymbol(
            "Mobile",
            "M280-40q-33 0-56.5-23.5T200-120v-720q0-33 23.5-56.5T280-920h400q33 0 56.5 23.5T760-840v124q18 7 29 22t11 34v80" +
                "q0 19-11 34t-29 22v404q0 33-23.5 56.5T680-40H280Zm0-80h400v-720H280v720Zm0 0v-720 720Zm200-600q17 0 28.5-11.5T" +
                "520-760q0-17-11.5-28.5T480-800q-17 0-28.5 11.5T440-760q0 17 11.5 28.5T480-720Z",
        )
    }

    /** Icona di controlli a incremento. */
    val Steppers: ImageVector by lazy {
        materialSymbol(
            "Steppers",
            "M200-360q-50 0-85-35t-35-85q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35Zm0-80q17 0 28.5-11.5T240-480q0" +
                "-17-11.5-28.5T200-520q-17 0-28.5 11.5T160-480q0 17 11.5 28.5T200-440Zm280 80q-50 0-85-35t-35-85q0-50 35-85t85-" +
                "35q50 0 85 35t35 85q0 50-35 85t-85 35Zm0-80q17 0 28.5-11.5T520-480q0-17-11.5-28.5T480-520q-17 0-28.5 11.5T440-" +
                "480q0 17 11.5 28.5T480-440Zm280 80q-50 0-85-35t-35-85q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35Z",
        )
    }

    /** Logo GitHub. */
    val GitHub: ImageVector by lazy {
        brandIcon(
            "GitHub",
            "M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04" +
                "-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.8" +
                "38 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5" +
                ".93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 " +
                "1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3." +
                "22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.5" +
                "65 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12",
        )
    }

    /** Icona forno. */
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

/** Costruisce un'icona Material Symbols dalla sua path SVG. */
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

/** A brand glyph drawn on the usual 24×24 grid, without the Material Symbols 960 offset. */
private fun brandIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        addPath(
            pathData = PathParser().parsePathString(pathData).toNodes(),
            fill = SolidColor(Color.Black),
        )
    }.build()
