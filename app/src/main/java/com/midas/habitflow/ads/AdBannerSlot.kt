package com.midas.habitflow.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.findActivity

private const val MAX_CONTENT_WIDTH_DP = 620
private const val CONTENT_HORIZONTAL_PADDING_DP = 40

@Composable
fun AdBannerSlot(
    placement: BannerPlacement,
    modifier: Modifier = Modifier,
) {
    val viewModel: BannerAdViewModel = hiltViewModel(key = "banner_${placement.id}")
    val adView by viewModel.adView.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val widthDp = (minOf(configuration.screenWidthDp, MAX_CONTENT_WIDTH_DP) - CONTENT_HORIZONTAL_PADDING_DP)
        .coerceAtLeast(BannerAdViewModel.MIN_WIDTH_DP)

    LaunchedEffect(placement, widthDp) { viewModel.configure(placement, widthDp) }

    DisposableEffect(lifecycleOwner, context) {
        val activity = context.findActivity()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onResume(activity)
                Lifecycle.Event.ON_PAUSE -> viewModel.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onResume(activity)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenDisposed()
        }
    }

    adView?.let { view ->
        key(view) {
            AndroidView(
                factory = { view },
                modifier = modifier.fillMaxWidth(),
            )
        }
    }
}
