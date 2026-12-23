package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags

object AdUnitCatalog {
    const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"

    fun parseUnitIds(csv: String, testDefault: String): List<String> {
        val ids = csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return ids.ifEmpty { listOf(testDefault) }
    }

    fun bannerUnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobBannerUnitIds, TEST_BANNER)

    fun nativeUnitIds(flags: AppFlags): List<String> =
        parseUnitIds(flags.admobNativeUnitIds, TEST_NATIVE)

    fun interstitialUnitId(flags: AppFlags): String =
        flags.admobInterstitialUnitId.trim().ifEmpty { TEST_INTERSTITIAL }

    fun unitSource(csv: String): String = if (csv.isBlank()) "test" else "rc"
}
