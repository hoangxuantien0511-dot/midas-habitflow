package com.midas.habitflow.ads

import android.app.Activity
import com.midas.habitflow.domain.model.AppFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdNetworkRouterTest {

    private class StubSource(
        override val networkId: String,
        private val configured: Boolean,
    ) : InterstitialAdSource {
        override fun isConfigured(flags: AppFlags): Boolean = configured
        override suspend fun load(flags: AppFlags): AdLoadResult = AdLoadResult.Loaded
        override suspend fun show(activity: Activity, events: AdShowEvents): AdShowOutcome = AdShowOutcome.Dismissed
        override fun destroy() = Unit
    }

    private val admob = StubSource("admob", configured = true)
    private val unity = StubSource("unity", configured = true)

    @Test
    fun `priority list trims lowercases dedups and drops blanks`() {
        val router = AdNetworkRouter(listOf(admob, unity))
        val flags = AppFlags(adNetworkPriority = " Unity , admob,,unity ")
        assertEquals(listOf("unity", "admob"), router.priorityList(flags))
    }

    @Test
    fun `candidates follow priority order and ignore unknown networks`() {
        val router = AdNetworkRouter(listOf(admob, unity))
        val flags = AppFlags(adNetworkPriority = "unknown,unity,admob")
        assertEquals(listOf("unity", "admob"), router.candidates(flags).map { it.networkId })
    }

    @Test
    fun `unconfigured networks are skipped`() {
        val router = AdNetworkRouter(listOf(admob, StubSource("unity", configured = false)))
        val flags = AppFlags(adNetworkPriority = "unity,admob")
        assertEquals(listOf("admob"), router.candidates(flags).map { it.networkId })
    }

    @Test
    fun `empty priority returns no candidates`() {
        val router = AdNetworkRouter(listOf(admob, unity))
        assertTrue(router.candidates(AppFlags(adNetworkPriority = "  ")).isEmpty())
    }
}
