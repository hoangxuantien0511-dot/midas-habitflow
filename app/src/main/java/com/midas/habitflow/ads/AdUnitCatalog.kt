package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags

object AdUnitCatalog {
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

    fun interstitialUnitId(flags: AppFlags): String =
        flags.admobInterstitialUnitId.trim().ifEmpty { TEST_INTERSTITIAL }

    fun appOpenUnitId(flags: AppFlags): String =
        flags.admobAppOpenUnitId.trim().ifEmpty { TEST_APP_OPEN }

    fun rewardedUnitId(flags: AppFlags): String =
        flags.admobRewardedUnitId.trim().ifEmpty { TEST_REWARDED }

    fun unitSource(csv: String): String = if (csv.isBlank()) "test" else "rc"
}
