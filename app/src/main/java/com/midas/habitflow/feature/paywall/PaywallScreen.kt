package com.midas.habitflow.feature.paywall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BrutalButton
import com.midas.habitflow.core.designsystem.BrutalCard
import com.midas.habitflow.core.designsystem.BrutalInk
import com.midas.habitflow.core.designsystem.BrutalLime
import com.midas.habitflow.core.designsystem.BrutalSun
import com.midas.habitflow.core.designsystem.BrutalViolet
import com.midas.habitflow.core.designsystem.StarburstBadge
import com.midas.habitflow.core.designsystem.drawBrandLandscape

private val Benefits = listOf(
    "Unlimited habits",
    "Full check-in history & insights",
    "Ad-free experience",
    "Priority access to new features",
)

private val HeroGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF6D3BF5), Color(0xFF9B5CFF), Color(0xFFC06BFF)),
)

@Composable
fun PaywallScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onClose()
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
                val shape = CircleShape
                Box {
                    Box(
                        Modifier
                            .matchParentSize()
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.outline),
                    )
                    IconButton(
                        onClick = { viewModel.dismiss("close") },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, MaterialTheme.colorScheme.outline, shape),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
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
                    BrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = BrutalLime,
                        shape = RoundedCornerShape(18.dp),
                        shadowOffset = 3.dp,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = "Pro demo is active on this device.",
                            color = BrutalInk,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    shadowOffset = 4.dp,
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
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(BrutalLime)
                                        .border(2.dp, BrutalInk, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = BrutalInk,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = benefit,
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
                    title = "Annual",
                    price = state.annualPrice,
                    subtitle = "Billed yearly",
                    badge = if (savings != null) "Best value · Save $savings%" else "Best value",
                    selected = state.selectedPlan == "annual",
                    onClick = { viewModel.selectPlan("annual") },
                )
                PlanOption(
                    title = "Weekly",
                    price = state.weeklyPrice,
                    subtitle = "Billed weekly",
                    badge = null,
                    selected = state.selectedPlan == "weekly",
                    onClick = { viewModel.selectPlan("weekly") },
                )

                state.message?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            BrutalButton(
                onClick = viewModel::purchase,
                enabled = !state.processing && !state.premium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(top = 8.dp),
                shape = RoundedCornerShape(20.dp),
                shadowOffset = 5.dp,
            ) {
                if (state.processing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = BrutalInk,
                    )
                } else {
                    Text(
                        text = if (state.premium) "Pro demo active" else "Simulate purchase",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Text(
                text = "Demo only. No payment or subscription.",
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
                    Text("Restore purchase", fontWeight = FontWeight.ExtraBold)
                }
                TextButton(onClick = { viewModel.dismiss("not_now") }) {
                    Text("Not now", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ProHeroCard() {
    val shape = RoundedCornerShape(28.dp)
    Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(shape)
                .background(BrutalInk),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(shape)
                .background(HeroGradient)
                .border(2.5.dp, BrutalInk, shape),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawBrandLandscape(
                    sunCenter = Offset(size.width * .80f, size.height * .40f),
                    sunRadius = minOf(size.height * .22f, size.width * .095f),
                    sparkleColor = Color.White,
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.38f to Color.Transparent,
                            1f to Color(0xFF24105A).copy(alpha = 0.94f),
                        ),
                    ),
            )
            StarburstBadge(
                text = "PRO",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp),
                color = BrutalLime,
                size = 68.dp,
                rotation = 10f,
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(BrutalSun)
                            .border(2.5.dp, BrutalInk, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = BrutalInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = "HabitFlow Pro",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                }
                Text(
                    text = "Keep every streak going with unlimited habits and deeper insights.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFEDE4FF),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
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
    val shape = RoundedCornerShape(22.dp)
    val outline = MaterialTheme.colorScheme.outline
    val contentColor = if (selected) BrutalInk else MaterialTheme.colorScheme.onSurface
    val subtleColor = if (selected) BrutalInk.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = if (selected) 5.dp else 3.dp, y = if (selected) 5.dp else 3.dp)
                .clip(shape)
                .background(outline),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (selected) BrutalLime else MaterialTheme.colorScheme.surface)
                .border(if (selected) 3.dp else 2.5.dp, outline, shape)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (selected) BrutalViolet else MaterialTheme.colorScheme.surfaceVariant)
                    .border(2.5.dp, outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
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
                            color = BrutalInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BrutalSun)
                                .border(1.5.dp, BrutalInk, CircleShape)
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
}
