package com.midas.habitflow.testing

import android.app.Activity
import com.midas.habitflow.ads.AdConsentGate
import com.midas.habitflow.ads.AdConsentStatus
import com.midas.habitflow.ads.AdLoadResult
import com.midas.habitflow.ads.AdShowEvents
import com.midas.habitflow.ads.AdShowOutcome
import com.midas.habitflow.ads.AppOpenAdSource
import com.midas.habitflow.ads.RewardedAdEvents
import com.midas.habitflow.ads.RewardedAdSource
import com.midas.habitflow.data.prefs.DebugAdOverrides
import com.midas.habitflow.data.prefs.DebugOverrideState
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.model.BridgeDay
import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.model.ZoneObservation
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.repository.ClockStateRepository
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.HabitRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.RewardSlotRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

class FakeHabitRepository : HabitRepository {
    private val state = MutableStateFlow<List<Habit>>(emptyList())
    private var nextId = 1L
    var failInserts: Boolean = false
    var failUpdates: Boolean = false

    override fun observeAll(): Flow<List<Habit>> = state

    override fun observeActive(): Flow<List<Habit>> =
        state.map { habits -> habits.filter { it.archivedAt == null } }

    override suspend fun getById(id: Long): Habit? = state.value.find { it.id == id }

    override suspend fun insert(habit: Habit): Long {
        if (failInserts) error("insert failed")
        val id = nextId++
        state.value = state.value + habit.copy(id = id)
        return id
    }

    override suspend fun update(habit: Habit) {
        if (failUpdates) error("update failed")
        state.value = state.value.map { if (it.id == habit.id) habit else it }
    }

    override suspend fun archive(id: Long, archivedAt: Instant) {
        state.value = state.value.map {
            if (it.id == id) it.copy(archivedAt = archivedAt.toEpochMilli()) else it
        }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    fun seed(habit: Habit): Habit {
        val id = if (habit.id == 0L) nextId++ else habit.id
        val stored = habit.copy(id = id)
        state.value = state.value + stored
        return stored
    }

    fun all(): List<Habit> = state.value
}

class FakeCheckInRepository : CheckInRepository {
    private val state = MutableStateFlow<List<CheckIn>>(emptyList())
    private var nextId = 1L
    var failOnRead: Boolean = false

    override fun observeAll(): Flow<List<CheckIn>> = state

    override fun observeForHabit(habitId: Long): Flow<List<CheckIn>> =
        state.map { items -> items.filter { it.habitId == habitId } }

    override suspend fun getForDate(habitId: Long, date: LocalDate): CheckIn? {
        if (failOnRead) error("read failed")
        return state.value.find { it.habitId == habitId && it.localDate == date }
    }

    override suspend fun getDatesForHabit(habitId: Long): Set<LocalDate> =
        state.value.filter { it.habitId == habitId }.map { it.localDate }.toSet()

    override suspend fun insert(checkIn: CheckIn): Long {
        val duplicate = state.value.any {
            it.habitId == checkIn.habitId && it.localDate == checkIn.localDate
        }
        if (duplicate) return -1L
        val id = nextId++
        state.value = state.value + checkIn.copy(id = id)
        return id
    }

    override suspend fun delete(habitId: Long, date: LocalDate): Int {
        val before = state.value.size
        state.value = state.value.filterNot { it.habitId == habitId && it.localDate == date }
        return before - state.value.size
    }

    fun seed(vararg checkIns: CheckIn) {
        checkIns.forEach { item ->
            if (state.value.none { it.habitId == item.habitId && it.localDate == item.localDate }) {
                state.value = state.value + item.copy(id = if (item.id == 0L) nextId++ else item.id)
            }
        }
    }

    fun all(): List<CheckIn> = state.value
}

class FakeBridgeRepository : BridgeRepository {
    private val state = MutableStateFlow<List<BridgeDay>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<BridgeDay>> = state

    override suspend fun getDates(): Set<LocalDate> = state.value.map { it.localDate }.toSet()

    override suspend fun insertIfAbsent(
        localDate: LocalDate,
        reason: String,
        createdAt: Instant,
    ): Boolean {
        if (state.value.any { it.localDate == localDate && it.reason == reason }) return false
        state.value = state.value + BridgeDay(
            id = nextId++,
            localDate = localDate,
            reason = reason,
            createdAt = createdAt,
        )
        return true
    }

    fun seed(vararg dates: LocalDate) {
        dates.forEach { date ->
            if (state.value.none { it.localDate == date }) {
                state.value = state.value + BridgeDay(
                    id = nextId++,
                    localDate = date,
                    reason = BridgeDay.REASON_TRAVEL_SKIP,
                    createdAt = Instant.EPOCH,
                )
            }
        }
    }

