package app.bouffetrack.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.ui.add.AddFoodScreen
import app.bouffetrack.ui.history.HistoryScreen
import app.bouffetrack.ui.photo.PhotoAnalysisScreen
import app.bouffetrack.ui.scanner.BarcodeScannerScreen
import app.bouffetrack.ui.settings.SettingsScreen
import app.bouffetrack.ui.stats.StatsScreen
import app.bouffetrack.ui.today.TodayScreen
import java.time.LocalDate

private enum class TopTab(val route: String, val label: String, val icon: ImageVector) {
    TODAY("today", "Journal", Icons.Default.Restaurant),
    HISTORY("history", "Historique", Icons.Default.History),
    STATS("stats", "Bilan", Icons.Default.BarChart),
    SETTINGS("settings", "Réglages", Icons.Default.Settings)
}

@Composable
fun BouffetrackAppRoot() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val showBottomBar = TopTab.entries.any { tab ->
        currentDest?.hierarchy?.any { it.route == tab.route } == true
    }

    fun switchToTab(tab: TopTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopTab.entries.forEach { tab ->
                        val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchToTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopTab.TODAY.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopTab.TODAY.route) {
                TodayScreen(
                    onOpenSearch = { date, meal ->
                        navController.navigate("add/$date/${meal.name}")
                    },
                    onOpenScanner = { date, meal ->
                        navController.navigate("scan/$date/${meal.name}")
                    },
                    onOpenPhotoAi = { date, meal ->
                        navController.navigate("photo/$date/${meal.name}")
                    },
                    onOpenHistoryTab = { switchToTab(TopTab.HISTORY) }
                )
            }

            composable(TopTab.HISTORY.route) {
                HistoryScreen(
                    onOpenAddDish = {
                        navController.navigate("add/${LocalDate.now()}/${MealType.LUNCH.name}")
                    }
                )
            }

            composable(TopTab.STATS.route) {
                StatsScreen()
            }

            composable(TopTab.SETTINGS.route) {
                SettingsScreen()
            }

            composable(
                route = "add/{date}/{mealType}",
                arguments = listOf(
                    navArgument("date") { type = NavType.StringType },
                    navArgument("mealType") { type = NavType.StringType }
                )
            ) { backStack ->
                val date = backStack.arguments?.getString("date") ?: LocalDate.now().toString()
                val meal = MealType.fromString(backStack.arguments?.getString("mealType").orEmpty())
                AddFoodScreen(
                    date = date,
                    initialMealType = meal,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "scan/{date}/{mealType}",
                arguments = listOf(
                    navArgument("date") { type = NavType.StringType },
                    navArgument("mealType") { type = NavType.StringType }
                )
            ) { backStack ->
                val date = backStack.arguments?.getString("date") ?: LocalDate.now().toString()
                val meal = MealType.fromString(backStack.arguments?.getString("mealType").orEmpty())
                BarcodeScannerScreen(
                    date = date,
                    initialMealType = meal,
                    onBack = { navController.popBackStack() },
                    onFallbackManual = {
                        navController.popBackStack()
                        navController.navigate("add/$date/${meal.name}")
                    },
                    onFallbackPhotoAi = {
                        navController.popBackStack()
                        navController.navigate("photo/$date/${meal.name}")
                    }
                )
            }

            composable(
                route = "photo/{date}/{mealType}",
                arguments = listOf(
                    navArgument("date") { type = NavType.StringType },
                    navArgument("mealType") { type = NavType.StringType }
                )
            ) { backStack ->
                val date = backStack.arguments?.getString("date") ?: LocalDate.now().toString()
                val meal = MealType.fromString(backStack.arguments?.getString("mealType").orEmpty())
                PhotoAnalysisScreen(
                    date = date,
                    initialMealType = meal,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { switchToTab(TopTab.SETTINGS) }
                )
            }
        }
    }
}
