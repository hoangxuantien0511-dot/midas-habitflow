package com.midas.habitflow.data.firebase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigCacheTest {

    @Test
    fun `codec round trips values including special characters`() {
        val values = mapOf(
            "paywall_annual_price" to "$29.99/year",
            "ad_network_priority" to "admob,unity",
            "admob_banner_unit_ids" to "ca-app-pub-1/2,ca-app-pub-3/4",
            "ads_enabled" to "false",
            "onboarding_steps_enabled" to "goal,habits",
            "weird" to "a:b\nc",
        )
        val encoded = RemoteConfigCacheCodec.encode(values)
        assertEquals(values, RemoteConfigCacheCodec.decode(encoded))
        assertTrue(encoded.lines().none { it.isEmpty() })
    }

    @Test
    fun `codec encodes keys sorted and skips malformed lines`() {
        val encoded = RemoteConfigCacheCodec.encode(mapOf("b" to "2", "a" to "1"))
        assertEquals("a:MQ\nb:Mg", encoded)
        val decoded = RemoteConfigCacheCodec.decode("a:MQ\nnot-a-line\n:empty-key\nbad:%%%")
        assertEquals(mapOf("a" to "1"), decoded)
    }

    @Test
    fun `codec decodes blank text to empty map`() {
        assertTrue(RemoteConfigCacheCodec.decode("").isEmpty())
        assertTrue(RemoteConfigCacheCodec.decode("   ").isEmpty())
    }
}
