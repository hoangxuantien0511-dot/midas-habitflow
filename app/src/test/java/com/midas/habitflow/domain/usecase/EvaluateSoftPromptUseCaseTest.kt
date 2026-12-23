package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.testing.FakeCheckInRepository
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class EvaluateSoftPromptUseCaseTest {

    private fun checkIn(habitId: Long, day: Long) = CheckIn(
        id = 0L,
        habitId = habitId,
        localDate = LocalDate.of(2026, 12, 1).plusDays(day),
        checkedInAt = Instant.parse("2026-12-01T10:00:00Z"),
        zoneId = ZoneId.of("UTC"),
        utcOffsetSeconds = 0,
    )

    private class Fixture(
        val useCase: EvaluateSoftPromptUseCase,
        val preferences: FakeUserPreferencesRepository,
        val analytics: RecordingAnalyticsTracker,
    )

    private fun fixture(
        flags: AppFlags = AppFlags(paywallSoftPromptAfterCheckins = 3),
        premium: Boolean = false,
        softPromptShown: Boolean = false,
        checkIns: List<CheckIn> = emptyList(),
    ): Fixture {
        val preferences = FakeUserPreferencesRepository(
            initialOnboardingCompleted = true,
            initialSoftPromptShown = softPromptShown,
        )
        val analytics = RecordingAnalyticsTracker()
        val repo = FakeCheckInRepository()
        if (checkIns.isNotEmpty()) repo.seed(*checkIns.toTypedArray())
        val useCase = EvaluateSoftPromptUseCase(
            featureFlagRepository = FakeFeatureFlagRepository(flags),
            paywallRepository = FakePaywallRepository(initialPremium = premium),
            userPreferencesRepository = preferences,
            checkInRepository = repo,
            analyticsTracker = analytics,
        )
        return Fixture(useCase, preferences, analytics)
    }

    @Test
    fun `disabled threshold zero never triggers`() = runBlocking {
        val f = fixture(
            flags = AppFlags(paywallSoftPromptAfterCheckins = 0),
            checkIns = listOf(checkIn(1, 0), checkIn(1, 1), checkIn(1, 2)),
        )
        assertFalse(f.useCase())
        assertFalse(f.preferences.paywallSoftPromptShown.first())
        assertTrue(f.analytics.events.isEmpty())
    }

    @Test
    fun `does not trigger below threshold`() = runBlocking {
        val f = fixture(checkIns = listOf(checkIn(1, 0), checkIn(1, 1)))
        assertFalse(f.useCase())
        assertFalse(f.preferences.paywallSoftPromptShown.first())
        assertTrue(f.analytics.events.isEmpty())
    }

    @Test
    fun `triggers once when total check-ins reach threshold`() = runBlocking {
        val f = fixture(
            checkIns = listOf(checkIn(1, 0), checkIn(2, 0), checkIn(2, 1)),
        )
        assertTrue(f.useCase())
        assertTrue(f.preferences.paywallSoftPromptShown.first())
        val exposure = f.analytics.eventsNamed("experiment_exposure").single()
        assertEquals("soft_prompt_after_checkins", exposure.params["experiment"])
        assertEquals("3", exposure.params["variant"])
        assertEquals("soft_prompt", exposure.params["placement"])

        assertFalse(f.useCase())
        assertEquals(1, f.analytics.eventsNamed("experiment_exposure").size)
    }

    @Test
    fun `does not trigger for premium or when paywall disabled`() = runBlocking {
        val premium = fixture(
            premium = true,
            checkIns = listOf(checkIn(1, 0), checkIn(1, 1), checkIn(1, 2)),
        )
        assertFalse(premium.useCase())

        val paywallOff = fixture(
            flags = AppFlags(
                paywallEnabled = false,
                paywallSoftPromptAfterCheckins = 3,
            ),
            checkIns = listOf(checkIn(1, 0), checkIn(1, 1), checkIn(1, 2)),
        )
        assertFalse(paywallOff.useCase())
    }

    @Test
    fun `does not trigger twice after prompt was already shown`() = runBlocking {
        val f = fixture(
            softPromptShown = true,
            checkIns = listOf(checkIn(1, 0), checkIn(1, 1), checkIn(1, 2)),
        )
        assertFalse(f.useCase())
        assertTrue(f.analytics.events.isEmpty())
    }
}
