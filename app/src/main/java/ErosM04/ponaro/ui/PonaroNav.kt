package ErosM04.ponaro.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.ui.breeds.BreedsScreen
import ErosM04.ponaro.ui.clutches.ClutchesScreen
import ErosM04.ponaro.ui.edit.EditChickenScreen
import ErosM04.ponaro.ui.home.HomeScreen
import ErosM04.ponaro.ui.settings.SettingsScreen
import ErosM04.ponaro.ui.zones.ZonesScreen

private data class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val description: String = label,
)

private val topLevel = listOf(
    Destination("home", "Home", Icons.Rounded.Home),
    Destination("breeds", "Razze", Icons.AutoMirrored.Rounded.MenuBook),
    Destination("zones", "Zone", Icons.Rounded.Place),
    Destination("clutches", "Covate", Icons.Rounded.Egg),
    Destination("settings", "Impost.", Icons.Rounded.Settings, "Impostazioni"),
)

private const val EDIT_ROUTE = "edit?chickenId={chickenId}"

/** Navigation labels stay on one line; when clipped they shrink until they fit and end with a dot. */
@Composable
private fun NavLabel(text: String) {
    var shown by remember(text) { mutableStateOf(text) }
    Text(
        shown,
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

@Composable
fun PonaroRoot() {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as PonaroApp).repository
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = topLevel.any { it.route == currentRoute }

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
                            .shadow(10.dp, shape)
                            .clip(shape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape),
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        topLevel.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .width(56.dp)
                                            .height(30.dp)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                RoundedCornerShape(50),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(destination.icon, contentDescription = destination.description)
                                    }
                                },
                                label = { NavLabel(destination.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    indicatorColor = Color.Transparent,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                ),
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
                composable("home") {
                    HomeScreen(
                        repository = repository,
                        onAdd = { navController.navigate("edit?chickenId=0") },
                        onEdit = { id -> navController.navigate("edit?chickenId=$id") },
                    )
                }
                composable("breeds") { BreedsScreen(repository) }
                composable("zones") { ZonesScreen(repository) }
                composable("clutches") { ClutchesScreen(repository) }
                composable("settings") { SettingsScreen() }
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
