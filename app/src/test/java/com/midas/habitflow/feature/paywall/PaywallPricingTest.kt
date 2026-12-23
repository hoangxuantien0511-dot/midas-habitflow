package com.midas.habitflow.feature.paywall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaywallPricingTest {

    @Test
    fun `default plan prices save 88 percent`() {
        assertEquals(88, annualSavingsPercent("$29.99/year", "$4.99/week"))
    }

    @Test
    fun `rounding uses nearest integer`() {
        // 10 / (1 * 52) = 0.8077 -> 81%
        assertEquals(81, annualSavingsPercent("$10/year", "$1/week"))
    }

    @Test
    fun `annual at or above weekly yearly total has no savings`() {
        assertNull(annualSavingsPercent("$52/year", "$1/week"))
        assertNull(annualSavingsPercent("$60/year", "$1/week"))
    }

    @Test
    fun `invalid or empty prices return null`() {
        assertNull(annualSavingsPercent("free", "$4.99/week"))
        assertNull(annualSavingsPercent("$29.99/year", "n/a"))
        assertNull(annualSavingsPercent("$0/year", "$4.99/week"))
    }

    @Test
    fun `euro and comma decimals parse`() {
        assertEquals(88, annualSavingsPercent("29,99 €", "4,99 € / week"))
    }
}
