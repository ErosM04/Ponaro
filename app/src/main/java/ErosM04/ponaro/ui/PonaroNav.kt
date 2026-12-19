package ErosM04.ponaro.ui

import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.breeds.BreedsScreen
import ErosM04.ponaro.ui.clutches.ClutchesScreen
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.edit.EditChickenScreen
import ErosM04.ponaro.ui.home.HomeScreen
import ErosM04.ponaro.ui.oven.OvenScreen
import ErosM04.ponaro.ui.settings.SettingsScreen
import ErosM04.ponaro.ui.zones.ZonesScreen

/** Voce di navigazione della barra inferiore. */
private data class Destination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val topLevel = listOf(
    Destination("home", R.string.nav_home, Icons.Rounded.Home),
    Destination("breeds", R.string.nav_breeds, Icons.AutoMirrored.Rounded.MenuBook),
    Destination("zones", R.string.nav_zones, Icons.Rounded.Place),
    Destination("clutches", R.string.nav_clutches, Icons.Rounded.Egg),
    Destination("oven", R.string.nav_oven, PonaroIcons.OvenGen),
)

private const val EDIT_ROUTE = "edit?chickenId={chickenId}"
private const val CLUTCHES_ROUTE = "clutches?newClutch={newClutch}"

/** Horizontal drag needed to move to the next tab. */
private const val SWIPE_DP = 72

/** Wraps a top-level screen so a horizontal swipe moves to the previous/next tab. */
@Composable
private fun SwipeScreen(
    route: String,
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    val index = topLevel.indexOfFirst { it.route == route }
    val threshold = with(LocalDensity.current) { SWIPE_DP.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(index, threshold) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        val target = when {
                            total > threshold -> index - 1
                            total < -threshold -> index + 1
                            else -> index
                        }
                        if (target in topLevel.indices) onNavigate(topLevel[target].route)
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

/** Voce della barra di navigazione inferiore. */
@Composable
private fun RowScope.NavItem(destination: Destination, selected: Boolean, onClick: () -> Unit) {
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
            Icon(
                destination.icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        NavLabel(
            label,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Radice dell'app con navigazione a schede e barra inferiore. */
@Composable
fun PonaroRoot(deepLink: Uri? = null, onDeepLinkHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as PonaroApp).repository
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route?.substringBefore("?")
    val showBottomBar = topLevel.any { it.route == currentRoute }

    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        when {
            link.scheme == "ponaro" && link.host == "edit" -> {
                val id = link.lastPathSegment?.toLongOrNull() ?: 0L
                navController.navigate("edit?chickenId=$id") {
                    popUpTo("home")
                }
            }
            link.scheme == "ponaro" && link.host == "clutches" -> {
                navController.navigate("clutches?newClutch=true") {
                    popUpTo("home")
                }
            }
        }
        onDeepLinkHandled()
    }
    // Tabs share one stateful stack, so re-visiting a tab restores its scroll and view state.
    val openTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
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
                        topLevel.forEach { destination ->
                            NavItem(
                                destination = destination,
                                selected = currentRoute == destination.route,
                                onClick = { openTopLevel(destination.route) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            NavHost(
                navController = navController,
                startDestination = "home",
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 14 } },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 14 } },
                popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { it / 14 } },
            ) {
                val openSettings = { navController.navigate("settings") }
                composable("home") {
                    SwipeScreen("home", openTopLevel) {
                        HomeScreen(
                            repository = repository,
                            onAdd = { navController.navigate("edit?chickenId=0") },
                            onEdit = { id -> navController.navigate("edit?chickenId=$id") },
                            onOpenSettings = openSettings,
                        )
                    }
                }
                composable("breeds") {
                    SwipeScreen("breeds", openTopLevel) {
                        BreedsScreen(repository, onOpenSettings = openSettings)
                    }
                }
                composable("zones") {
                    SwipeScreen("zones", openTopLevel) {
                        ZonesScreen(repository, onOpenSettings = openSettings)
                    }
                }
                composable(
                    route = CLUTCHES_ROUTE,
                    arguments = listOf(
                        navArgument("newClutch") {
                            type = NavType.StringType
                            defaultValue = "false"
                        },
                    ),
                ) { entry ->
                    SwipeScreen("clutches", openTopLevel) {
                        ClutchesScreen(
                            repository,
                            onOpenSettings = openSettings,
                            openNew = entry.arguments?.getString("newClutch") == "true",
                        )
                    }
                }
                composable("oven") {
                    SwipeScreen("oven", openTopLevel) {
                        OvenScreen(
                            repository = repository,
                            onEdit = { id -> navController.navigate("edit?chickenId=$id") },
                            onOpenSettings = openSettings,
                        )
                    }
                }
                composable("settings") { SettingsScreen(onBack = { navController.popBackStack() }) }
                composable(
                    route = EDIT_ROUTE,
                    arguments = listOf(
                        navArgument("chickenId") {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                    ),
                ) { entry ->
                    EditChickenScreen(
                        repository = repository,
                        chickenId = entry.arguments?.getLong("chickenId") ?: 0L,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