    fun all(): List<BridgeDay> = state.value
}

class FakeClockStateRepository(
    var observation: ZoneObservation? = null,
) : ClockStateRepository {
    override suspend fun getObservation(): ZoneObservation? = observation

    override suspend fun saveObservation(observation: ZoneObservation) {
        this.observation = observation
    }
}

class FakePaywallRepository(
    initialPremium: Boolean = false,
    initialPlanId: String? = null,
) : PaywallRepository {
    val premiumState = MutableStateFlow(initialPremium)
    val planState = MutableStateFlow(initialPlanId)

    override val premium: Flow<Boolean> = premiumState
    override val planId: Flow<String?> = planState

    override suspend fun isPremium(): Boolean = premium.first()

    override suspend fun activateMock(planId: String, activatedAt: Instant) {
        premiumState.value = true
        planState.value = planId
    }

    override suspend fun reset() {
        premiumState.value = false
        planState.value = null
    }
}

class FakeFeatureFlagRepository(
    initial: AppFlags = AppFlags.defaults,
) : FeatureFlagRepository {
    val state = MutableStateFlow(initial)
    override val flags: Flow<AppFlags> = state

    override suspend fun initialize() = Unit

    override suspend fun refresh(): Result<Unit> = Result.success(Unit)

    fun set(flags: AppFlags) {
        state.value = flags
    }
}

class FakeUserPreferencesRepository(
    initialOnboardingCompleted: Boolean = true,
    initialSoftPromptShown: Boolean = false,
    initialLastInterstitialShownAt: Long? = null,
    initialLastAppOpenShownAt: Long? = null,
    initialLanguageCode: String? = null,
) : UserPreferencesRepository {
    private val onboarding = MutableStateFlow(initialOnboardingCompleted)
    private val language = MutableStateFlow(initialLanguageCode)
    private val softPromptShown = MutableStateFlow(initialSoftPromptShown)
    private val lastInterstitial = MutableStateFlow(initialLastInterstitialShownAt)
    private val lastAppOpen = MutableStateFlow(initialLastAppOpenShownAt)

    override val onboardingCompleted: Flow<Boolean> = onboarding
    override val languageCode: Flow<String?> = language
    override val paywallSoftPromptShown: Flow<Boolean> = softPromptShown
    override val lastInterstitialShownAt: Flow<Long?> = lastInterstitial
    override val lastAppOpenShownAt: Flow<Long?> = lastAppOpen

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        onboarding.value = completed
    }

    override suspend fun setLanguageCode(code: String) {
        language.value = code
    }

    override suspend fun setPaywallSoftPromptShown(shown: Boolean) {
        softPromptShown.value = shown
    }

    override suspend fun setLastInterstitialShownAt(epochMillis: Long) {
        lastInterstitial.value = epochMillis
    }

    override suspend fun setLastAppOpenShownAt(epochMillis: Long) {
        lastAppOpen.value = epochMillis
    }
}

class FakeRewardSlotRepository : RewardSlotRepository {
    private val slotsByDate = mutableMapOf<LocalDate, Int>()

    override suspend fun bonusSlotsFor(localDate: LocalDate): Int =
        (slotsByDate[localDate] ?: 0).coerceIn(0, RewardSlotRepository.MAX_BONUS_SLOTS_PER_DAY)

    override suspend fun grantBonusSlot(localDate: LocalDate) {
        val current = slotsByDate[localDate] ?: 0
        slotsByDate[localDate] = (current + 1).coerceAtMost(RewardSlotRepository.MAX_BONUS_SLOTS_PER_DAY)
    }
}

class FakeAppOpenSource(
    override val networkId: String = "admob",
    var loadBehavior: suspend () -> AdLoadResult = { AdLoadResult.Loaded },
    var showBehavior: suspend (AdShowEvents) -> AdShowOutcome = { events ->
        events.onImpression()
        events.onClicked()
        AdShowOutcome.Dismissed
    },
) : AppOpenAdSource {
    private var loaded = false
    var loadCalls = 0
    var showCalls = 0
    var destroyed = 0

    override fun hasLoadedAd(): Boolean = loaded

    override suspend fun load(flags: AppFlags): AdLoadResult {
        loadCalls++
        val result = loadBehavior()
        if (result == AdLoadResult.Loaded) loaded = true
        return result
    }

    override suspend fun show(activity: Activity, events: AdShowEvents): AdShowOutcome {
        showCalls++
        loaded = false
        return showBehavior(events)
    }

    override fun destroy() {
        destroyed++
        loaded = false
    }
}

