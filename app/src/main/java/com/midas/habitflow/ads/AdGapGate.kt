package com.midas.habitflow.ads

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cross-placement cooldown gate for full-screen ads, ported from Mixora's AdGapGate but backed by
 * DataStore timestamps so gaps survive process restarts.
 */
@Singleton
class AdGapGate @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val timeProvider: TimeProvider,
) {
    // In-memory mirror so a show recorded just now blocks the next check immediately, without
    // waiting for the DataStore write (the host can resume before that write is observed).
    @Volatile
    private var lastInterstitialShownAtMs: Long? = null

    @Volatile
    private var lastAppOpenShownAtMs: Long? = null

    suspend fun canShowInterstitial(
        interInterGapMs: Long,
        interOpenGapMs: Long,
        nowMs: Long = timeProvider.now().toEpochMilli(),
    ): Boolean {
        val lastInterstitial = latest(
            lastInterstitialShownAtMs,
            userPreferencesRepository.lastInterstitialShownAt.first(),
        )
        val lastAppOpen = latest(
            lastAppOpenShownAtMs,
            userPreferencesRepository.lastAppOpenShownAt.first(),
        )
        return isPastGap(nowMs, lastInterstitial, interInterGapMs) &&
            isPastGap(nowMs, lastAppOpen, interOpenGapMs)
    }

    suspend fun canShowAppOpen(
        openOpenGapMs: Long,
        interOpenGapMs: Long,
        nowMs: Long = timeProvider.now().toEpochMilli(),
    ): Boolean {
        val lastAppOpen = latest(
            lastAppOpenShownAtMs,
            userPreferencesRepository.lastAppOpenShownAt.first(),
        )
        val lastInterstitial = latest(
            lastInterstitialShownAtMs,
            userPreferencesRepository.lastInterstitialShownAt.first(),
        )
        return isPastGap(nowMs, lastAppOpen, openOpenGapMs) &&
            isPastGap(nowMs, lastInterstitial, interOpenGapMs)
    }

    suspend fun recordInterstitialShown(nowMs: Long = timeProvider.now().toEpochMilli()) {
        lastInterstitialShownAtMs = nowMs
        userPreferencesRepository.setLastInterstitialShownAt(nowMs)
    }

    suspend fun recordAppOpenShown(nowMs: Long = timeProvider.now().toEpochMilli()) {
        lastAppOpenShownAtMs = nowMs
        userPreferencesRepository.setLastAppOpenShownAt(nowMs)
    }

    private fun latest(inMemory: Long?, persisted: Long?): Long? = when {
        inMemory == null -> persisted
        persisted == null -> inMemory
        else -> maxOf(inMemory, persisted)
    }

    private fun isPastGap(nowMs: Long, lastShownMs: Long?, gapMs: Long): Boolean =
        lastShownMs == null || gapMs <= 0L || nowMs - lastShownMs >= gapMs
}
