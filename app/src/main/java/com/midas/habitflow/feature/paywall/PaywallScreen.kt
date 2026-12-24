package com.midas.habitflow.feature.paywall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BentoBadge
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.designsystem.BentoMint
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.BentoStamp
import com.midas.habitflow.core.designsystem.drawBrandLandscape
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.localizedMessage
import com.midas.habitflow.core.i18n.tr

private val Benefits = listOf(
    "Unlimited habits",
    "Full check-in history & insights",
    "Ad-free experience",
    "Priority access to new features",
)

@Composable
fun PaywallScreen(
    onClose: (purchaseCompleted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current

    LaunchedEffect(state.finished) {
        if (state.finished) onClose(state.purchaseCompleted)
    }
    BackHandler { viewModel.dismiss("back") }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(
                    onClick = { viewModel.dismiss("close") },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = tr("Close"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ProHeroCard()

                if (state.premium) {
                    BentoCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = BentoMint,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = tr("Pro demo is active on this device."),
                            color = BentoInk,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Benefits.forEach { benefit ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(BentoButter),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = BentoInk,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = tr(benefit),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                val savings = annualSavingsPercent(state.annualPrice, state.weeklyPrice)
                PlanOption(
                    title = tr("Annual"),
                    price = state.annualPrice,
                    subtitle = tr("Billed yearly"),
                    badge = if (savings != null) tr("Best value · Save {0}%", savings) else tr("Best value"),
                    selected = state.selectedPlan == "annual",
                    onClick = { viewModel.selectPlan("annual") },
                )
                PlanOption(
                    title = tr("Weekly"),
                    price = state.weeklyPrice,
                    subtitle = tr("Billed weekly"),
                    badge = null,
                    selected = state.selectedPlan == "weekly",
                    onClick = { viewModel.selectPlan("weekly") },
                )

                state.message?.let { message ->
                    Text(
                        text = strings.localizedMessage(message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            BentoButton(
                onClick = viewModel::purchase,
                enabled = !state.processing && !state.premium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(top = 8.dp),
            ) {
                if (state.processing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = LocalContentColor.current,
                    )
                } else {
                    Text(
                        text = if (state.premium) tr("Pro demo active") else tr("Simulate purchase"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Text(
                text = tr("Demo only. No payment or subscription."),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = viewModel::restore) {
                    Text(tr("Restore purchase"), fontWeight = FontWeight.ExtraBold)
                }
                TextButton(onClick = { viewModel.dismiss("not_now") }) {
                    Text(tr("Not now"), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ProHeroCard() {
    BentoCard(
        modifier = Modifier.fillMaxWidth().height(196.dp),
        color = BentoLilac,
        shape = RoundedCornerShape(30.dp),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawBrandLandscape(
                sunCenter = Offset(size.width * .84f, size.height * .26f),
                sunRadius = minOf(size.height * .17f, size.width * .07f),
                showSparkles = false,
            )
        }
        BentoStamp(
            text = "PRO",
            color = BentoButter,
            size = 58.dp,
            rotation = 8f,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 14.dp, end = 14.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .widthIn(max = 200.dp),
        ) {
            BentoBadge(text = "Upgrade", background = BentoMint, rotation = -3f)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "HabitFlow Pro",
                style = MaterialTheme.typography.headlineMedium,
                color = BentoInk,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("Keep every streak going with unlimited habits and deeper insights."),
                style = MaterialTheme.typography.bodyMedium,
                color = BentoInk.copy(alpha = 0.75f),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanOption(
    title: String,
    price: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val contentColor = if (selected) BentoInk else scheme.onSurface
    val subtleColor = if (selected) BentoInk.copy(alpha = 0.72f) else scheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) BentoButter else scheme.surface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (selected) BentoInk else scheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = BentoButter,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        color = BentoInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BentoPeach)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(
                    text = price,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor,
                )
                Text(
                    text = " · $subtitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = subtleColor,
                )
            }
        }
    }
}
