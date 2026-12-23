package com.midas.habitflow.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.midas.habitflow.feature.habitdetail.HabitDetailScreen
import com.midas.habitflow.feature.home.HomeScreen
import com.midas.habitflow.feature.insights.InsightsScreen
import com.midas.habitflow.feature.onboarding.OnboardingScreen
import com.midas.habitflow.feature.paywall.PaywallScreen
import com.midas.habitflow.feature.settings.SettingsScreen

private const val ROUTE_HOME = "home"
private const val ROUTE_INSIGHTS = "insights"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_HABIT_DETAIL = "habit/{habitId}"
private const val ROUTE_PAYWALL = "paywall/{placement}"

private data class TopLevelTab(val route: String, val label: String, val icon: ImageVector)

private val TopLevelTabs = listOf(
    TopLevelTab(ROUTE_HOME, "Today", Icons.Default.Home),
    TopLevelTab(ROUTE_INSIGHTS, "Insights", Icons.Default.DateRange),
    TopLevelTab(ROUTE_SETTINGS, "Settings", Icons.Default.Settings),
)

@Composable
fun HabitFlowRoot(appViewModel: AppViewModel = hiltViewModel()) {
    val onboardingCompleted by appViewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val pendingPaywallPlacement by appViewModel.pendingPaywallPlacement.collectAsStateWithLifecycle()
    when (onboardingCompleted) {
        null -> Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {}
        false -> OnboardingScreen()
        true -> MainScaffold(
            pendingPaywallPlacement = pendingPaywallPlacement,
            onPendingPaywallConsumed = appViewModel::consumePendingPaywall,
        )
    }
}

@Composable
private fun MainScaffold(
    pendingPaywallPlacement: String?,
    onPendingPaywallConsumed: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TopLevelTabs.map { it.route }

    LaunchedEffect(pendingPaywallPlacement) {
        val placement = pendingPaywallPlacement ?: return@LaunchedEffect
        navController.navigate("paywall/$placement")
        onPendingPaywallConsumed()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    onOpenDetail = { habitId -> navController.navigate("habit/$habitId") },
                    onOpenPaywall = { placement -> navController.navigate("paywall/$placement") },
                    onOpenSettings = {
                        navController.navigate(ROUTE_SETTINGS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(ROUTE_INSIGHTS) {
                InsightsScreen()
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    onOpenPaywall = { placement -> navController.navigate("paywall/$placement") },
                )
            }
            composable(
                route = ROUTE_HABIT_DETAIL,
                arguments = listOf(navArgument("habitId") { type = NavType.LongType }),
            ) {
                HabitDetailScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_PAYWALL,
                arguments = listOf(navArgument("placement") { type = NavType.StringType }),
            ) {
                PaywallScreen(onClose = { navController.popBackStack() })
            }
        }
    }
}
