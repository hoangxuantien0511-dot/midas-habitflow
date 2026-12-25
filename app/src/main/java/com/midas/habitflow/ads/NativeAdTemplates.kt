package com.midas.habitflow.ads

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.i18n.tr

private const val NATIVE_SWAP_MS = 200
private const val LANG_CARD_PADDING_DP = 12f
private const val LANG_MEDIA_GAP_DP = 8f
private const val LANG_ICON_DP = 48f
private const val LANG_INFO_ROW_HEIGHT_DP = 56f
private const val LANG_CTA_HEIGHT_DP = 40f

@Immutable
internal data class AdPalette(
    val surface: Color,
    val border: Color,
    val title: Color,
    val body: Color,
    val mediaBacking: Color,
    val iconBacking: Color,
    val shimmerBase: Color,
    val shimmerHi: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val ctaBg: Color,
    val ctaText: Color,
)

@Composable
internal fun rememberAdPalette(): AdPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        AdPalette(
            surface = scheme.surface,
            border = scheme.outlineVariant,
            title = scheme.onSurface,
            body = scheme.onSurfaceVariant,
            mediaBacking = scheme.surfaceVariant,
            iconBacking = scheme.surfaceVariant,
            shimmerBase = scheme.surfaceVariant,
            shimmerHi = scheme.surfaceContainerLow,
            badgeBg = BentoButter,
            badgeText = BentoInk,
            ctaBg = BentoLilac,
            ctaText = BentoInk,
        )
    }
}

private val FullCloseCircle = Color(0x9917150F)

/**
 * Dual native ad slot for the first-run Language screen, modeled after m15-dj's
 * `activity_language.xml` + `ad_native.xml`:
 * - Matches HabitFlow's light/dark bento palette (white card & dark ink text in light mode).
 * - Shimmer height matches the real ad card height (same 354:199 media + 48dp icon/text + 40dp CTA).
 * - Stacks `LANGUAGE_1` and `LANGUAGE_2` and crossfades to `LANGUAGE_2` on first language tap.
 */
