package com.midas.habitflow.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.ads.AdConsentStatus
import com.midas.habitflow.core.designsystem.BentoBadge
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.designsystem.BentoMint
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.BentoRose
import com.midas.habitflow.core.designsystem.BentoSky
import com.midas.habitflow.core.designsystem.BentoSoftButton
import com.midas.habitflow.core.designsystem.BentoSparkle
import com.midas.habitflow.core.designsystem.BentoStamp
import com.midas.habitflow.core.findActivity
import com.midas.habitflow.core.i18n.AppLanguage
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.localizedMessage
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.feature.paywall.annualSavingsPercent

@Composable
fun SettingsScreen(
    onOpenPaywall: (String) -> Unit,
    onOpenLanguage: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var adsDebugOpen by rememberSaveable { mutableStateOf(false) }
    var notificationsEnabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleResumeEffect(Unit) {
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(strings.localizedMessage(message))
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { insets ->
        Box(
            modifier = Modifier.padding(insets).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("Settings"),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    BentoBadge(text = "Tune up", background = BentoPeach, rotation = 4f)
                }

                PlanCard(
                    state = state,
                    onGoPro = { onOpenPaywall("settings") },
                )

                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        SettingRow(
                            label = tr("Notifications"),
                            iconColor = BentoPeach,
                            icon = Icons.Default.Notifications,
                            trailing = {
                                StatusPill(
                                    text = if (notificationsEnabled) tr("On") else tr("Off"),
                                    active = notificationsEnabled,
                                )
                            },
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                context.findActivity()?.startActivity(intent) ?: context.startActivity(intent)
                            },
                        )
                        RowDivider()
                        val languageName = AppLanguage.fromCode(LocalStrings.current.languageCode)?.englishName
                            ?: AppLanguage.ENGLISH.englishName
                        SettingRow(
                            label = tr("Language"),
                            iconColor = BentoSky,
                            customIcon = { GlobeIcon() },
                            value = languageName,
                            onClick = onOpenLanguage,
                        )
                    }
                }

                SectionTitle(tr("About"))
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        SettingRow(
                            label = tr("Privacy policy"),
                            iconColor = BentoMint,
                            icon = Icons.Default.Lock,
                            onClick = { dialog = "privacy" },
                        )
                        RowDivider()
                        if (state.privacyOptionsRequired) {
                            SettingRow(
                                label = tr("Privacy options"),
                                iconColor = BentoLilac,
                                icon = Icons.Default.Settings,
                                onClick = { context.findActivity()?.let(viewModel::showPrivacyOptions) },
                            )
                            RowDivider()
                        }
                        SettingRow(
                            label = tr("Terms of use"),
                            iconColor = BentoButter,
                            icon = Icons.Default.Info,
                            onClick = { dialog = "terms" },
                        )
                        RowDivider()
                        SettingRow(
                            label = tr("Version"),
                            iconColor = BentoRose,
                            icon = Icons.Default.Star,
                            value = state.versionName,
                        )
                    }
                }

                if (state.debugBuild) {
                    SectionTitle("Developer (debug build)")
                    BentoCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InfoRow("Firebase", if (state.firebaseEnabled) "Configured" else "Dev fallback (local flags)")
                            InfoRow("Ads", if (state.adsEnabled) "Enabled" else "Disabled")
                            InfoRow("Consent", consentLabel(state.consentStatus))
                            InfoRow("Launch interstitial", if (state.interstitialOpenEnabled) "Enabled" else "Disabled")
                            InfoRow("In-app interstitial", if (state.interstitialInAppEnabled) "Enabled" else "Disabled")
                            InfoRow("App open ad", if (state.appOpenEnabled) "Enabled" else "Disabled")
                            InfoRow("Rewarded ad", if (state.rewardedEnabled) "Enabled" else "Disabled")
                            InfoRow(
                                "Ad gaps",
                                "inter ${state.interAdGapSec}s · open ${state.openAdGapSec}s · cross ${state.openAdInterAdGapSec}s",
                            )
                            InfoRow("Native Home", if (state.nativeHomeEnabled) "Enabled" else "Disabled")
                            InfoRow("Native Language 1", if (state.nativeLanguage1Enabled) "Enabled" else "Disabled")
                            InfoRow("Native Language 2", if (state.nativeLanguage2Enabled) "Enabled" else "Disabled")
                            InfoRow("Native Onb Full (2→3)", if (state.nativeOnboardingFullEnabled) "Enabled" else "Disabled")
                            InfoRow("Banner Habit Detail", if (state.bannerHabitDetailEnabled) "Enabled" else "Disabled")
                            InfoRow("Ad units", state.adUnitSource)
                            InfoRow("Paywall", if (state.paywallEnabled) "Enabled" else "Disabled")
                            InfoRow("Free habit limit", state.freeHabitLimit.toString())
                            InfoRow("Ad network priority", state.adNetworkPriority)
                            InfoRow("Paywall variant", state.paywallExperimentVariant)
                            InfoRow("Default plan", state.paywallDefaultPlan)
                            InfoRow("Annual price", state.annualPrice)
                            InfoRow("Weekly price", state.weeklyPrice)

                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BentoSoftButton(
                                    onClick = { adsDebugOpen = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Ads debug", fontWeight = FontWeight.ExtraBold) }
                                BentoSoftButton(
                                    onClick = viewModel::refreshFlags,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Refresh remote config", fontWeight = FontWeight.ExtraBold) }
                                BentoSoftButton(
                                    onClick = viewModel::resetOnboarding,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Reset onboarding", fontWeight = FontWeight.ExtraBold) }
                                BentoSoftButton(
                                    onClick = viewModel::resetDemo,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Reset demo entitlement", fontWeight = FontWeight.ExtraBold) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    when (dialog) {
        "privacy" -> InfoDialog(
            title = tr("Privacy policy"),
            body = tr("HabitFlow keeps your habits and check-ins on this device. This demo build shows ads through Google AdMob (test ads) and sends anonymous usage events to Firebase Analytics — never your habit names. Where required, you can change your ad consent choices with Privacy options."),
            onDismiss = { dialog = null },
        )
        "terms" -> InfoDialog(
            title = tr("Terms of use"),
            body = tr("This demo build is for evaluation only. Purchases are simulated and no real charges are made. Use your own judgment when building lasting habits."),
            onDismiss = { dialog = null },
        )
    }

    if (adsDebugOpen) {
        AdsDebugDialog(
            state = state,
            onAdsEnabled = viewModel::setAdsOverride,
            onInterstitialOpen = viewModel::setInterstitialOpenOverride,
            onInterstitialInApp = viewModel::setInterstitialInAppOverride,
            onAppOpen = viewModel::setAppOpenOverride,
            onRewarded = viewModel::setRewardedOverride,
            onNativeHome = viewModel::setNativeHomeOverride,
            onNativeLanguage1 = viewModel::setNativeLanguage1Override,
            onNativeLanguage2 = viewModel::setNativeLanguage2Override,
            onNativeOnboardingFull = viewModel::setNativeOnboardingFullOverride,
            onBannerHabitDetail = viewModel::setBannerHabitDetailOverride,
            onReset = viewModel::clearAdOverrides,
            onDismiss = { adsDebugOpen = false },
        )
    }
}

private fun consentLabel(status: AdConsentStatus): String = when (status) {
    AdConsentStatus.NOT_STARTED -> "Not started"
    AdConsentStatus.UPDATING -> "Updating"
    AdConsentStatus.ALLOWED -> "Allowed"
    AdConsentStatus.DENIED -> "Denied"
    AdConsentStatus.FAILED -> "Failed"
}

@Composable
private fun AdsDebugDialog(
    state: SettingsUiState,
    onAdsEnabled: (Boolean) -> Unit,
    onInterstitialOpen: (Boolean) -> Unit,
    onInterstitialInApp: (Boolean) -> Unit,
    onAppOpen: (Boolean) -> Unit,
    onRewarded: (Boolean) -> Unit,
    onNativeHome: (Boolean) -> Unit,
    onNativeLanguage1: (Boolean) -> Unit,
    onNativeLanguage2: (Boolean) -> Unit,
    onNativeOnboardingFull: (Boolean) -> Unit,
    onBannerHabitDetail: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text("Ads debug", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Debug builds only. Toggles override Remote Config on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OverrideToggleRow("Ads enabled", state.adsEnabled, onAdsEnabled)
                OverrideToggleRow("Launch interstitial", state.interstitialOpenEnabled, onInterstitialOpen)
                OverrideToggleRow("In-app interstitial", state.interstitialInAppEnabled, onInterstitialInApp)
                OverrideToggleRow("App open ad", state.appOpenEnabled, onAppOpen)
                OverrideToggleRow("Rewarded ad", state.rewardedEnabled, onRewarded)
                OverrideToggleRow("Native ad on Home", state.nativeHomeEnabled, onNativeHome)
                OverrideToggleRow("Native Language 1", state.nativeLanguage1Enabled, onNativeLanguage1)
                OverrideToggleRow("Native Language 2 (click)", state.nativeLanguage2Enabled, onNativeLanguage2)
                OverrideToggleRow("Native Full (Onb 2→3)", state.nativeOnboardingFullEnabled, onNativeOnboardingFull)
                OverrideToggleRow("Banner Habit Detail", state.bannerHabitDetailEnabled, onBannerHabitDetail)
                TextButton(
                    onClick = onReset,
                    enabled = state.debugOverrides.isActive,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Use Remote Config values", fontWeight = FontWeight.ExtraBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.ExtraBold)
            }
        },
    )
}

@Composable
private fun OverrideToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private val ProHighlights = listOf(
    "Unlimited habits" to BentoButter,
    "Ad-free experience" to BentoMint,
    "Full check-in history & insights" to BentoPeach,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanCard(state: SettingsUiState, onGoPro: () -> Unit) {
    if (state.premium) {
        BentoCard(
            modifier = Modifier.fillMaxWidth(),
            color = BentoMint,
            shape = RoundedCornerShape(32.dp),
            onClick = if (state.paywallEnabled) onGoPro else null,
        ) {
            Box(Modifier.fillMaxWidth()) {
                BentoSparkle(
                    color = BentoButter.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 72.dp)
                        .size(18.dp),
                )
                BentoStamp(
                    text = "PRO",
                    color = BentoButter,
                    size = 50.dp,
                    rotation = 9f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 16.dp),
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoBadge(text = "Pro demo", background = Color.White, rotation = -2f)
                    Text(
                        text = tr("HabitFlow Pro (demo)"),
                        style = MaterialTheme.typography.titleLarge,
                        color = BentoInk,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(end = 60.dp),
                    )
                    Text(
                        text = if (state.planId == "weekly") {
                            tr("Weekly demo plan active. Unlimited habits unlocked.")
                        } else {
                            tr("Annual demo plan active. Unlimited habits unlocked.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = BentoInk.copy(alpha = 0.78f),
                    )
                    BentoButton(
                        onClick = onGoPro,
                        enabled = state.paywallEnabled,
                        containerColor = Color.White.copy(alpha = 0.82f),
                        contentColor = BentoInk,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Text(tr("Manage plan"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        return
    }

    if (!state.paywallEnabled) {
        BentoCard(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BentoBadge(text = "Free plan", background = BentoMint, rotation = -2f)
                Text(
                    text = tr("Pro is unavailable right now. Enjoy every core feature for free."),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val savings = annualSavingsPercent(state.annualPrice, state.weeklyPrice)
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        color = BentoLilac,
        shape = RoundedCornerShape(26.dp),
        onClick = onGoPro,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.34f),
                    radius = 44.dp.toPx(),
                    center = Offset(size.width - 10.dp.toPx(), 16.dp.toPx()),
                )
                drawCircle(
                    color = BentoMint.copy(alpha = 0.50f),
                    radius = 30.dp.toPx(),
                    center = Offset(size.width - 56.dp.toPx(), -10.dp.toPx()),
                )
            }
            BentoSparkle(
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 52.dp)
                    .size(11.dp),
            )
            BentoStamp(
                text = "PRO",
                color = BentoButter,
                size = 42.dp,
                rotation = 9f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp),
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.padding(end = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (savings != null) {
                        Text(
                            text = tr("Best value · Save {0}%", savings).uppercase(LocalStrings.current.locale),
                            color = BentoInk,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BentoPeach)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    } else {
                        BentoBadge(text = "Upgrade", background = BentoButter, rotation = -2f)
                    }
                    Text(
                        text = "HabitFlow Pro",
                        fontSize = 22.sp,
                        lineHeight = 25.sp,
                        letterSpacing = (-0.5).sp,
                        color = BentoInk,
                        fontWeight = FontWeight.Black,
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ProHighlights.forEach { (label, tint) ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.64f))
                                .padding(start = 4.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(tint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = BentoInk,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                            Text(
                                text = tr(label),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoInk,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.annualPrice,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = BentoInk,
                        )
                        Text(
                            text = tr("Demo only. No payment or subscription."),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            color = BentoInk.copy(alpha = 0.68f),
                        )
                    }
                    BentoButton(
                        onClick = onGoPro,
                        containerColor = BentoInk,
                        contentColor = Color.White,
                        minHeight = 44.dp,
                        horizontalPadding = 18.dp,
                        verticalPadding = 10.dp,
                    ) {
                        Text(tr("Go Pro"), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

@Composable
private fun SettingRow(
    label: String,
    iconColor: Color,
    icon: ImageVector? = null,
    customIcon: (@Composable () -> Unit)? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconColor),
            contentAlignment = Alignment.Center,
        ) {
            when {
                customIcon != null -> customIcon()
                icon != null -> Icon(
                    icon,
                    contentDescription = null,
                    tint = BentoInk,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        when {
            trailing != null -> trailing()
            value != null -> Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = tr("Open {0}", label),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun StatusPill(text: String, active: Boolean) {
    val bg = if (active) BentoMint else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active) BentoInk else MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = text,
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun GlobeIcon() {
    Canvas(Modifier.size(19.dp)) {
        val sw = 1.9.dp.toPx()
        val pad = sw / 2f
        val d = size.minDimension - sw
        drawOval(
            color = BentoInk,
            topLeft = Offset(pad, pad),
            size = Size(d, d),
            style = Stroke(width = sw),
        )
        drawOval(
            color = BentoInk,
            topLeft = Offset(size.width * 0.30f, pad),
            size = Size(size.width * 0.40f, d),
            style = Stroke(width = sw * 0.9f),
        )
        drawLine(
            color = BentoInk,
            start = Offset(pad + 1.dp.toPx(), size.height * 0.5f),
            end = Offset(size.width - pad - 1.dp.toPx(), size.height * 0.5f),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close"), fontWeight = FontWeight.ExtraBold)
            }
        },
    )
}
