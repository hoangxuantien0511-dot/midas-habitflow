package com.midas.habitflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.midas.habitflow.ads.AdConsentGate
import com.midas.habitflow.ads.LaunchAdCoordinator
import com.midas.habitflow.core.designsystem.HabitFlowTheme
import com.midas.habitflow.data.prefs.DebugAdOverrides
import com.midas.habitflow.navigation.HabitFlowRoot
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var launchAdCoordinator: LaunchAdCoordinator

    @Inject
    lateinit var adConsentGate: AdConsentGate

    @Inject
    lateinit var debugAdOverrides: DebugAdOverrides

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HabitFlowTheme {
                HabitFlowRoot()
            }
        }
        adConsentGate.ensureStarted(this)
        lifecycleScope.launch {
            if (BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_DISABLE_ADS, false)) {
                debugAdOverrides.setAdsEnabled(false)
            }
            launchAdCoordinator.triggerOnce(this@MainActivity, this)
        }
    }

    companion object {
        // Debug-only hook so instrumented UI tests stay deterministic when an ad would cover the screen.
        const val EXTRA_DISABLE_ADS = "com.midas.habitflow.extra.DISABLE_ADS"
    }
}
