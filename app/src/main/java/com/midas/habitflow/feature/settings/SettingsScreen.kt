package com.midas.habitflow.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.ads.AdConsentStatus
import com.midas.habitflow.core.designsystem.BentoBadge
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.BentoSoftButton
import com.midas.habitflow.core.findActivity
import com.midas.habitflow.core.i18n.AppLanguage
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.localizedMessage
import com.midas.habitflow.core.i18n.tr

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

                SectionTitle(tr("About"))
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        SettingRow(
                            tr("Notifications"),
                            value = if (notificationsEnabled) tr("On") else tr("Off"),
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                context.findActivity()?.startActivity(intent) ?: context.startActivity(intent)
                            },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        val languageName = AppLanguage.fromCode(LocalStrings.current.languageCode)?.englishName
                            ?: AppLanguage.ENGLISH.englishName
                        SettingRow(tr("Language"), value = languageName, onClick = onOpenLanguage)
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        SettingRow(tr("Privacy policy"), onClick = { dialog = "privacy" })
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        if (state.privacyOptionsRequired) {
                            SettingRow(
                                tr("Privacy options"),
                                onClick = { context.findActivity()?.let(viewModel::showPrivacyOptions) },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            )
                        }
                        SettingRow(tr("Terms of use"), onClick = { dialog = "terms" })
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        SettingRow(tr("Version"), value = state.versionName)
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

@Composable
private fun PlanCard(state: SettingsUiState, onGoPro: () -> Unit) {
    val cardColor = if (state.premium) BentoLilac else MaterialTheme.colorScheme.surface
    val titleColor = if (state.premium) BentoInk else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (state.premium) BentoInk.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        color = cardColor,
        shape = RoundedCornerShape(30.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (state.premium) tr("HabitFlow Pro (demo)") else tr("Free plan"),
                style = MaterialTheme.typography.titleLarge,
                color = titleColor,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = when {
                    state.premium && state.planId == "weekly" -> tr("Weekly demo plan active. Unlimited habits unlocked.")
                    state.premium -> tr("Annual demo plan active. Unlimited habits unlocked.")
                    state.paywallEnabled -> tr("Up to {0} habits and every core feature. Pro unlocks unlimited habits.", state.freeHabitLimit)
                    else -> tr("Pro is unavailable right now. Enjoy every core feature for free.")
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = bodyColor,
            )
            if (state.premium) {
                TextButton(
                    onClick = onGoPro,
                    enabled = state.paywallEnabled,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(tr("Manage plan"), fontWeight = FontWeight.ExtraBold, color = BentoInk)
                }
            } else {
                BentoButton(
                    onClick = onGoPro,
                    enabled = state.paywallEnabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(tr("Go Pro"), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun SettingRow(label: String, value: String? = null, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = tr("Open {0}", label),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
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
