package com.midas.habitflow.domain.usecase

import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class PaywallUseCasesTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val instant: Instant = LocalDateTime.of(2026, 3, 10, 12, 0).atZone(ny).toInstant()

    @Test
    fun `mock purchase activates plan and logs completed event`() = runBlocking {
        val paywall = FakePaywallRepository()
        val time = FakeTimeProvider(instant, ny)
        val analytics = RecordingAnalyticsTracker()
        val useCase = PurchaseMockUseCase(paywall, time, analytics)

        useCase(
            planId = "annual",
            price = "$29.99/year",
            placement = "habit_limit",
            experimentVariant = "control",
        )

        assertTrue(paywall.isPremium())
        assertEquals("annual", paywall.planId.first())
        val event = analytics.eventsNamed("purchase_mock_completed").single()
        assertEquals("annual", event.params["plan_id"])
        assertEquals("$29.99/year", event.params["price"])
        assertEquals("habit_limit", event.params["placement"])
        assertEquals("control", event.params["experiment_variant"])
    }

    @Test
    fun `reset demo clears entitlement and logs event`() = runBlocking {
        val paywall = FakePaywallRepository()
        val analytics = RecordingAnalyticsTracker()
        PurchaseMockUseCase(paywall, FakeTimeProvider(instant, ny), analytics)("weekly", "$4.99/week")
        val reset = ResetDemoUseCase(paywall, analytics)

        reset()

        assertFalse(paywall.isPremium())
        assertNull(paywall.planId.first())
        assertEquals(1, analytics.eventsNamed("demo_reset").size)
    }
}
