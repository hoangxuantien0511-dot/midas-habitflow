package com.midas.habitflow

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.midas.habitflow.ads.AdConsentGate
import com.midas.habitflow.ads.InAppInterstitialCoordinator
import com.midas.habitflow.ads.LaunchAdCoordinator
import com.midas.habitflow.core.designsystem.HabitFlowTheme
import com.midas.habitflow.data.prefs.DebugAdOverrides
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.navigation.HabitFlowRoot
import com.midas.habitflow.reminder.ReminderNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var launchAdCoordinator: LaunchAdCoordinator

    @Inject
    lateinit var inAppInterstitialCoordinator: InAppInterstitialCoordinator

    @Inject
    lateinit var adConsentGate: AdConsentGate

    @Inject
    lateinit var debugAdOverrides: DebugAdOverrides

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    private val pendingHabitId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleOpenHabitIntent(intent)
        enableEdgeToEdge()
        setContent {
            val openHabitId by pendingHabitId.collectAsStateWithLifecycle()
            HabitFlowTheme {
                HabitFlowRoot(
                    openHabitId = openHabitId,
                    onOpenHabitConsumed = { pendingHabitId.value = null },
                )
            }
        }
        adConsentGate.ensureStarted(this)
        lifecycleScope.launch {
            runCatching { reminderScheduler.rescheduleAll() }
            if (BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_DISABLE_ADS, false)) {
                debugAdOverrides.setAdsEnabled(false)
            }
            launchAdCoordinator.triggerOnce(this@MainActivity, this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenHabitIntent(intent)
    }

    private fun handleOpenHabitIntent(intent: Intent?) {
        if (intent?.action != ReminderNotifier.ACTION_OPEN_HABIT) return
        val habitId = intent.getLongExtra(ReminderNotifier.EXTRA_HABIT_ID, -1L)
        if (habitId > 0L) {
            pendingHabitId.value = habitId
        }
        intent.removeExtra(ReminderNotifier.EXTRA_HABIT_ID)
    }

    override fun onResume() {
        super.onResume()
        if (launchAdCoordinator.isLaunchGateDone) {
            inAppInterstitialCoordinator.preload(lifecycleScope)
        }
    }

    companion object {
        // Debug-only hook so instrumented UI tests stay deterministic when an ad would cover the screen.
        const val EXTRA_DISABLE_ADS = "com.midas.habitflow.extra.DISABLE_ADS"
    }
}
