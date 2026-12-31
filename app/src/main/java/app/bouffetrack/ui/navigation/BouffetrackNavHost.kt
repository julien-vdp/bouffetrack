package app.bouffetrack.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import app.bouffetrack.ui.coach.CoachChatScreen
import app.bouffetrack.ui.coach.CoachHubScreen
import app.bouffetrack.ui.components.AddDishModalSheet
import app.bouffetrack.ui.history.HistoryScreen
import app.bouffetrack.ui.photo.PhotoAnalysisScreen
import app.bouffetrack.ui.scanner.BarcodeScannerScreen
import app.bouffetrack.ui.settings.SettingsScreen
import app.bouffetrack.ui.stats.StatsScreen
import app.bouffetrack.ui.today.TodayScreen
import java.time.LocalDate
import java.time.LocalTime

private enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", "Journal", Icons.Filled.Restaurant, Icons.Outlined.Restaurant),
    COACH("coach_hub", "Coach", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    HISTORY("history", "Plats", Icons.Filled.History, Icons.Outlined.History),
    STATS("stats", "Bilan", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", "Réglages", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun BouffetrackAppRoot(
    shortcutAction: String? = null,
    onConsumeShortcut: () -> Unit = {},
    quickAddViewModel: QuickAddViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val recentDishes by quickAddViewModel.recentDishes.collectAsStateWithLifecycle()
    val savedMeals by quickAddViewModel.savedMeals.collectAsStateWithLifecycle()
    val showerUnlocked by quickAddViewModel.showerUnlocked.collectAsStateWithLifecycle()
    var showGlobalAddSheet by remember { mutableStateOf(false) }
    var openHealthLogSignal by remember { mutableIntStateOf(0) }

    val showFloatingDock = TopTab.entries.any { tab ->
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

    val defaultMeal = remember {
        when (LocalTime.now().hour) {
            in 5..10 -> MealType.BREAKFAST
            in 11..15 -> MealType.LUNCH
            in 18..22 -> MealType.DINNER
            else -> MealType.SNACK
        }
    }

    LaunchedEffect(shortcutAction) {
        if (shortcutAction != null) {
            val today = LocalDate.now().toString()
            when (shortcutAction) {
                "photo" -> navController.navigate("photo/$today/${defaultMeal.name}")
                "scan" -> navController.navigate("scan/$today/${defaultMeal.name}")
                "health_log" -> {
                    switchToTab(TopTab.TODAY)
                    openHealthLogSignal += 1
                }
            }
            onConsumeShortcut()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = TopTab.TODAY.route,
            modifier = Modifier
                .fillMaxSize()
                .then(if (showFloatingDock) Modifier.statusBarsPadding() else Modifier)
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
                    onOpenHistoryTab = { switchToTab(TopTab.HISTORY) },
                    onOpenCoachTab = { switchToTab(TopTab.COACH) },
                    openHealthLogSignal = openHealthLogSignal
                )
            }

            composable(TopTab.COACH.route) {
                CoachHubScreen(
                    onOpenCoachChat = { navController.navigate("coach") },
                    onOpenSettings = { switchToTab(TopTab.SETTINGS) }
                )
            }

            composable("coach") {
                CoachChatScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = {
                        navController.popBackStack()
                        switchToTab(TopTab.SETTINGS)
                    }
                )
            }

            composable(TopTab.HISTORY.route) {
                HistoryScreen(
                    onOpenAddDish = { showGlobalAddSheet = true }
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

        // Android 16 Material 3 Expressive Floating Pill Dock + Detached Squircle '+' FAB
        if (showFloatingDock) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                            ExpressiveDockItem(
                                tab = tab,
                                selected = selected,
                                onClick = { switchToTab(tab) }
                            )
                        }
                    }
                }

                // Detached Expressive Squircle '+' Primary Action Button
                Surface(
                    onClick = { showGlobalAddSheet = true },
                    modifier = Modifier.size(60.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 12.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Ajouter un plat",
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
            }
        }
    }

    if (showGlobalAddSheet) {
        val todayStr = LocalDate.now().toString()
        AddDishModalSheet(
            initialMealType = defaultMeal,
            recentDishes = recentDishes,
            savedMeals = savedMeals,
            showerUnlocked = showerUnlocked,
            onDismiss = { showGlobalAddSheet = false },
            onPickPhotoAi = { chosenMeal -> navController.navigate("photo/$todayStr/${chosenMeal.name}") },
            onPickBarcode = { chosenMeal -> navController.navigate("scan/$todayStr/${chosenMeal.name}") },
            onPickManualOrSearch = { chosenMeal -> navController.navigate("add/$todayStr/${chosenMeal.name}") },
            onQuickAddHistoryDish = { dish, chosenMeal ->
                quickAddViewModel.quickLogDish(dish, chosenMeal, todayStr)
            },
            onQuickAddSavedMeal = { meal, chosenMeal ->
                quickAddViewModel.quickLogSavedMeal(meal, chosenMeal, todayStr)
            },
            onOpenFullHistory = { switchToTab(TopTab.HISTORY) }
        )
    }
}

@Composable
private fun ExpressiveDockItem(
    tab: TopTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dockPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "dockContentColor"
    )

    Row(
        modifier = Modifier
            .height(46.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pillBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (selected) 11.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = contentColor,
            modifier = Modifier.size(21.dp)
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
