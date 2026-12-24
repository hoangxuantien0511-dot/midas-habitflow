package com.midas.habitflow.feature.home

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.ads.RewardedAdCoordinator
import com.midas.habitflow.ads.RewardedAdOutcome
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.HabitWithProgress
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.RewardSlotRepository
import com.midas.habitflow.domain.usecase.ArchiveHabitUseCase
import com.midas.habitflow.domain.usecase.CreateHabitError
import com.midas.habitflow.domain.usecase.CreateHabitResult
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import com.midas.habitflow.domain.usecase.DeleteHabitUseCase
import com.midas.habitflow.domain.usecase.EvaluateSoftPromptUseCase
import com.midas.habitflow.domain.usecase.ObserveTodayHabitsUseCase
import com.midas.habitflow.domain.usecase.ToggleCheckInResult
import com.midas.habitflow.domain.usecase.ToggleCheckInUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class PendingHabitDraft(
    val name: String,
    val source: String,
    val isCustom: Boolean,
    val iconKey: String? = null,
    val colorKey: String? = null,
)

private data class HomeOverlay(
    val createOpen: Boolean = false,
    val createError: CreateHabitError? = null,
    val paywallPlacement: String? = null,
    val message: String? = null,
    val pendingHabit: PendingHabitDraft? = null,
    val rewardLoading: Boolean = false,
    val limitMessage: String? = null,
)

