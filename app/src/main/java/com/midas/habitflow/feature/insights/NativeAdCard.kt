package com.midas.habitflow.feature.insights

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac

private const val MEDIA_HEIGHT_DP = 168f
private const val CARD_RADIUS_DP = 28f
private const val CARD_PADDING_DP = 16f
private const val ICON_SIZE_DP = 40f

@Composable
fun NativeAdCard(
    ad: NativeAd,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = NativeCardPalette(
        background = MaterialTheme.colorScheme.surface.toArgb(),
        ink = MaterialTheme.colorScheme.onSurface.toArgb(),
        mutedInk = MaterialTheme.colorScheme.onSurfaceVariant.toArgb(),
        badge = BentoLilac.toArgb(),
        badgeInk = BentoInk.toArgb(),
        ctaBackground = MaterialTheme.colorScheme.onSurface.toArgb(),
        ctaText = MaterialTheme.colorScheme.surface.toArgb(),
    )
    val view = remember(ad) { createNativeAdView(context, ad, palette) }
    DisposableEffect(view, ad) {
        onDispose {
            runCatching { view.destroy() }
            runCatching { ad.destroy() }
        }
    }
    key(ad) {
        AndroidView(
            factory = { view },
            modifier = modifier.fillMaxWidth(),
        )
    }
}

private data class NativeCardPalette(
    val background: Int,
    val ink: Int,
    val mutedInk: Int,
    val badge: Int,
    val badgeInk: Int,
    val ctaBackground: Int,
    val ctaText: Int,
)

private fun createNativeAdView(context: Context, ad: NativeAd, palette: NativeCardPalette): NativeAdView {
    val root = NativeAdView(context).apply {
        clipToOutline = true
        background = roundedRect(palette.background, CARD_RADIUS_DP, context)
    }
    val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val pad = dp(context, CARD_PADDING_DP)
        setPadding(pad, pad, pad, pad)
    }

    val header = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    header.addView(
        TextView(context).apply {
            text = "Ad"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.badgeInk)
            background = roundedRect(palette.badge, 8f, context)
            setPadding(dp(context, 8f), dp(context, 2f), dp(context, 8f), dp(context, 2f))
        }
    )
    val advertiser = ad.advertiser?.takeIf { it.isNotBlank() }?.let { name ->
        TextView(context).apply {
            text = name
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(palette.mutedInk)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(context, 8f), 0, 0, 0)
        }
    }
    if (advertiser != null) header.addView(advertiser)
    content.addView(header)

    val headline = TextView(context).apply {
        text = ad.headline?.takeIf { it.isNotBlank() } ?: "Sponsored"
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(palette.ink)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        setPadding(0, dp(context, 10f), 0, 0)
    }
    content.addView(headline)

    val body = ad.body?.takeIf { it.isNotBlank() }?.let { text ->
        TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(palette.mutedInk)
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(context, 4f), 0, 0)
        }
    }
    if (body != null) content.addView(body)

    val media = ad.mediaContent?.let { mediaContent ->
        if (mediaContent.hasVideoContent || mediaContent.mainImage != null) {
            MediaView(context).apply {
                imageScaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(context, MEDIA_HEIGHT_DP),
                ).apply { topMargin = dp(context, 12f) }
            }.also { content.addView(it) }
        } else {
            null
        }
    }

    val icon = ad.icon?.drawable?.let { drawable ->
        ImageView(context).apply {
            setImageDrawable(drawable)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            background = roundedRect(palette.badge, ICON_SIZE_DP / 2f, context)
            layoutParams = LinearLayout.LayoutParams(dp(context, ICON_SIZE_DP), dp(context, ICON_SIZE_DP))
        }
    }
    val cta = TextView(context).apply {
        text = ad.callToAction?.takeIf { it.isNotBlank() } ?: "Learn more"
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(palette.ctaText)
        gravity = Gravity.CENTER
        background = roundedRect(palette.ctaBackground, 14f, context)
        setPadding(dp(context, 16f), dp(context, 10f), dp(context, 16f), dp(context, 10f))
    }
    val footer = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(context, 12f), 0, 0)
        addView(
            cta,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = if (icon != null) dp(context, 12f) else 0
                weight = 1f
            },
        )
    }
    if (icon != null) footer.addView(icon, 0)
    content.addView(footer)

    root.addView(
        content,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
    )

    root.headlineView = headline
    if (body != null) root.bodyView = body
    root.callToActionView = cta
    if (icon != null) root.iconView = icon
    if (advertiser != null) root.advertiserView = advertiser
    root.registerNativeAd(ad, media)
    return root
}

private fun roundedRect(color: Int, radiusDp: Float, context: Context): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(context, radiusDp).toFloat()
        setColor(color)
    }

private fun dp(context: Context, value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()