@Composable
fun LanguageNativeAdSlot(
    viewModel: LanguageNativeAdViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = rememberAdPalette()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.start()
                Lifecycle.Event.ON_PAUSE -> viewModel.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stop()
        }
    }

    val anyVisible = uiState.slot1 !is LanguageSlotState.Hidden || uiState.slot2 !is LanguageSlotState.Hidden
    if (!anyVisible) return

    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val mediaWidthDp = (screenWidthDp - 40f - LANG_CARD_PADDING_DP * 2).coerceAtLeast(160f)
    val mediaHeightDp = (mediaWidthDp * 199f / 354f).coerceIn(120f, 220f)
    val mediaHeightPx = remember(mediaHeightDp, context) { tplDp(context, mediaHeightDp) }

    val clickAlpha by animateFloatAsState(
        targetValue = if (uiState.showClickSlot) 1f else 0f,
        animationSpec = tween(NATIVE_SWAP_MS),
        label = "lang_ad_click_alpha",
    )
    val firstAlpha by animateFloatAsState(
        targetValue = if (uiState.showClickSlot) 0f else 1f,
        animationSpec = tween(NATIVE_SWAP_MS),
        label = "lang_ad_first_alpha",
    )

    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.border, shape),
    ) {
        // Slot 1: LANGUAGE_1 (shown before the first tap on a language item).
        when (val slot1 = uiState.slot1) {
            LanguageSlotState.Hidden -> Unit
            LanguageSlotState.Loading -> if (!uiState.showClickSlot) {
                LanguageAdShimmer(mediaHeightDp.dp, palette)
            }
            is LanguageSlotState.Ready -> {
                val view = remember(slot1.ad, mediaHeightPx, palette) {
                    createLanguageNativeAdView(context, slot1.ad, mediaHeightPx, palette)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = firstAlpha },
                ) {
                    key(slot1.ad, palette) {
                        AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Slot 2: LANGUAGE_2 (preloaded invisibly, crossfades in on first tap).
        when (val slot2 = uiState.slot2) {
            is LanguageSlotState.Ready -> if (uiState.showClickSlot || clickAlpha > 0f) {
                val view = remember(slot2.ad, mediaHeightPx, palette) {
                    createLanguageNativeAdView(context, slot2.ad, mediaHeightPx, palette)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = clickAlpha },
                ) {
                    key(slot2.ad, palette) {
                        AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            LanguageSlotState.Loading -> if (uiState.slot1 is LanguageSlotState.Hidden) {
                LanguageAdShimmer(mediaHeightDp.dp, palette)
            }
            LanguageSlotState.Hidden -> Unit
        }
    }
}

/**
 * Full-screen native ad overlay shown between onboarding step 2 and step 3 (modeled after
 * m15-dj's `OnboardingAdFragment` + `ad_native_full.xml`). Uses FIT_CENTER so media isn't cropped.
 */
@Composable
fun OnboardingFullNativeAdOverlay(
    ad: NativeAd,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val closeLabel = tr("Close")
    val context = LocalContext.current
    val view = remember(ad) { createFullScreenNativeAdView(context, ad) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        key(ad) {
            AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 10.dp, end = 12.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = closeLabel },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(FullCloseCircle, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Matches [createLanguageNativeAdView] exact dimensions so shimmer -> ad swap has zero jump. */
@Composable
private fun LanguageAdShimmer(mediaHeight: Dp, palette: AdPalette) {
    val transition = rememberInfiniteTransition(label = "lang_ad_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "lang_ad_shimmer_progress",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .padding(LANG_CARD_PADDING_DP.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(mediaHeight)
                .clip(RoundedCornerShape(8.dp))
                .tplShimmer(progress, palette),
        )
        Spacer(Modifier.height(LANG_MEDIA_GAP_DP.dp))
        Row(
            modifier = Modifier.height(LANG_INFO_ROW_HEIGHT_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(LANG_ICON_DP.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .tplShimmer(progress, palette),
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth(0.7f).height(16.dp).clip(RoundedCornerShape(6.dp)).tplShimmer(progress, palette))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).tplShimmer(progress, palette))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth(0.8f).height(12.dp).clip(RoundedCornerShape(6.dp)).tplShimmer(progress, palette))
            }
        }
        Spacer(Modifier.height(LANG_MEDIA_GAP_DP.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(LANG_CTA_HEIGHT_DP.dp)
                .clip(CircleShape)
                .tplShimmer(progress, palette),
        )
    }
}

private fun Modifier.tplShimmer(progress: Float, palette: AdPalette): Modifier = drawWithCache {
    val band = size.width * 0.7f
    val x = -band + progress * (size.width + band)
    val brush = Brush.linearGradient(
        colors = listOf(palette.shimmerBase, palette.shimmerHi, palette.shimmerBase),
        start = Offset(x, 0f),
        end = Offset(x + band, 0f),
    )
    onDrawBehind { drawRect(brush) }
}

private fun createLanguageNativeAdView(
    context: Context,
    ad: NativeAd,
    mediaHeightPx: Int,
    palette: AdPalette,
): NativeAdView {
    val root = NativeAdView(context).apply {
        setBackgroundColor(tplArgb(palette.surface))
    }
    val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val pad = tplDp(context, LANG_CARD_PADDING_DP)
        setPadding(pad, pad, pad, pad)
    }
    // Always reserve the exact media box height so shimmer -> ad swap never shifts height.
    val mediaContent = ad.mediaContent
    val media = if (mediaContent.hasVideoContent || mediaContent.mainImage != null) {
        MediaView(context).apply {
            imageScaleType = ImageView.ScaleType.FIT_CENTER
            clipToOutline = true
            background = tplRounded(tplArgb(palette.mediaBacking), 8f, context)
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, mediaHeightPx).apply {
                bottomMargin = tplDp(context, LANG_MEDIA_GAP_DP)
            }
        }
    } else {
        null
    }
    if (media != null) {
        column.addView(media)
    } else {
        column.addView(
            View(context).apply {
                background = tplRounded(tplArgb(palette.mediaBacking), 8f, context)
                layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, mediaHeightPx).apply {
                    bottomMargin = tplDp(context, LANG_MEDIA_GAP_DP)
                }
            }
        )
    }

    val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, tplDp(context, LANG_INFO_ROW_HEIGHT_DP)).apply {
            bottomMargin = tplDp(context, LANG_MEDIA_GAP_DP)
        }
    }
    val icon = tplIconView(context, ad, LANG_ICON_DP, palette)
    row.addView(icon)

    val texts = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply {
            marginStart = tplDp(context, 8f)
        }
    }
    val headlineRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    headlineRow.addView(tplBadge(context, palette.badgeBg, palette.badgeText))
    val headline = tplHeadline(context, ad, 16f, palette.title)
    headlineRow.addView(headline)
    texts.addView(headlineRow, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    val body = tplBody(context, ad, 2, palette.body)
    texts.addView(body, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    row.addView(texts)
    column.addView(row)

    val cta = tplCta(context, ad, LANG_CTA_HEIGHT_DP, 15f, palette.ctaBg, palette.ctaText)
    column.addView(cta, LinearLayout.LayoutParams(MATCH_PARENT, tplDp(context, LANG_CTA_HEIGHT_DP)))

    root.addView(column, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    root.headlineView = headline
    root.bodyView = body
    root.iconView = icon
    root.callToActionView = cta
    root.registerNativeAd(ad, media)
    return root
}

private fun createFullScreenNativeAdView(context: Context, ad: NativeAd): NativeAdView {
    val root = NativeAdView(context).apply {
        setBackgroundColor(android.graphics.Color.BLACK)
    }
    val frame = FrameLayout(context)
    val mediaContent = ad.mediaContent
    val media = if (mediaContent.hasVideoContent || mediaContent.mainImage != null) {
        MediaView(context).apply {
            // Keep FIT_CENTER (no CENTER_CROP) so images/videos aren't zoomed/cropped, matching m15-dj ad_native_full.xml.
            imageScaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER)
        }
    } else {
        null
    }
    if (media != null) frame.addView(media)

    val scrim = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.argb(190, 0, 0, 0),
                android.graphics.Color.argb(240, 0, 0, 0),
            ),
        )
        setPadding(
            tplDp(context, 16f),
            tplDp(context, 56f),
            tplDp(context, 16f),
            tplDp(context, 36f),
        )
    }
    val infoRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(tplDp(context, 48f), tplDp(context, 48f))
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        background = tplRounded(android.graphics.Color.DKGRAY, 10f, context)
        val drawable = ad.icon?.drawable
        setImageDrawable(drawable)
        visibility = if (drawable != null) View.VISIBLE else View.GONE
    }
    infoRow.addView(icon)

    val texts = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
            marginStart = tplDp(context, 10f)
        }
    }
    val headlineRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    headlineRow.addView(tplBadge(context, BentoButter, BentoInk))
    val headline = tplHeadline(context, ad, 16f, Color(0xFFFBFBFB))
    headlineRow.addView(headline)
    texts.addView(headlineRow, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    val body = tplBody(context, ad, 2, Color(0xFFD0CCC4))
    texts.addView(body, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    infoRow.addView(texts)
    scrim.addView(infoRow, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

    val cta = tplCta(context, ad, 44f, 16f, BentoLilac, BentoInk)
    scrim.addView(
        cta,
        LinearLayout.LayoutParams(MATCH_PARENT, tplDp(context, 44f)).apply {
            topMargin = tplDp(context, 14f)
        },
    )
    frame.addView(
        scrim,
        FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM),
    )

    root.addView(frame, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    root.headlineView = headline
    root.bodyView = body
    root.iconView = icon
    root.callToActionView = cta
    root.registerNativeAd(ad, media)
    return root
}

private fun tplIconView(
    context: Context,
    ad: NativeAd,
    sizeDp: Float,
    palette: AdPalette,
): ImageView = ImageView(context).apply {
    layoutParams = LinearLayout.LayoutParams(tplDp(context, sizeDp), tplDp(context, sizeDp))
    scaleType = ImageView.ScaleType.CENTER_CROP
    clipToOutline = true
    background = tplRounded(tplArgb(palette.iconBacking), 10f, context)
    val drawable = ad.icon?.drawable
    setImageDrawable(drawable)
    visibility = if (drawable != null) View.VISIBLE else View.GONE
}

@SuppressLint("SetTextI18n")
private fun tplBadge(context: Context, bg: Color, fg: Color): TextView = TextView(context).apply {
    text = "Ad"
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    setTextColor(tplArgb(fg))
    background = tplRounded(tplArgb(bg), 5f, context)
    setPadding(tplDp(context, 5f), tplDp(context, 1f), tplDp(context, 5f), tplDp(context, 1f))
    layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
        marginEnd = tplDp(context, 6f)
    }
}

private fun tplHeadline(context: Context, ad: NativeAd, sp: Float, color: Color): TextView = TextView(context).apply {
    text = ad.headline.orEmpty()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    setTextColor(tplArgb(color))
    maxLines = 1
    ellipsize = TextUtils.TruncateAt.END
    layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
}

private fun tplBody(context: Context, ad: NativeAd, maxLines: Int, color: Color): TextView = TextView(context).apply {
    text = ad.body.orEmpty()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
    setTextColor(tplArgb(color))
    this.maxLines = maxLines
    ellipsize = TextUtils.TruncateAt.END
    visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
}

private fun tplCta(
    context: Context,
    ad: NativeAd,
    heightDp: Float,
    sp: Float,
    bg: Color,
    fg: Color,
): TextView = TextView(context).apply {
    text = ad.callToAction.orEmpty()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    isAllCaps = true
    setTextColor(tplArgb(fg))
    gravity = Gravity.CENTER
    maxLines = 1
    ellipsize = TextUtils.TruncateAt.END
    background = tplRounded(tplArgb(bg), 100f, context)
    minimumHeight = tplDp(context, heightDp)
    visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
}

private fun tplRounded(color: Int, radiusDp: Float, context: Context): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = tplDp(context, radiusDp).toFloat()
        setColor(color)
    }

private fun tplArgb(color: Color): Int = android.graphics.Color.rgb(
    (color.red * 255f).toInt(),
    (color.green * 255f).toInt(),
    (color.blue * 255f).toInt(),
)

private fun tplDp(context: Context, value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()
