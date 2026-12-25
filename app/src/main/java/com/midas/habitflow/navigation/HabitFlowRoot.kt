package com.midas.habitflow.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.midas.habitflow.ads.HomeCollapseAdOverlay
import com.midas.habitflow.ads.HomeCollapseAdStrip
import com.midas.habitflow.ads.HomeCollapseAdViewModel
import com.midas.habitflow.ads.OnboardingFullNativeAdViewModel
import com.midas.habitflow.core.findActivity
import com.midas.habitflow.core.i18n.ProvideAppLanguage
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.feature.habitdetail.HabitDetailScreen
import com.midas.habitflow.feature.home.HomeScreen
import com.midas.habitflow.feature.insights.InsightsScreen
import com.midas.habitflow.feature.language.LanguageScreen
import com.midas.habitflow.feature.onboarding.OnboardingScreen
import com.midas.habitflow.feature.paywall.PaywallScreen
import com.midas.habitflow.feature.settings.SettingsScreen

private const val ROUTE_HOME = "home"
private const val ROUTE_INSIGHTS = "insights"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_LANGUAGE = "language"
private const val ROUTE_HABIT_DETAIL = "habit/{habitId}"
private const val ROUTE_PAYWALL = "paywall/{placement}"

private data class TopLevelTab(val route: String, val label: String, val icon: ImageVector)

private val TopLevelTabs = listOf(
    TopLevelTab(ROUTE_HOME, "Today", Icons.Default.Home),
    TopLevelTab(ROUTE_INSIGHTS, "Insights", Icons.Default.DateRange),
    TopLevelTab(ROUTE_SETTINGS, "Settings", Icons.Default.Settings),
)

@Composable
fun HabitFlowRoot(
    appViewModel: AppViewModel = hiltViewModel(),
    openHabitId: Long? = null,
    onOpenHabitConsumed: () -> Unit = {},
) {
    val onboardingCompleted by appViewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val launchGateDone by appViewModel.launchGateDone.collectAsStateWithLifecycle()
    val pendingPaywallPlacement by appViewModel.pendingPaywallPlacement.collectAsStateWithLifecycle()
    val languageState by appViewModel.languageState.collectAsStateWithLifecycle()
    ProvideAppLanguage(storedCode = languageState.code) {
        when {
            !launchGateDone -> LaunchSplashScreen()
            !languageState.loaded || onboardingCompleted == null -> Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {}
            languageState.code == null || onboardingCompleted == false -> {
                val onboardingFullAdViewModel: OnboardingFullNativeAdViewModel =
                    hiltViewModel(key = "onboarding_full_native_ad")
                if (languageState.code == null) {
                    LanguageScreen(
                        firstRun = true,
                        onDone = {},
                        onPreloadOnboardingAd = if (onboardingCompleted == false) {
                            onboardingFullAdViewModel::preloadIfEligible
                        } else {
                            null
                        },
                    )
                } else {
                    OnboardingScreen(fullAdViewModel = onboardingFullAdViewModel)
                }
            }
            else -> MainScaffold(
                pendingPaywallPlacement = pendingPaywallPlacement,
                onPendingPaywallConsumed = appViewModel::consumePendingPaywall,
                onPaywallClosedWithoutPurchase = appViewModel::onPaywallClosedWithoutPurchase,
                openHabitId = openHabitId,
                onOpenHabitConsumed = onOpenHabitConsumed,
            )
        }
    }
}

@Composable
private fun MainScaffold(
    pendingPaywallPlacement: String?,
    onPendingPaywallConsumed: () -> Unit,
    onPaywallClosedWithoutPurchase: (android.app.Activity) -> Unit,
    openHabitId: Long?,
    onOpenHabitConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TopLevelTabs.map { it.route }
    val homeAdViewModel: HomeCollapseAdViewModel = hiltViewModel(key = "home_collapse_ad")
    val homeAdState by homeAdViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(pendingPaywallPlacement) {
        val placement = pendingPaywallPlacement ?: return@LaunchedEffect
        navController.navigate("paywall/$placement")
        onPendingPaywallConsumed()
    }

    LaunchedEffect(openHabitId) {
        val habitId = openHabitId ?: return@LaunchedEffect
        navController.navigate("habit/$habitId")
        onOpenHabitConsumed()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .navigationBarsPadding(),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TopLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(18.dp))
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
                                        )
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.size(3.dp))
                                    Text(
                                        text = tr(tab.label),
                                        color = contentColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        HomeCollapseAdStrip(viewModel = homeAdViewModel)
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
                        onOpenLanguage = { navController.navigate(ROUTE_LANGUAGE) },
                    )
                }
                composable(ROUTE_LANGUAGE) {
                    LanguageScreen(
                        firstRun = false,
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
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
                    PaywallScreen(
                        onClose = { purchaseCompleted ->
                            navController.popBackStack()
                            if (!purchaseCompleted) {
                                context.findActivity()?.let(onPaywallClosedWithoutPurchase)
                            }
                        },
                    )
                }
            }
        }
        HomeCollapseAdOverlay(
            state = homeAdState,
            onCollapse = homeAdViewModel::collapse,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
