package com.midas.habitflow.feature.language

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.ads.LanguageNativeAdSlot
import com.midas.habitflow.ads.LanguageNativeAdViewModel
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.i18n.AppLanguage
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.tr

@Composable
fun LanguageScreen(
    firstRun: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onPreloadOnboardingAd: (() -> Unit)? = null,
    viewModel: LanguageViewModel = hiltViewModel(),
) {
    val stored by viewModel.storedCode.collectAsStateWithLifecycle()
    val languageAdViewModel: LanguageNativeAdViewModel? = if (firstRun) hiltViewModel() else null
    val strings = LocalStrings.current
    var selected by rememberSaveable { mutableStateOf<String?>(if (firstRun) null else "") }
    var initialized by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(firstRun) {
        if (firstRun) onPreloadOnboardingAd?.invoke()
    }

    LaunchedEffect(stored.loaded) {
        if (!initialized && stored.loaded) {
            if (!firstRun) selected = stored.code ?: ""
            initialized = true
        }
    }
    BackHandler(enabled = onBack != null) { onBack?.invoke() }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                if (firstRun) {
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = tr("Choose your language"),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("Pick the language you're most comfortable with. You can change it later in Settings."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(16.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onBack?.invoke() },
                            modifier = Modifier.size(48.dp).clip(CircleShape),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Back"),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = tr("Language"),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(AppLanguage.entries, key = { it.code }) { language ->
                        LanguageRow(
                            language = language,
                            selected = selected == language.code,
                            deviceLabel = tr("Device language"),
                            onClick = {
                                selected = language.code
                                languageAdViewModel?.onLanguageTapped()
                            },
                        )
                    }
                }

                if (firstRun) {
                    AnimatedVisibility(
                        visible = selected != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        BentoButton(
                            onClick = {
                                selected?.let { code ->
                                    viewModel.select(code)
                                    onDone()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                        ) {
                            Text(
                                text = tr("Start now"),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (languageAdViewModel != null) {
                        LanguageNativeAdSlot(
                            viewModel = languageAdViewModel,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                } else {
                    BentoButton(
                        onClick = {
                            selected?.let { code ->
                                viewModel.select(code)
                                onDone()
                            }
                        },
                        enabled = stored.loaded,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                    ) {
                        Text(
                            text = tr("Apply"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LanguageRow(
    language: AppLanguage,
    selected: Boolean,
    deviceLabel: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    val contentColor = if (selected) BentoInk else scheme.onSurface
    val secondary = if (language == AppLanguage.SYSTEM) deviceLabel else language.nativeName
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (selected) BentoButter else scheme.surface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (language == AppLanguage.SYSTEM) tr("Default language") else language.englishName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.weight(1f),
        )
        if (secondary.isNotEmpty() && secondary != language.englishName) {
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor.copy(alpha = 0.7f),
            )
        }
        if (selected) {
            Spacer(Modifier.size(10.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(BentoInk),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = BentoButter,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
