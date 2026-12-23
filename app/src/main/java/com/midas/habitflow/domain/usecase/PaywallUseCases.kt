package com.midas.habitflow.domain.usecase

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.PaywallRepository
import javax.inject.Inject

class PurchaseMockUseCase @Inject constructor(
    private val paywallRepository: PaywallRepository,
    private val timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
) {
    suspend operator fun invoke(
        planId: String,
        price: String = "",
        placement: String = "settings",
        experimentVariant: String = "control",
    ) {
        paywallRepository.activateMock(planId, timeProvider.now())
        analyticsTracker.track(
            AnalyticsEvent(
                name = "purchase_mock_completed",
                params = mapOf(
                    "plan_id" to planId,
                    "price" to price,
                    "experiment_variant" to experimentVariant,
                    "placement" to placement,
                ),
            )
        )
    }
}

class ResetDemoUseCase @Inject constructor(
    private val paywallRepository: PaywallRepository,
    private val analyticsTracker: AnalyticsTracker,
) {
    suspend operator fun invoke() {
        paywallRepository.reset()
        analyticsTracker.track(AnalyticsEvent("demo_reset"))
    }
}
