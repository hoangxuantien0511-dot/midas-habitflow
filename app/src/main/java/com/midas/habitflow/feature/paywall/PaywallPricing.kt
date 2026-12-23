package com.midas.habitflow.feature.paywall

import kotlin.math.roundToInt

internal fun annualSavingsPercent(annualPrice: String, weeklyPrice: String): Int? {
    val annual = firstAmount(annualPrice) ?: return null
    val weekly = firstAmount(weeklyPrice) ?: return null
    if (annual <= 0.0 || weekly <= 0.0) return null
    val yearlyAtWeekly = weekly * 52.0
    if (yearlyAtWeekly <= annual) return null
    val savings = ((1.0 - annual / yearlyAtWeekly) * 100.0).roundToInt()
    return savings.takeIf { it in 1..99 }
}

private fun firstAmount(text: String): Double? =
    Regex("""\d+(?:[.,]\d+)?""").find(text)?.value?.replace(',', '.')?.toDoubleOrNull()
