package com.midas.habitflow.feature.settings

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BrutalButton
import com.midas.habitflow.core.designsystem.BrutalCard
import com.midas.habitflow.core.designsystem.BrutalInk
import com.midas.habitflow.core.designsystem.BrutalLime
import com.midas.habitflow.core.designsystem.BrutalOutlineButton
import com.midas.habitflow.core.designsystem.BrutalSun
import com.midas.habitflow.core.designsystem.Sticker

@Composable
fun SettingsScreen(
    onOpenPaywall: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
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
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Sticker(text = "Tune up", background = BrutalSun, rotation = 4f)
                }

                PlanCard(
                    state = state,
                    onGoPro = { onOpenPaywall("settings") },
                )

                SectionTitle("About")
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        SettingRow("Privacy policy", onClick = { dialog = "privacy" })
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        SettingRow("Terms of use", onClick = { dialog = "terms" })
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        SettingRow("Version", value = state.versionName)
                    }
                }

                if (state.debugBuild) {
                    SectionTitle("Developer (debug build)")
                    BrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InfoRow("Firebase", if (state.firebaseEnabled) "Configured" else "Dev fallback (local flags)")
                            InfoRow("Ads", if (state.adsEnabled) "Enabled" else "Disabled")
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
                                BrutalOutlineButton(
                                    onClick = viewModel::refreshFlags,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Refresh remote config", fontWeight = FontWeight.ExtraBold) }
                                BrutalOutlineButton(
                                    onClick = viewModel::resetOnboarding,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Reset onboarding", fontWeight = FontWeight.ExtraBold) }
                                BrutalOutlineButton(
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
            title = "Privacy policy",
            body = "HabitFlow keeps your habits and check-ins on this device. This demo build doesn't collect personal information or send your habit names anywhere.",
            onDismiss = { dialog = null },
        )
        "terms" -> InfoDialog(
            title = "Terms of use",
            body = "This demo build is for evaluation only. Purchases are simulated and no real charges are made. Use your own judgment when building lasting habits.",
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun PlanCard(state: SettingsUiState, onGoPro: () -> Unit) {
    val cardColor = if (state.premium) BrutalLime else MaterialTheme.colorScheme.surface
    val titleColor = if (state.premium) BrutalInk else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (state.premium) BrutalInk.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    BrutalCard(
        modifier = Modifier.fillMaxWidth(),
        color = cardColor,
        shape = RoundedCornerShape(24.dp),
        shadowOffset = 5.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (state.premium) "HabitFlow Pro (demo)" else "Free plan",
                style = MaterialTheme.typography.titleLarge,
                color = titleColor,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = when {
                    state.premium && state.planId == "weekly" -> "Weekly demo plan active. Unlimited habits unlocked."
                    state.premium -> "Annual demo plan active. Unlimited habits unlocked."
                    state.paywallEnabled -> "Up to ${state.freeHabitLimit} habits and every core feature. Pro unlocks unlimited habits."
                    else -> "Pro is unavailable right now. Enjoy every core feature for free."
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
                    Text("Manage plan", fontWeight = FontWeight.Black, color = BrutalInk)
                }
            } else {
                BrutalButton(
                    onClick = onGoPro,
                    enabled = state.paywallEnabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(18.dp),
                    shadowOffset = 4.dp,
                ) {
                    Text("Go Pro", fontWeight = FontWeight.Black, fontSize = 17.sp)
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
                contentDescription = "Open $label",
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
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.ExtraBold)
            }
        },
    )
}
