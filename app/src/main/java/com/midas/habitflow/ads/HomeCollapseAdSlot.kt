package com.midas.habitflow.ads

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.midas.habitflow.core.i18n.tr
import kotlinx.coroutines.launch

private val AdCloseCircle = Color(0x87878780)

private const val MAX_CARD_WIDTH_DP = 620f
private const val CLOSE_SLIDE_MS = 300
private const val SHIMMER_MS = 1_200

/**
 * Strip docked below the bottom navigation on all top-level tabs (Today, Insights, Settings): shows
 * the loading skeleton while the ad loads or sits large over the screen, then the collapsed strip
 * once the user closes the large card. Stays composed across tab switches so the same ad is kept.
 */
@Composable
fun HomeCollapseAdStrip(
    viewModel: HomeCollapseAdViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onHomeVisible()
                Lifecycle.Event.ON_PAUSE -> viewModel.onHomeHidden()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onHomeVisible()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onHomeHidden()
        }
    }

    when (val current = state) {
        HomeCollapseAdState.Hidden -> Unit
        HomeCollapseAdState.Loading -> CollapseAdShimmer(modifier)
        is HomeCollapseAdState.Large -> {
            if (isLandscape()) {
                CollapseAdSmallStrip(ad = current.ad, modifier = modifier)
            } else {
                CollapseAdShimmer(modifier)
            }
        }
        is HomeCollapseAdState.Small -> CollapseAdSmallStrip(ad = current.ad, modifier = modifier)
    }
}

@Composable
private fun isLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp
}

