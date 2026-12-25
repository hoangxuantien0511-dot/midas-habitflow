package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags

object AdUnitCatalog {
    const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
    const val TEST_APP_OPEN = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"

    fun parseUnitIds(csv: String, testDefault: String): List<String> {
        val ids = csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return ids.ifEmpty { listOf(testDefault) }
    }

    fun nativeUnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobNativeUnitIds, TEST_NATIVE)

    /** Ordered high-floor -> normal waterfall for Language screen before first tap (LANGUAGE_1). */
    fun nativeLanguage1UnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobNativeLanguage1UnitIds, TEST_NATIVE)

    /** Ordered high-floor -> normal waterfall for Language screen after first tap (LANGUAGE_2). */
    fun nativeLanguage2UnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobNativeLanguage2UnitIds, TEST_NATIVE)

    /** Ordered high-floor -> normal waterfall for the full-screen native ad between onb2 and onb3. */
    fun nativeOnboardingUnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobNativeOnboardingUnitIds, TEST_NATIVE)

    /** Ordered high-floor -> normal waterfall for Habit Detail bottom adaptive banner. */
    fun bannerHabitDetailUnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobBannerHabitDetailUnitIds, TEST_BANNER)

    /** Labels a waterfall attempt as test / high / normal for UA & eCPM analytics. */
    fun floorTier(csv: String, index: Int, total: Int): String = when {
        csv.isBlank() -> "test"
        total >= 2 && index == 0 -> "high"
        else -> "normal"
    }

    fun interstitialUnitId(flags: AppFlags): String =
        flags.admobInterstitialUnitId.trim().ifEmpty { TEST_INTERSTITIAL }

    fun appOpenUnitId(flags: AppFlags): String =
        flags.admobAppOpenUnitId.trim().ifEmpty { TEST_APP_OPEN }

    fun rewardedUnitId(flags: AppFlags): String =
        flags.admobRewardedUnitId.trim().ifEmpty { TEST_REWARDED }

    fun unitSource(csv: String): String = if (csv.isBlank()) "test" else "rc"
}