data class HomeUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val habits: List<HabitWithProgress> = emptyList(),
    val premium: Boolean = false,
    val paywallEnabled: Boolean = true,
    val freeHabitLimit: Int = 3,
    val createOpen: Boolean = false,
    val createError: CreateHabitError? = null,
    val paywallPlacement: String? = null,
    val message: String? = null,
    val limitDialogVisible: Boolean = false,
    val rewardLoading: Boolean = false,
    val limitMessage: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeTodayHabitsUseCase: ObserveTodayHabitsUseCase,
    private val createHabitUseCase: CreateHabitUseCase,
    private val toggleCheckInUseCase: ToggleCheckInUseCase,
    private val archiveHabitUseCase: ArchiveHabitUseCase,
    private val deleteHabitUseCase: DeleteHabitUseCase,
    private val evaluateSoftPromptUseCase: EvaluateSoftPromptUseCase,
    private val paywallRepository: PaywallRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val timeProvider: TimeProvider,
    private val rewardedAdCoordinator: RewardedAdCoordinator,
    private val rewardSlotRepository: RewardSlotRepository,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {
    private val overlay = MutableStateFlow(HomeOverlay())

    val uiState: StateFlow<HomeUiState> = combine(
        observeTodayHabitsUseCase(),
        timeProvider.observeToday(),
        paywallRepository.premium,
        featureFlagRepository.flags,
        overlay,
    ) { habits, snapshot, premium, flags, local ->
        HomeUiState(
            loading = false,
            today = snapshot.today,
            habits = habits,
            premium = premium,
            paywallEnabled = flags.paywallEnabled,
            freeHabitLimit = flags.freeHabitLimit.toInt(),
            createOpen = local.createOpen,
            createError = local.createError,
            paywallPlacement = local.paywallPlacement,
            message = local.message,
            limitDialogVisible = local.pendingHabit != null,
            rewardLoading = local.rewardLoading,
            limitMessage = local.limitMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(today = timeProvider.today()),
    )

    fun openCreateDialog() {
        overlay.update { it.copy(createOpen = true, createError = null) }
    }

    fun closeCreateDialog() {
        overlay.update { it.copy(createOpen = false, createError = null) }
    }

    fun createHabit(
        name: String,
        source: String,
        isCustom: Boolean,
        iconKey: String? = null,
        colorKey: String? = null,
    ) {
        viewModelScope.launch {
            when (val result = createHabitUseCase(name, source, isCustom, iconKey, colorKey)) {
                is CreateHabitResult.Success -> overlay.update {
                    it.copy(createOpen = false, createError = null)
                }
                is CreateHabitResult.Failure -> {
                    if (result.reason == CreateHabitError.FREE_LIMIT) {
                        val rewardOfferAvailable = offerRewardedSlot()
                        if (rewardOfferAvailable) {
                            overlay.update {
                                it.copy(
                                    createOpen = false,
                                    createError = null,
                                    pendingHabit = PendingHabitDraft(name, source, isCustom, iconKey, colorKey),
                                    rewardLoading = false,
                                    limitMessage = null,
                                )
                            }
                        } else {
                            overlay.update {
                                it.copy(createOpen = false, createError = null, paywallPlacement = "habit_limit")
                            }
                        }
                    } else {
                        overlay.update { it.copy(createError = result.reason) }
                    }
                }
            }
        }
    }

    fun confirmWatchRewarded(activity: Activity) {
        confirmWatchRewardedWith { rewardedAdCoordinator.show(activity) }
    }

    internal fun confirmWatchRewardedWith(showAd: suspend () -> RewardedAdOutcome) {
        val pending = overlay.value.pendingHabit ?: return
        if (overlay.value.rewardLoading) return
        overlay.update { it.copy(rewardLoading = true, limitMessage = null) }
        viewModelScope.launch {
            when (val outcome = showAd()) {
                RewardedAdOutcome.Rewarded -> {
                    val today = timeProvider.today()
                    val before = runCatching { rewardSlotRepository.bonusSlotsFor(today) }.getOrDefault(0)
                    runCatching { rewardSlotRepository.grantBonusSlot(today) }
                    val after = runCatching { rewardSlotRepository.bonusSlotsFor(today) }.getOrDefault(before)
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "reward_granted",
                            params = mapOf(
                                "placement" to RewardedAdCoordinator.PLACEMENT,
                                "source" to pending.source,
                                "bonus_slots" to after,
                                "granted" to (after > before),
                            ),
                        )
                    )
                    when (
                        val result = createHabitUseCase(
                            pending.name,
                            pending.source,
                            pending.isCustom,
                            pending.iconKey,
                            pending.colorKey,
                        )
                    ) {
                        is CreateHabitResult.Success -> overlay.update {
                            it.copy(
                                pendingHabit = null,
                                rewardLoading = false,
                                limitMessage = null,
                                message = "Bonus slot unlocked — ${result.habit.name} added!",
                            )
                        }
                        is CreateHabitResult.Failure -> overlay.update {
                            if (result.reason == CreateHabitError.FREE_LIMIT) {
                                it.copy(
                                    pendingHabit = null,
                                    rewardLoading = false,
                                    limitMessage = null,
                                    paywallPlacement = "habit_limit",
                                )
                            } else {
                                it.copy(
                                    pendingHabit = null,
                                    rewardLoading = false,
                                    limitMessage = null,
                                    message = "Couldn't add that habit. Try again.",
                                )
                            }
                        }
                    }
                }
                RewardedAdOutcome.Dismissed -> overlay.update {
                    it.copy(
                        rewardLoading = false,
                        limitMessage = "Watch the full video to unlock today's bonus slot.",
                    )
                }
                is RewardedAdOutcome.Unavailable -> overlay.update {
                    it.copy(
                        rewardLoading = false,
                        limitMessage = "No video available right now. Try again or go Pro.",
                    )
                }
            }
        }
    }

    fun openPaywallFromLimit() {
        overlay.update {
            it.copy(pendingHabit = null, rewardLoading = false, limitMessage = null, paywallPlacement = "habit_limit")
        }
    }

    fun dismissLimitDialog() {
        overlay.update { it.copy(pendingHabit = null, rewardLoading = false, limitMessage = null) }
    }

    fun consumePaywallPlacement() {
        overlay.update { it.copy(paywallPlacement = null) }
    }

    fun toggle(habitId: Long) {
        viewModelScope.launch {
            when (val result = toggleCheckInUseCase.toggle(habitId)) {
                is ToggleCheckInResult.Success -> {
                    if (result.checkedIn && result.changed && evaluateSoftPromptUseCase()) {
                        overlay.update { it.copy(paywallPlacement = "soft_prompt") }
                    }
                }
                is ToggleCheckInResult.Failure -> overlay.update {
                    it.copy(message = "Couldn't save your check-in. Try again.")
                }
            }
        }
    }

    fun archive(habitId: Long) {
        viewModelScope.launch {
            runCatching { archiveHabitUseCase(habitId) }
                .onSuccess { overlay.update { it.copy(message = "Habit archived") } }
                .onFailure { overlay.update { it.copy(message = "Couldn't archive this habit. Try again.") } }
        }
    }

    fun delete(habitId: Long) {
        viewModelScope.launch {
            runCatching { deleteHabitUseCase(habitId) }
                .onSuccess { overlay.update { it.copy(message = "Habit deleted") } }
                .onFailure { overlay.update { it.copy(message = "Couldn't delete this habit. Try again.") } }
        }
    }

    fun clearMessage() {
        overlay.update { it.copy(message = null) }
    }

    private suspend fun offerRewardedSlot(): Boolean {
        val flags = featureFlagRepository.flags.first()
        if (!flags.paywallEnabled || !flags.adsEnabled || !flags.rewardedEnabled) return false
        if (paywallRepository.isPremium()) return false
        val today = timeProvider.today()
        val usedBonusSlots = runCatching { rewardSlotRepository.bonusSlotsFor(today) }.getOrDefault(0)
        return usedBonusSlots < RewardSlotRepository.MAX_BONUS_SLOTS_PER_DAY
    }
}
