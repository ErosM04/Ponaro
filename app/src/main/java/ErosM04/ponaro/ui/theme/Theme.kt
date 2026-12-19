package ErosM04.ponaro.ui.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R

/** Colore primario arancione caldo. */
val WarmOrange = Color(0xFFB4551F)
/** Colore secondario marrone caldo. */
val WarmBrown = Color(0xFF7A5230)
/** Colore di sfondo crema. */
val Cream = Color(0xFFFFF8F0)

/** Stondatura condivisa da tile, campi, pulsanti e dialoghi. */
val PonaroShape = RoundedCornerShape(22.dp)

/** The 8 zone colours. The index is stored in the database. */
val ZoneColors = listOf(
    Color(0xFFC56A2D), // terracotta
    Color(0xFF8D5A3B), // brown
    Color(0xFFD9A441), // honey
    Color(0xFF7A9E5A), // olive green
    Color(0xFF4E8A8B), // teal
    Color(0xFF8B6FAE), // plum
    Color(0xFFC25B6B), // rose
    Color(0xFF5B7FA6), // slate blue
)

/** Restituisce il colore della zona per indice, limitato all'intervallo valido. */
fun zoneColor(index: Int): Color = ZoneColors[index.coerceIn(0, ZoneColors.lastIndex)]

/** Colore associato al sesso maschile. */
val MaleBlue = Color(0xFF5B7FA6)
/** Colore associato al sesso femminile. */
val FemaleRose = Color(0xFFC25B6B)

/** Modalità di tema selezionabili dall'utente. */
enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_mode_system),
    LIGHT(R.string.theme_mode_light),
    DARK(R.string.theme_mode_dark),
}

/** Palette di colori per il tema chiaro. */
private val LightColors = lightColorScheme(
    primary = WarmOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC7),
    onPrimaryContainer = Color(0xFF3A1200),
    secondary = WarmBrown,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3DFCB),
    onSecondaryContainer = Color(0xFF2A1704),
    tertiary = Color(0xFF6E7F3F),
    onTertiary = Color.White,
    background = Cream,
    onBackground = Color(0xFF2A1B12),
    surface = Color(0xFFFFFBF7),
    onSurface = Color(0xFF2A1B12),
    surfaceVariant = Color(0xFFF2E5D8),
    onSurfaceVariant = Color(0xFF55443A),
    outline = Color(0xFF8B7263),
    outlineVariant = Color(0xFFDFCABB),
    error = Color(0xFFB3261E),
)

/** Palette di colori per il tema scuro. */
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB68A),
    onPrimary = Color(0xFF5A2600),
    primaryContainer = Color(0xFF7D3A10),
    onPrimaryContainer = Color(0xFFFFDCC7),
    secondary = Color(0xFFE7C4A5),
    onSecondary = Color(0xFF442B17),
    secondaryContainer = Color(0xFF5D4028),
    onSecondaryContainer = Color(0xFFF3DFCB),
    tertiary = Color(0xFFC9D89A),
    onTertiary = Color(0xFF2E3A0B),
    background = Color(0xFF1C120C),
    onBackground = Color(0xFFF2E0D3),
    surface = Color(0xFF20150F),
    onSurface = Color(0xFFF2E0D3),
    surfaceVariant = Color(0xFF4C3A2F),
    onSurfaceVariant = Color(0xFFD9C2B1),
    outline = Color(0xFFA38A7A),
    outlineVariant = Color(0xFF4C3A2F),
)

/** Tipografia personalizzata dell'app. */
private val PonaroTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
        ),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Indica se il tema scuro è attivo nella composizione corrente. */
private val LocalPonaroDark = staticCompositionLocalOf { false }

/** True when the app is using the dark palette (not just the system setting). */
@Composable
fun ponaroDarkTheme(): Boolean = LocalPonaroDark.current

/** Forno tiles: light grey in light theme, a lighter brown than the surface in dark theme. */
@Composable
fun ovenTileColor(): Color = if (LocalPonaroDark.current) Color(0xFF44332A) else Color(0xFFE6E4E2)

/** Verde per importi positivi, rosso per negativi, colore normale per zero. */
@Composable
fun amountColor(cents: Long): Color = when {
    cents > 0 -> if (LocalPonaroDark.current) Color(0xFF9BD79A) else Color(0xFF2E7D32)
    cents < 0 -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurface
}

/** FAB colours shared by every screen: solid primary in light, primaryContainer in dark. */
@Composable
fun ponaroFabColors(): Pair<Color, Color> = if (LocalPonaroDark.current) {
    MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
} else {
    MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
}

/** Applica tema, tipografia e stato scuro all'intera app. */
@Composable
fun PonaroTheme(themeMode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = PonaroTypography,
    ) {
        CompositionLocalProvider(LocalPonaroDark provides dark, content = content)
    }
}
