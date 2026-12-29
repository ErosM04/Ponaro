package ErosM04.ponaro.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.components.AssetIcon
import ErosM04.ponaro.ui.components.PonaroIcons

/** Bottom bar navigation destination: either a vector icon or a bundled asset icon. */
internal data class Destination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector? = null,
    val assetIcon: String? = null,
)

internal val homeDestination = Destination(
    "home",
    R.string.nav_home,
    assetIcon = "icons/chicken-coop.png",
)
internal val ovenDestination = Destination("oven", R.string.nav_oven, PonaroIcons.OvenGen)
internal val topLevel = listOf(
    homeDestination,
    Destination("breeds", R.string.nav_breeds, Icons.AutoMirrored.Rounded.MenuBook),
    Destination("zones", R.string.nav_zones, Icons.Rounded.Place),
    Destination("clutches", R.string.nav_clutches, Icons.Rounded.Egg),
    Destination("conti", R.string.nav_conti, Icons.Rounded.AccountBalanceWallet),
)

internal const val EDIT_ROUTE = "edit?chickenId={chickenId}"
internal const val CLUTCHES_ROUTE = "clutches?newClutch={newClutch}"
internal const val MOVEMENT_ROUTE = "movement?category={category}&movementId={movementId}"

/** Horizontal drag needed to move to the next tab. */
private const val SWIPE_DP = 72

/** Height of the floating bottom bar, used by lists to scroll behind it and clear it at the end. */
val LocalBottomBarInset = compositionLocalOf { 0.dp }

/** Wraps a top-level screen so a horizontal swipe moves to the previous/next tab. */
@Composable
internal fun SwipeScreen(
    route: String,
    routes: List<String>,
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    val index = routes.indexOf(route)
    val threshold = with(LocalDensity.current) { SWIPE_DP.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(index, routes, threshold) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        val target = when {
                            total > threshold -> index - 1
                            total < -threshold -> index + 1
                            else -> index
                        }
                        if (target in routes.indices) onNavigate(routes[target])
                    },
                    onHorizontalDrag = { _, dragAmount -> total += dragAmount },
                )
            },
    ) {
        content()
    }
}

/** Navigation labels stay on one line; when clipped they shrink until they fit and end with a dot. */
@Composable
private fun NavLabel(text: String, color: Color) {
    var shown by remember(text) { mutableStateOf(text) }
    Text(
        shown,
        color = color,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { layout ->
            if (layout.hasVisualOverflow && shown.length > 1) {
                shown = shown.dropLast(2).trimEnd() + "."
            }
        },
    )
}

/** Item of the bottom navigation bar. */
@Composable
internal fun RowScope.NavItem(destination: Destination, selected: Boolean, onClick: () -> Unit) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = stringResource(destination.labelRes)
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (destination.assetIcon != null) {
                AssetIcon(
                    path = destination.assetIcon,
                    contentDescription = label,
                    modifier = Modifier.size(24.dp),
                    tint = contentColor,
                )
            } else {
                Icon(
                    destination.icon!!,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        NavLabel(
            label,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Floating bottom navigation bar container. */
@Composable
internal fun PonaroBottomBar(
    tabs: List<Destination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val shape = RoundedCornerShape(26.dp)
        NavigationBar(
            modifier = Modifier
                .height(80.dp)
                .shadow(10.dp, shape)
                .clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            tabs.forEach { destination ->
                NavItem(
                    destination = destination,
                    selected = currentRoute == destination.route,
                    onClick = { onNavigate(destination.route) },
                )
            }
        }
    }
}
