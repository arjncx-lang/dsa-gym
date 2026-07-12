package com.oneandonly.dsagym.ui.nav

import android.app.Application
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.oneandonly.dsagym.games.common.GameCatalog
import com.oneandonly.dsagym.games.common.GenericGameScreen
import com.oneandonly.dsagym.ui.exercises.ExercisesScreen
import com.oneandonly.dsagym.ui.home.HomeScreen
import com.oneandonly.dsagym.ui.settings.SettingsScreen

private const val GAME_ROUTE = "game/{gameId}"

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home),
    Tab(Routes.EXERCISES, "Exercises", Icons.AutoMirrored.Outlined.List),
    Tab(Routes.SETTINGS, "Settings", Icons.Outlined.Settings)
)

@Composable
fun AppNavGraph(application: Application) {
    val navController = rememberNavController()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val destination = backStackEntry?.destination
            val inGame = destination?.route?.startsWith("game/") == true

            if (!inGame) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = destination?.hierarchy?.any { it.route == tab.route } == true,
                            onClick = { navController.navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    application = application,
                    onPlayGame = { gameId -> navController.navigate("game/$gameId") },
                    onOpenExercises = { navController.navigateTab(Routes.EXERCISES) }
                )
            }
            composable(Routes.EXERCISES) {
                ExercisesScreen(
                    application = application,
                    onPlayGame = { gameId -> navController.navigate("game/$gameId") }
                )
            }
            composable(Routes.SETTINGS) { SettingsScreen(application) }
            composable(
                GAME_ROUTE,
                arguments = listOf(navArgument("gameId") { type = NavType.StringType })
            ) { entry ->
                val game = entry.arguments?.getString("gameId")?.let { GameCatalog.byId(it) }
                if (game != null) {
                    GenericGameScreen(game, application) { navController.popBackStack() }
                }
            }
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