/** The large card floating above the app content at the bottom, with a round close button. */
@Composable
fun HomeCollapseAdOverlay(
    state: HomeCollapseAdState,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ad = (state as? HomeCollapseAdState.Large)?.ad ?: return
    if (isLandscape()) return
    val minimizeLabel = tr("Minimize ad")
    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val cardWidthDp = minOf(screenWidthDp, MAX_CARD_WIDTH_DP)
    val mediaHeightPx = remember(cardWidthDp, context) {
        dp(context, maxOf(120f, cardWidthDp * 9f / 16f))
    }
    val palette = rememberAdPalette()
    val view = remember(ad, mediaHeightPx, palette) {
        createLargeCollapseAdView(context, ad, mediaHeightPx, palette)
    }
    val slide = remember { Animatable(0f) }
    var cardHeight by remember { mutableIntStateOf(0) }
    var collapsing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = MAX_CARD_WIDTH_DP.dp)
                .fillMaxWidth()
                .graphicsLayer { translationY = slide.value }
                .navigationBarsPadding()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .onSizeChanged { cardHeight = it.height },
        ) {
            key(ad, palette) {
                AndroidView(
                    factory = { view },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 12.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !collapsing, role = Role.Button) {
                        if (collapsing) return@clickable
                        collapsing = true
                        scope.launch {
                            slide.animateTo(
                                targetValue = cardHeight.toFloat(),
                                animationSpec = tween(durationMillis = CLOSE_SLIDE_MS),
                            )
                            onCollapse()
                        }
                    }
                    .semantics { contentDescription = minimizeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(24.dp).background(AdCloseCircle, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapseAdShimmer(modifier: Modifier = Modifier) {
    val palette = rememberAdPalette()
    val transition = rememberInfiniteTransition(label = "ad_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SHIMMER_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ad_shimmer_progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(0.5.dp, palette.border),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = MAX_CARD_WIDTH_DP.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).shimmerBlock(progress, palette))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth().height(18.dp).shimmerBlock(progress, palette))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(24.dp).shimmerBlock(progress, palette))
            }
        }
    }
}

private fun Modifier.shimmerBlock(progress: Float, palette: AdPalette): Modifier = drawWithCache {
    val band = size.width * 0.7f
    val x = -band + progress * (size.width + band)
    val brush = Brush.linearGradient(
        colors = listOf(palette.shimmerBase, palette.shimmerHi, palette.shimmerBase),
        start = Offset(x, 0f),
        end = Offset(x + band, 0f),
    )
    onDrawBehind { drawRect(brush) }
}

@Composable
private fun CollapseAdSmallStrip(ad: NativeAd, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val palette = rememberAdPalette()
    val view = remember(ad, palette) { createSmallCollapseAdView(context, ad, palette) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(0.5.dp, palette.border),
        contentAlignment = Alignment.Center,
    ) {
        key(ad, palette) {
            AndroidView(
                factory = { view },
                modifier = Modifier.widthIn(max = MAX_CARD_WIDTH_DP.dp).fillMaxWidth(),
            )
        }
    }
}

private fun createLargeCollapseAdView(
    context: Context,
    ad: NativeAd,
    mediaHeightPx: Int,
    palette: AdPalette,
): NativeAdView {
    val root = NativeAdView(context).apply {
        setBackgroundColor(palette.surface.toArgb())
    }
    val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        minimumHeight = dp(context, 50f)
        setPadding(0, 0, 0, dp(context, 4f))
        setBackgroundColor(palette.surface.toArgb())
    }
    val mediaContent = ad.mediaContent
    val media = if (mediaContent.hasVideoContent || mediaContent.mainImage != null) {
        MediaView(context).apply {
            // Keep FIT_CENTER (no CENTER_CROP), matching m15-dj native_collapse_template.xml.
            imageScaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(palette.mediaBacking.toArgb())
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, mediaHeightPx)
        }
    } else {
        null
    }
    if (media != null) column.addView(media)

    val infoRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            marginStart = dp(context, 16f)
            marginEnd = dp(context, 16f)
            topMargin = dp(context, 8f)
            bottomMargin = dp(context, 8f)
        }
    }
    val icon = createIconView(context, ad, palette)
    infoRow.addView(icon)
    val textColumn = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
            marginStart = dp(context, 8f)
        }
    }
    val headlineRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    headlineRow.addView(createAdBadge(context, palette))
    val headline = createHeadline(context, ad, palette)
    headlineRow.addView(headline)
    textColumn.addView(headlineRow, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    val body = createBody(context, ad, palette)
    textColumn.addView(body, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    infoRow.addView(textColumn)
    column.addView(infoRow)

    val cta = createCta(context, ad, palette)
    column.addView(
        cta,
        LinearLayout.LayoutParams(MATCH_PARENT, dp(context, 44f)).apply {
            marginStart = dp(context, 16f)
            marginEnd = dp(context, 16f)
            bottomMargin = dp(context, 8f)
        },
    )
    root.addView(
        column,
        FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
    )
    root.headlineView = headline
    root.bodyView = body
    root.iconView = icon
    root.callToActionView = cta
    root.registerNativeAd(ad, media)
    return root
}

private fun createSmallCollapseAdView(
    context: Context,
    ad: NativeAd,
    palette: AdPalette,
): NativeAdView {
    val root = NativeAdView(context).apply {
        setBackgroundColor(palette.surface.toArgb())
    }
    val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(context, 50f)
        setPadding(0, dp(context, 4f), 0, dp(context, 4f))
        setBackgroundColor(palette.surface.toArgb())
    }
    val left = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 2f).apply {
            marginStart = dp(context, 16f)
            topMargin = dp(context, 6f)
            bottomMargin = dp(context, 6f)
        }
    }
    val icon = createIconView(context, ad, palette)
    left.addView(icon)
    val textColumn = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
            marginStart = dp(context, 8f)
        }
    }
    val headlineRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    headlineRow.addView(createAdBadge(context, palette))
    val headline = createHeadline(context, ad, palette)
    headlineRow.addView(headline)
    textColumn.addView(headlineRow, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    val body = createBody(context, ad, palette)
    textColumn.addView(body, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    left.addView(textColumn)
    row.addView(left)

    val cta = createCta(context, ad, palette)
    row.addView(
        cta,
        LinearLayout.LayoutParams(0, dp(context, 44f), 1f).apply {
            marginStart = dp(context, 8f)
            marginEnd = dp(context, 8f)
        },
    )
    root.addView(row, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    root.headlineView = headline
    root.bodyView = body
    root.iconView = icon
    root.callToActionView = cta
    root.registerNativeAd(ad, null)
    return root
}

private fun createIconView(context: Context, ad: NativeAd, palette: AdPalette): ImageView = ImageView(context).apply {
    layoutParams = LinearLayout.LayoutParams(dp(context, 48f), dp(context, 48f))
    scaleType = ImageView.ScaleType.CENTER_CROP
    clipToOutline = true
    background = roundedRect(palette.iconBacking.toArgb(), 6f, context)
    val drawable = ad.icon?.drawable
    setImageDrawable(drawable)
    visibility = if (drawable != null) View.VISIBLE else View.GONE
}

@SuppressLint("SetTextI18n")
private fun createAdBadge(context: Context, palette: AdPalette): TextView = TextView(context).apply {
    text = "Ad"
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
    setTextColor(palette.badgeText.toArgb())
    background = roundedRect(palette.badgeBg.toArgb(), 6f, context)
    setPadding(dp(context, 6f), dp(context, 2f), dp(context, 6f), dp(context, 2f))
    layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
        gravity = Gravity.CENTER_VERTICAL
        marginEnd = dp(context, 6f)
    }
}

private fun createHeadline(context: Context, ad: NativeAd, palette: AdPalette): TextView = TextView(context).apply {
    text = ad.headline.orEmpty()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
    typeface = mediumTypeface()
    setTextColor(palette.title.toArgb())
    maxLines = 1
    ellipsize = TextUtils.TruncateAt.END
    layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
}

private fun createBody(context: Context, ad: NativeAd, palette: AdPalette): TextView = TextView(context).apply {
    text = ad.body.orEmpty()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
    typeface = mediumTypeface()
    setTextColor(palette.body.toArgb())
    maxLines = 1
    ellipsize = TextUtils.TruncateAt.END
    visibility = if (ad.body == null) View.GONE else View.VISIBLE
}

private fun createCta(context: Context, ad: NativeAd, palette: AdPalette): TextView = TextView(context).apply {
    text = ad.callToAction.orEmpty()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
    typeface = mediumTypeface()
    isAllCaps = true
    setTextColor(palette.ctaText.toArgb())
    gravity = Gravity.CENTER
    maxLines = 1
    ellipsize = TextUtils.TruncateAt.END
    background = roundedRect(palette.ctaBg.toArgb(), 100f, context)
    setPadding(dp(context, 16f), dp(context, 10f), dp(context, 16f), dp(context, 10f))
    visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE
}

private fun mediumTypeface(): Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

private fun roundedRect(color: Int, radiusDp: Float, context: Context): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(context, radiusDp).toFloat()
        setColor(color)
    }

private fun Color.toArgb(): Int = android.graphics.Color.rgb(
    (red * 255f).toInt(),
    (green * 255f).toInt(),
    (blue * 255f).toInt(),
)

private fun dp(context: Context, value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()
