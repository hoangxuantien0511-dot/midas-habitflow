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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.style.TextOverflow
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
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr("Choose your language"),
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Pick the language you're most comfortable with. You can change it later in Settings."),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = tr("Language"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = AppLanguage.SYSTEM.code, span = { GridItemSpan(maxLineSpan) }) {
                        LanguageRow(
                            language = AppLanguage.SYSTEM,
                            selected = selected == AppLanguage.SYSTEM.code,
                            deviceLabel = tr("Device language"),
                            onClick = {
                                selected = AppLanguage.SYSTEM.code
                                languageAdViewModel?.onLanguageTapped()
                            },
                        )
                    }
                    items(
                        items = AppLanguage.entries.filter { it != AppLanguage.SYSTEM },
                        key = { it.code },
                    ) { language ->
                        LanguageTile(
                            language = language,
                            selected = selected == language.code,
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
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 48.dp,
                            verticalPadding = 10.dp,
                            horizontalPadding = 16.dp,
                        ) {
                            Text(
                                text = tr("Start now"),
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (languageAdViewModel != null) {
                        LanguageNativeAdSlot(
                            viewModel = languageAdViewModel,
                            modifier = Modifier.padding(top = 6.dp),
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
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 48.dp,
                        verticalPadding = 10.dp,
                        horizontalPadding = 16.dp,
                    ) {
                        Text(
                            text = tr("Apply"),
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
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
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (selected) BentoInk else scheme.onSurface
    val secondary = if (language == AppLanguage.SYSTEM) deviceLabel else language.nativeName
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) BentoButter else scheme.surface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (language == AppLanguage.SYSTEM) tr("Default language") else language.englishName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (secondary.isNotEmpty() && secondary != language.englishName) {
            Spacer(Modifier.size(8.dp))
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Spacer(Modifier.size(8.dp))
            SelectedCheck()
        }
    }
}

@Composable
private fun LanguageTile(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (selected) BentoInk else scheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) BentoButter else scheme.surface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = language.englishName,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (language.nativeName.isNotEmpty() && language.nativeName != language.englishName) {
                Text(
                    text = language.nativeName,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Spacer(Modifier.size(6.dp))
            SelectedCheck()
        }
    }
}

@Composable
private fun SelectedCheck() {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(BentoInk),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = BentoButter,
            modifier = Modifier.size(12.dp),
        )
    }
}
