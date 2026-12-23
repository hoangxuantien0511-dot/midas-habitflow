package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.ZoneObservation
import com.midas.habitflow.testing.FakeBridgeRepository
import com.midas.habitflow.testing.FakeClockStateRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReconcileClockUseCaseTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val tokyo: ZoneId = ZoneId.of("Asia/Tokyo")

    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int, zone: ZoneId) =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant()

    @Test
    fun `first run stores observation without bridges or analytics`() = runBlocking {
        val now = at(2026, 3, 10, 22, 0, ny)
        val time = FakeTimeProvider(now, ny)
        val clock = FakeClockStateRepository()
        val bridges = FakeBridgeRepository()
        val analytics = RecordingAnalyticsTracker()
        val useCase = ReconcileClockUseCase(clock, bridges, time, analytics)

        val result = useCase()

        assertTrue(result.bridgesToCreate.isEmpty())
        assertTrue(bridges.all().isEmpty())
        assertNotNull(clock.observation)
        assertEquals(LocalDate.of(2026, 3, 10), clock.observation!!.observedLocalDate)
        assertEquals(ny, clock.observation!!.observedZoneId)
        assertTrue(analytics.events.isEmpty())
    }

    @Test
    fun `TZ-08 eastbound travel creates bridge and logs travel analytics`() = runBlocking {
        val previousAt = at(2026, 3, 10, 22, 0, ny)
        val clock = FakeClockStateRepository(ZoneObservation(previousAt, LocalDate.of(2026, 3, 10), ny))
        val bridges = FakeBridgeRepository()
        val analytics = RecordingAnalyticsTracker()
        val now = at(2026, 3, 12, 10, 0, tokyo)
        val time = FakeTimeProvider(now, tokyo)
        val useCase = ReconcileClockUseCase(clock, bridges, time, analytics)

        val result = useCase()

        assertEquals(listOf(LocalDate.of(2026, 3, 11)), result.bridgesToCreate)
        assertEquals(setOf(LocalDate.of(2026, 3, 11)), bridges.getDates())
        assertEquals(LocalDate.of(2026, 3, 12), clock.observation!!.observedLocalDate)
        assertEquals(tokyo, clock.observation!!.observedZoneId)

        val timezoneEvent = analytics.eventsNamed("timezone_changed").single()
        assertEquals("America/New_York", timezoneEvent.params["from_zone"])
        assertEquals("Asia/Tokyo", timezoneEvent.params["to_zone"])

        val bridgeEvent = analytics.eventsNamed("travel_bridge_created").single()
        assertEquals(1, bridgeEvent.params["days"])
        assertEquals("America/New_York", bridgeEvent.params["from_zone"])
        assertEquals("Asia/Tokyo", bridgeEvent.params["to_zone"])
    }

    @Test
    fun `repeated reconcile is idempotent and does not duplicate bridge or events`() = runBlocking {
        val previousAt = at(2026, 3, 10, 22, 0, ny)
        val clock = FakeClockStateRepository(ZoneObservation(previousAt, LocalDate.of(2026, 3, 10), ny))
        val bridges = FakeBridgeRepository()
        val analytics = RecordingAnalyticsTracker()
        val now = at(2026, 3, 12, 10, 0, tokyo)
        val time = FakeTimeProvider(now, tokyo)
        val useCase = ReconcileClockUseCase(clock, bridges, time, analytics)

        useCase()
        val second = useCase()

        assertTrue(second.bridgesToCreate.isEmpty())
        assertEquals(1, bridges.all().size)
        assertEquals(1, analytics.eventsNamed("timezone_changed").size)
        assertEquals(1, analytics.eventsNamed("travel_bridge_created").size)
    }

    @Test
    fun `existing bridge is not inserted twice or logged again`() = runBlocking {
        val previousAt = at(2026, 3, 10, 22, 0, ny)
        val clock = FakeClockStateRepository(ZoneObservation(previousAt, LocalDate.of(2026, 3, 10), ny))
        val bridges = FakeBridgeRepository().apply { seed(LocalDate.of(2026, 3, 11)) }
        val analytics = RecordingAnalyticsTracker()
        val now = at(2026, 3, 12, 10, 0, tokyo)
        val time = FakeTimeProvider(now, tokyo)
        val useCase = ReconcileClockUseCase(clock, bridges, time, analytics)

        val result = useCase()

        assertEquals(listOf(LocalDate.of(2026, 3, 11)), result.bridgesToCreate)
        assertEquals(1, bridges.all().size)
        assertTrue(analytics.eventsNamed("travel_bridge_created").isEmpty())
        assertEquals(1, analytics.eventsNamed("timezone_changed").size)
    }

    @Test
    fun `TZ-16 westward travel creates no bridge`() = runBlocking {
        val previousAt = at(2026, 3, 12, 8, 0, tokyo)
        val clock = FakeClockStateRepository(ZoneObservation(previousAt, LocalDate.of(2026, 3, 12), tokyo))
        val bridges = FakeBridgeRepository()
        val analytics = RecordingAnalyticsTracker()
        val now = at(2026, 3, 11, 19, 0, ny)
        val time = FakeTimeProvider(now, ny)
        val useCase = ReconcileClockUseCase(clock, bridges, time, analytics)

        val result = useCase()

        assertTrue(result.shiftDays < 0)
        assertTrue(result.bridgesToCreate.isEmpty())
        assertTrue(bridges.all().isEmpty())
        assertTrue(analytics.eventsNamed("travel_bridge_created").isEmpty())
        assertEquals(1, analytics.eventsNamed("timezone_changed").size)
        assertEquals(LocalDate.of(2026, 3, 11), clock.observation!!.observedLocalDate)
        assertEquals(ny, clock.observation!!.observedZoneId)
    }

    @Test
    fun `no analytics when observation is absent even if bridges list empty`() = runBlocking {
        val now = at(2026, 3, 10, 22, 0, ny)
        val time = FakeTimeProvider(now, ny)
        val clock = FakeClockStateRepository()
        val analytics = RecordingAnalyticsTracker()
        val useCase = ReconcileClockUseCase(clock, FakeBridgeRepository(), time, analytics)

        useCase()

        assertNull(analytics.events.firstOrNull())
        assertFalse(analytics.events.any { it.name == "timezone_changed" })
    }
}