class FakeRewardedSource(
    override val networkId: String = "admob",
    var loadBehavior: suspend () -> AdLoadResult = { AdLoadResult.Loaded },
    var showBehavior: suspend (RewardedAdEvents) -> AdShowOutcome = { events ->
        events.onImpression()
        events.onReward("bonus_slot", 1)
        AdShowOutcome.Dismissed
    },
) : RewardedAdSource {
    var loadCalls = 0
    var showCalls = 0
    var destroyed = 0

    override suspend fun load(flags: AppFlags): AdLoadResult {
        loadCalls++
        return loadBehavior()
    }

    override suspend fun show(activity: Activity, events: RewardedAdEvents): AdShowOutcome {
        showCalls++
        return showBehavior(events)
    }

    override fun destroy() {
        destroyed++
    }
}

class FakeAdConsentGate(
    initialStatus: AdConsentStatus = AdConsentStatus.ALLOWED,
    initialPrivacyRequired: Boolean = false,
    var awaitDelayMs: Long = 0L,
) : AdConsentGate {
    val statusState = MutableStateFlow(initialStatus)
    val privacyRequiredState = MutableStateFlow(initialPrivacyRequired)
    var ensureStartedCalls = 0
    var showPrivacyOptionsCalls = 0

    override val status: StateFlow<AdConsentStatus> = statusState
    override val privacyOptionsRequired: StateFlow<Boolean> = privacyRequiredState

    override fun ensureStarted(activity: Activity) {
        ensureStartedCalls++
    }

    override suspend fun awaitAllowed(timeoutMs: Long): Boolean {
        if (awaitDelayMs > 0) delay(awaitDelayMs)
        return statusState.value == AdConsentStatus.ALLOWED
    }

    override fun showPrivacyOptions(activity: Activity) {
        showPrivacyOptionsCalls++
    }
}

class FakeDebugAdOverrides(
    initial: DebugOverrideState = DebugOverrideState(),
) : DebugAdOverrides {
    val state = MutableStateFlow(initial)
    override val overrides: Flow<DebugOverrideState> = state

    override suspend fun setAdsEnabled(value: Boolean?) {
        state.value = state.value.copy(adsEnabled = value)
    }

    override suspend fun setInterstitialOpenEnabled(value: Boolean?) {
        state.value = state.value.copy(interstitialOpenEnabled = value)
    }

    override suspend fun setInterstitialInAppEnabled(value: Boolean?) {
        state.value = state.value.copy(interstitialInAppEnabled = value)
    }

    override suspend fun setAppOpenEnabled(value: Boolean?) {
        state.value = state.value.copy(appOpenEnabled = value)
    }

    override suspend fun setRewardedEnabled(value: Boolean?) {
        state.value = state.value.copy(rewardedEnabled = value)
    }

    override suspend fun setNativeHomeEnabled(value: Boolean?) {
        state.value = state.value.copy(nativeHomeEnabled = value)
    }

    override suspend fun setNativeLanguage1Enabled(value: Boolean?) {
        state.value = state.value.copy(nativeLanguage1Enabled = value)
    }

    override suspend fun setNativeLanguage2Enabled(value: Boolean?) {
        state.value = state.value.copy(nativeLanguage2Enabled = value)
    }

    override suspend fun setNativeOnboardingFullEnabled(value: Boolean?) {
        state.value = state.value.copy(nativeOnboardingFullEnabled = value)
    }

    override suspend fun setBannerHabitDetailEnabled(value: Boolean?) {
        state.value = state.value.copy(bannerHabitDetailEnabled = value)
    }

    override suspend fun clear() {
        state.value = DebugOverrideState()
    }
}

class FakeReminderScheduler : ReminderScheduler {
    val syncedIds = mutableListOf<Long>()
    var rescheduleAllCalls = 0
    var failOnSync = false

    override suspend fun sync(habitId: Long) {
        if (failOnSync) error("reminder sync failed")
        syncedIds += habitId
    }

    override suspend fun rescheduleAll() {
        rescheduleAllCalls++
    }
}

class RecordingAnalyticsTracker : AnalyticsTracker {
    val events = mutableListOf<AnalyticsEvent>()
    val userProperties = mutableMapOf<String, String>()

    override fun track(event: AnalyticsEvent) {
        events += event
    }

    override fun setUserProperty(name: String, value: String) {
        userProperties[name] = value
    }

    fun eventsNamed(name: String): List<AnalyticsEvent> = events.filter { it.name == name }
}
