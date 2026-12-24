package com.midas.habitflow.feature.paywall

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.usecase.PurchaseMockUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class PaywallLocal(
    val selectedPlan: String? = null,
    val processing: Boolean = false,
    val finished: Boolean = false,
    val purchaseCompleted: Boolean = false,
    val message: String? = null,
)

data class PaywallUiState(
    val placement: String = "settings",
    val premium: Boolean = false,
    val selectedPlan: String = "annual",
    val annualPrice: String = "$29.99/year",
    val weeklyPrice: String = "$4.99/week",
    val experimentVariant: String = "control",
    val processing: Boolean = false,
    val finished: Boolean = false,
    val purchaseCompleted: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val purchaseMockUseCase: PurchaseMockUseCase,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {
    private val placement: String = savedStateHandle.get<String>("placement") ?: "settings"
    private val local = MutableStateFlow(PaywallLocal())
    private var currentFlags: AppFlags = AppFlags.defaults
    private var purchaseJob: Job? = null

    val uiState: StateFlow<PaywallUiState> = combine(
        featureFlagRepository.flags,
        paywallRepository.premium,
        local,
    ) { flags, premium, state ->
        currentFlags = flags
        PaywallUiState(
            placement = placement,
            premium = premium,
            selectedPlan = state.selectedPlan ?: defaultPlanFor(flags),
            annualPrice = flags.paywallAnnualPrice,
            weeklyPrice = flags.paywallWeeklyPrice,
            experimentVariant = flags.paywallExperimentVariant,
            processing = state.processing,
            finished = state.finished,
            purchaseCompleted = state.purchaseCompleted,
            message = state.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PaywallUiState(placement = placement),
    )

    init {
        viewModelScope.launch {
            val flags = featureFlagRepository.flags.first()
            currentFlags = flags
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "paywall_viewed",
                    params = mapOf(
                        "placement" to placement,
                        "experiment_variant" to flags.paywallExperimentVariant,
                    ),
                )
            )
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "experiment_exposure",
                    params = mapOf(
                        "experiment" to "paywall_plans",
                        "variant" to flags.paywallExperimentVariant,
                        "placement" to placement,
                    ),
                )
            )
        }
    }

    fun selectPlan(planId: String) {
        local.update { it.copy(selectedPlan = planId, message = null) }
        analyticsTracker.track(
            AnalyticsEvent(
                name = "paywall_plan_selected",
                params = mapOf(
                    "plan_id" to planId,
                    "experiment_variant" to currentFlags.paywallExperimentVariant,
                ),
            )
        )
    }

    fun purchase() {
        val state = uiState.value
        if (state.processing || state.premium) return
        val planId = state.selectedPlan
        val price = priceFor(planId)
        val variant = currentFlags.paywallExperimentVariant
        analyticsTracker.track(
            AnalyticsEvent(
                name = "purchase_mock_started",
                params = mapOf(
                    "plan_id" to planId,
                    "price" to price,
                    "experiment_variant" to variant,
                    "placement" to placement,
                ),
            )
        )
        purchaseJob = viewModelScope.launch {
            local.update { it.copy(processing = true, message = null) }
            delay(350)
            purchaseMockUseCase(planId, price, placement, variant)
            local.update { it.copy(processing = false, finished = true, purchaseCompleted = true) }
            purchaseJob = null
        }
    }

    fun restore() {
        val alreadyPremium = uiState.value.premium
        local.update {
            it.copy(
                message = if (alreadyPremium) {
                    "HabitFlow Pro demo is already active on this device."
                } else {
                    "No previous demo purchase found on this device."
                }
            )
        }
    }

    fun dismiss(dismissMethod: String = "close") {
        val state = uiState.value
        if (state.processing) {
            purchaseJob?.cancel()
            purchaseJob = null
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "purchase_mock_cancelled",
                    params = mapOf("plan_id" to state.selectedPlan, "placement" to placement),
                )
            )
            local.update { it.copy(processing = false) }
        }
        analyticsTracker.track(
            AnalyticsEvent(
                name = "paywall_dismissed",
                params = mapOf("placement" to placement, "dismiss_method" to dismissMethod),
            )
        )
        local.update { it.copy(finished = true) }
    }

    private fun defaultPlanFor(flags: AppFlags): String =
        if (flags.paywallExperimentVariant == "weekly_first") "weekly"
        else flags.paywallDefaultPlan.ifBlank { "annual" }

    private fun priceFor(planId: String): String =
        if (planId == "weekly") currentFlags.paywallWeeklyPrice else currentFlags.paywallAnnualPrice
}
