package com.midas.habitflow.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.core.time.TodaySnapshot
import com.midas.habitflow.data.local.entity.BridgeDayEntity
import com.midas.habitflow.data.local.entity.CheckInEntity
import com.midas.habitflow.data.local.entity.HabitEntity
import com.midas.habitflow.data.local.entity.ZoneObservationEntity
import com.midas.habitflow.data.repository.RoomBridgeRepository
import com.midas.habitflow.data.repository.RoomCheckInRepository
import com.midas.habitflow.data.repository.RoomClockStateRepository
import com.midas.habitflow.data.repository.RoomHabitRepository
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.usecase.ReconcileClockUseCase
import com.midas.habitflow.domain.usecase.ToggleCheckInResult
import com.midas.habitflow.domain.usecase.ToggleCheckInUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class HabitFlowDatabaseTest {
    private lateinit var database: HabitFlowDatabase
    private lateinit var habitRepo: RoomHabitRepository
    private lateinit var checkInRepo: RoomCheckInRepository
    private lateinit var bridgeRepo: RoomBridgeRepository
    private lateinit var clockRepo: RoomClockStateRepository

    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val tokyo: ZoneId = ZoneId.of("Asia/Tokyo")

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, HabitFlowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        habitRepo = RoomHabitRepository(database.habitDao())
        checkInRepo = RoomCheckInRepository(database.checkInDao())
        bridgeRepo = RoomBridgeRepository(database.bridgeDao())
        clockRepo = RoomClockStateRepository(database.zoneObservationDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun TZ20_check_in_persists_and_unique_index_rejects_duplicate() = runBlocking {
        val habitId = habitRepo.insert(
            Habit(
                id = 0L,
                name = "Read",
                createdAt = 1_000L,
                createdLocalDate = LocalDate.of(2026, 3, 1),
            )
        )
        val entity = CheckInEntity(
            habitId = habitId,
            localDate = "2026-03-10",
            checkedInAt = 2_000L,
            zoneId = "America/New_York",
            utcOffsetSeconds = -14_400,
        )

        val firstId = database.checkInDao().insert(entity)
        val duplicateId = database.checkInDao().insert(entity.copy(checkedInAt = 3_000L))

        assertTrue(firstId > 0L)
        assertEquals(-1L, duplicateId)
        assertEquals(setOf(LocalDate.of(2026, 3, 10)), checkInRepo.getDatesForHabit(habitId))
        assertEquals(1, checkInRepo.observeAll().first().size)
        val stored = checkInRepo.getForDate(habitId, LocalDate.of(2026, 3, 10))
        assertNotNull(stored)
        assertEquals(ny, stored!!.zoneId)
        assertEquals(Instant.ofEpochMilli(2_000L), stored.checkedInAt)
    }

    @Test
    fun deleting_habit_cascades_check_ins() = runBlocking {
        val habitA = habitRepo.insert(Habit(id = 0L, name = "A", createdAt = 0L, createdLocalDate = LocalDate.of(2026, 3, 1)))
        val habitB = habitRepo.insert(Habit(id = 0L, name = "B", createdAt = 0L, createdLocalDate = LocalDate.of(2026, 3, 1)))
        checkInRepo.insert(com.midas.habitflow.domain.model.CheckIn(0L, habitA, LocalDate.of(2026, 3, 10), Instant.EPOCH, ny, 0))
        checkInRepo.insert(com.midas.habitflow.domain.model.CheckIn(0L, habitB, LocalDate.of(2026, 3, 10), Instant.EPOCH, ny, 0))

        habitRepo.delete(habitA)

        assertTrue(checkInRepo.getDatesForHabit(habitA).isEmpty())
        assertEquals(setOf(LocalDate.of(2026, 3, 10)), checkInRepo.getDatesForHabit(habitB))
    }

    @Test
    fun bridge_unique_index_blocks_duplicate_day_and_reason() = runBlocking {
        val first = database.bridgeDao().insert(
            BridgeDayEntity(localDate = "2026-03-11", reason = "travel_skip", createdAt = 10L)
        )
        val duplicate = database.bridgeDao().insert(
            BridgeDayEntity(localDate = "2026-03-11", reason = "travel_skip", createdAt = 20L)
        )

        assertTrue(first > 0L)
        assertEquals(-1L, duplicate)
        assertEquals(setOf(LocalDate.of(2026, 3, 11)), bridgeRepo.getDates())
        assertEquals(1, bridgeRepo.observeAll().first().size)
        assertFalse(bridgeRepo.insertIfAbsent(LocalDate.of(2026, 3, 11), "travel_skip", Instant.EPOCH))
        assertTrue(bridgeRepo.insertIfAbsent(LocalDate.of(2026, 3, 11), "other_reason", Instant.EPOCH))
    }

    @Test
    fun zone_observation_is_singleton_and_replaced() = runBlocking {
        database.zoneObservationDao().upsert(
            ZoneObservationEntity(observedAt = 1_000L, observedLocalDate = "2026-03-10", observedZoneId = "America/New_York")
        )
        database.zoneObservationDao().upsert(
            ZoneObservationEntity(observedAt = 2_000L, observedLocalDate = "2026-03-12", observedZoneId = "Asia/Tokyo")
        )

        val stored = clockRepo.getObservation()
        assertNotNull(stored)
        assertEquals(Instant.ofEpochMilli(2_000L), stored!!.observedAt)
        assertEquals(LocalDate.of(2026, 3, 12), stored.observedLocalDate)
        assertEquals(tokyo, stored.observedZoneId)
    }

    @Test
    fun TZ06_TZ07_TZ08_room_repository_with_use_cases() = runBlocking {
        val time = TestTimeProvider(localInstant(2026, 3, 10, 22, 0, ny), ny)
        val analytics = NoopAnalyticsTracker()
        val reconcile = ReconcileClockUseCase(clockRepo, bridgeRepo, time, analytics)
        val toggle = ToggleCheckInUseCase(checkInRepo, bridgeRepo, reconcile, time, analytics)
        val habitId = habitRepo.insert(
            Habit(id = 0L, name = "Read", createdAt = 0L, createdLocalDate = LocalDate.of(2026, 3, 1))
        )

        val first = toggle.checkIn(habitId) as ToggleCheckInResult.Success
        assertTrue(first.checkedIn)
        assertEquals(LocalDate.of(2026, 3, 10), first.localDate)
        assertEquals(1, first.streak.current)

        val duplicate = toggle.checkIn(habitId) as ToggleCheckInResult.Success
        assertFalse(duplicate.changed)
        assertEquals(1, checkInRepo.getDatesForHabit(habitId).size)

        val undone = toggle.toggle(habitId) as ToggleCheckInResult.Success
        assertFalse(undone.checkedIn)
        assertTrue(undone.changed)
        assertTrue(checkInRepo.getDatesForHabit(habitId).isEmpty())

        toggle.checkIn(habitId)
        time.set(localInstant(2026, 3, 12, 10, 0, tokyo), tokyo)
        val afterFlight = toggle.checkIn(habitId) as ToggleCheckInResult.Success

        assertEquals(LocalDate.of(2026, 3, 12), afterFlight.localDate)
        assertEquals(2, afterFlight.streak.current)
        assertEquals(2, afterFlight.streak.best)
        assertEquals(listOf(LocalDate.of(2026, 3, 11)), afterFlight.reconcile.bridgesToCreate)
        assertEquals(
            setOf(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12)),
            checkInRepo.getDatesForHabit(habitId),
        )
        assertEquals(setOf(LocalDate.of(2026, 3, 11)), bridgeRepo.getDates())
    }

    private fun localInstant(y: Int, mo: Int, d: Int, h: Int, mi: Int, zone: ZoneId): Instant =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant()

    private class TestTimeProvider(
        initialInstant: Instant,
        initialZone: ZoneId,
    ) : TimeProvider {
        private var instant = initialInstant
        private var zone = initialZone
        private val snapshots = MutableStateFlow(
            TodaySnapshot(instant, zone, instant.atZone(zone).toLocalDate())
        )

        override fun now(): Instant = instant
        override fun currentZone(): ZoneId = zone
        override fun observeToday(): Flow<TodaySnapshot> = snapshots
        fun set(newInstant: Instant, newZone: ZoneId) {
            instant = newInstant
            zone = newZone
            snapshots.value = TodaySnapshot(instant, zone, instant.atZone(zone).toLocalDate())
        }
    }

    private class NoopAnalyticsTracker : AnalyticsTracker {
        override fun track(event: AnalyticsEvent) = Unit
        override fun setUserProperty(name: String, value: String) = Unit
    }
}
