package com.midas.habitflow.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.midas.habitflow.core.designsystem.BrutalInk
import com.midas.habitflow.core.designsystem.BrutalLime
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
                val barShape = RoundedCornerShape(26.dp)
                val outline = MaterialTheme.colorScheme.outline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
                ) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(barShape)
                            .background(outline),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(barShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.5.dp, outline, barShape)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabShape = RoundedCornerShape(20.dp)
                            val contentColor = if (selected) BrutalInk else MaterialTheme.colorScheme.onSurface
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clip(tabShape)
                                    .background(if (selected) BrutalLime else Color.Transparent)
                                    .then(if (selected) Modifier.border(2.dp, outline, tabShape) else Modifier)
                                    .selectable(
                                        selected = selected,
                                        role = Role.Tab,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                    ),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    tab.icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = tab.label,
                                    color = contentColor,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                                )
                            }
                        }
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
