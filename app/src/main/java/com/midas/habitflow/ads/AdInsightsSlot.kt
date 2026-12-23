package com.midas.habitflow.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.feature.insights.NativeAdCard

@Composable
fun AdInsightsSlot(modifier: Modifier = Modifier) {
    val viewModel: NativeInsightsViewModel = hiltViewModel(key = "native_insights")
    val state by viewModel.state.collectAsStateWithLifecycle()
    val decided by viewModel.decided.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onResume()
                Lifecycle.Event.ON_PAUSE -> viewModel.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenDisposed()
        }
    }

    when (val current = state) {
        is NativeInsightsState.Ready -> NativeAdCard(ad = current.ad, modifier = modifier)
        NativeInsightsState.Loading -> Unit
        NativeInsightsState.Idle, NativeInsightsState.Failed -> if (decided) {
            AdBannerSlot(placement = BannerPlacement.INSIGHTS)
        }
    }
}
