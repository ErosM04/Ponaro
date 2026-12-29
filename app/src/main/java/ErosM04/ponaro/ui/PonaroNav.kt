package ErosM04.ponaro.ui

import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.ui.breeds.BreedsScreen
import ErosM04.ponaro.ui.components.LoadingDialog
import ErosM04.ponaro.ui.clutches.ClutchesScreen
import ErosM04.ponaro.ui.conti.ContiScreen
import ErosM04.ponaro.ui.conti.MovementEditorScreen
import ErosM04.ponaro.ui.edit.EditChickenScreen
import ErosM04.ponaro.ui.home.HomeScreen
import ErosM04.ponaro.ui.oven.OvenScreen
import ErosM04.ponaro.ui.settings.SettingsScreen
import ErosM04.ponaro.ui.trend.TrendScreen
import ErosM04.ponaro.ui.zones.ZonesScreen
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** App root with tab navigation and bottom bar. */
@Composable
fun PonaroRoot(deepLink: Uri? = null, onDeepLinkHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as PonaroApp).repository
    }
    var dataLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(repository) {
        combine(
            repository.chickens(),
            repository.breeds(),
            repository.zones(),
            repository.clutches(),
        ) { _, _, _, _ -> Unit }.first()
        // Let the screens collect the same first emission before hiding the dialog.
        withFrameNanos { }
        dataLoaded = true
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route?.substringBefore("?")
    var ovenMode by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        when (currentRoute) {
            "oven" -> ovenMode = true
            "home" -> ovenMode = false
        }
    }
    val tabs = if (ovenMode) {
        listOf(ovenDestination) + topLevel.subList(1, topLevel.size)
    } else {
        topLevel
    }
    val tabRoutes = tabs.map { it.route }
    val showBottomBar = tabs.any { it.route == currentRoute }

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
            link.scheme == "ponaro" && link.host == "conti" -> {
                navController.navigate("conti") {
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
    val navigateTab: (String) -> Unit = { route ->
        when (route) {
            "oven" -> {
                ovenMode = true
                openTopLevel("oven")
            }
            "home" -> {
                ovenMode = false
                openTopLevel("home")
            }
            else -> openTopLevel(route)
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
                PonaroBottomBar(
                    tabs = tabs,
                    currentRoute = currentRoute,
                    onNavigate = navigateTab,
                )
            }
        },
    ) { padding ->
        CompositionLocalProvider(LocalBottomBarInset provides padding.calculateBottomPadding()) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                        SwipeScreen("home", tabRoutes, navigateTab) {
                            HomeScreen(
                                repository = repository,
                                onAdd = { navController.navigate("edit?chickenId=0") },
                                onEdit = { id -> navController.navigate("edit?chickenId=$id") },
                                onOpenOven = { navigateTab("oven") },
                                onOpenSettings = openSettings,
                            )
                        }
                    }
                    composable("breeds") {
                        SwipeScreen("breeds", tabRoutes, navigateTab) {
                            BreedsScreen(repository, onOpenSettings = openSettings)
                        }
                    }
                    composable("zones") {
                        SwipeScreen("zones", tabRoutes, navigateTab) {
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
                        SwipeScreen("clutches", tabRoutes, navigateTab) {
                            ClutchesScreen(
                                repository,
                                onOpenSettings = openSettings,
                                onOpenTrend = { navController.navigate("trend") },
                                openNew = entry.arguments?.getString("newClutch") == "true",
                            )
                        }
                    }
                    composable("conti") {
                        SwipeScreen("conti", tabRoutes, navigateTab) {
                            ContiScreen(
                                repository = repository,
                                onOpenSettings = openSettings,
                                onAddMovement = { category ->
                                    navController.navigate("movement?category=${category.name}&movementId=0")
                                },
                                onEditMovement = { movement ->
                                    navController.navigate("movement?category=${movement.category.name}&movementId=${movement.id}")
                                },
                            )
                        }
                    }
                    composable("oven") {
                        SwipeScreen("oven", tabRoutes, navigateTab) {
                            OvenScreen(
                                repository = repository,
                                onEdit = { id -> navController.navigate("edit?chickenId=$id") },
                                onHome = { navigateTab("home") },
                                onOpenSettings = openSettings,
                            )
                        }
                    }
                    composable("trend") {
                        TrendScreen(
                            repository = repository,
                            onBack = { navController.popBackStack() },
                        )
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
                    composable(
                        route = MOVEMENT_ROUTE,
                        arguments = listOf(
                            navArgument("category") {
                                type = NavType.StringType
                                defaultValue = MovementCategory.OTHER.name
                            },
                            navArgument("movementId") {
                                type = NavType.LongType
                                defaultValue = 0L
                            },
                        ),
                    ) { entry ->
                        val category = runCatching {
                            MovementCategory.valueOf(entry.arguments?.getString("category") ?: "")
                        }.getOrDefault(MovementCategory.OTHER)
                        MovementEditorScreen(
                            repository = repository,
                            category = category,
                            movementId = entry.arguments?.getLong("movementId") ?: 0L,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
    if (!dataLoaded) {
        LoadingDialog(
            title = stringResource(R.string.startup_loading_title),
            text = stringResource(R.string.startup_loading_text),
        )
    }
}
