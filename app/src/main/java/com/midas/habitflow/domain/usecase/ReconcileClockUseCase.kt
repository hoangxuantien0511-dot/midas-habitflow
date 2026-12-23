package com.midas.habitflow.domain.usecase

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.ClockStateRepository
import com.midas.habitflow.domain.streak.ReconcileResult
import com.midas.habitflow.domain.streak.TravelReconciler
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReconcileClockUseCase @Inject constructor(
    private val clockStateRepository: ClockStateRepository,
    private val bridgeRepository: BridgeRepository,
    private val timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(
        now: Instant = timeProvider.now(),
        zone: ZoneId = timeProvider.currentZone(),
    ): ReconcileResult = mutex.withLock {
        val previous = clockStateRepository.getObservation()
        val result = TravelReconciler.reconcile(previous, now, zone)
        val created = result.bridgesToCreate.filter { date ->
            bridgeRepository.insertIfAbsent(date, TravelReconciler.REASON_TRAVEL_SKIP, now)
        }
        clockStateRepository.saveObservation(result.observation)

        if (previous != null && result.timezoneChanged) {
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "timezone_changed",
                    params = mapOf(
                        "from_zone" to previous.observedZoneId.id,
                        "to_zone" to zone.id,
                    ),
                )
            )
        }
        if (previous != null && created.isNotEmpty()) {
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "travel_bridge_created",
                    params = mapOf(
                        "days" to created.size,
                        "from_zone" to previous.observedZoneId.id,
                        "to_zone" to zone.id,
                    ),
                )
            )
        }
        result
    }
}
