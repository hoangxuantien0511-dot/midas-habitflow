package com.midas.habitflow.data.firebase

import com.midas.habitflow.data.prefs.DebugAdOverrides
import com.midas.habitflow.data.prefs.DebugOverrideState
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class DebugOverriddenFeatureFlagRepository(
    private val delegate: FeatureFlagRepository,
    private val overrides: DebugAdOverrides,
) : FeatureFlagRepository {
    override val flags: Flow<AppFlags> = combine(delegate.flags, overrides.overrides) { flags, state ->
        applyOverrides(flags, state)
    }

    override suspend fun initialize() = delegate.initialize()

    override suspend fun refresh(): Result<Unit> = delegate.refresh()

    companion object {
        fun applyOverrides(flags: AppFlags, overrides: DebugOverrideState): AppFlags = flags.copy(
            adsEnabled = overrides.adsEnabled ?: flags.adsEnabled,
            interstitialOpenEnabled = overrides.interstitialOpenEnabled ?: flags.interstitialOpenEnabled,
            interstitialInAppEnabled = overrides.interstitialInAppEnabled ?: flags.interstitialInAppEnabled,
            appOpenEnabled = overrides.appOpenEnabled ?: flags.appOpenEnabled,
            rewardedEnabled = overrides.rewardedEnabled ?: flags.rewardedEnabled,
            nativeHomeEnabled = overrides.nativeHomeEnabled ?: flags.nativeHomeEnabled,
            nativeLanguage1Enabled = overrides.nativeLanguage1Enabled ?: flags.nativeLanguage1Enabled,
            nativeLanguage2Enabled = overrides.nativeLanguage2Enabled ?: flags.nativeLanguage2Enabled,
            nativeOnboardingFullEnabled = overrides.nativeOnboardingFullEnabled ?: flags.nativeOnboardingFullEnabled,
            bannerHabitDetailEnabled = overrides.bannerHabitDetailEnabled ?: flags.bannerHabitDetailEnabled,
        )
    }
}
