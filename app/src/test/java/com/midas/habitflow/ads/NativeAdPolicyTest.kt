package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeAdPolicyTest {

    private fun decide(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        consent: AdConsentStatus = AdConsentStatus.ALLOWED,
        online: Boolean = true,
    ): NativeAdDecision = NativeAdPolicy.decide(flags, premium, consent, online)

    @Test
    fun `shows native when free online consent allowed and enabled`() {
        assertEquals(NativeAdDecision.Show, decide())
    }

    @Test
    fun `hides for premium or when paywall is disabled`() {
        assertEquals(NativeAdDecision.Hide("premium"), decide(premium = true))
        assertEquals(NativeAdDecision.Hide("premium"), decide(flags = AppFlags(paywallEnabled = false)))
        assertEquals(NativeAdDecision.Hide("premium"), decide(premium = true, consent = AdConsentStatus.DENIED))
    }

    @Test
    fun `hides when ads or native flag is disabled`() {
        assertEquals(NativeAdDecision.Hide("disabled"), decide(flags = AppFlags(adsEnabled = false)))
        assertEquals(NativeAdDecision.Hide("disabled"), decide(flags = AppFlags(nativeHomeEnabled = false)))
    }

    @Test
    fun `consent states gate the native slot`() {
        assertEquals(NativeAdDecision.Hide("consent"), decide(consent = AdConsentStatus.DENIED))
        assertEquals(NativeAdDecision.Hide("consent"), decide(consent = AdConsentStatus.FAILED))
        assertEquals(NativeAdDecision.Hide("consent_pending"), decide(consent = AdConsentStatus.NOT_STARTED))
        assertEquals(NativeAdDecision.Hide("consent_pending"), decide(consent = AdConsentStatus.UPDATING))
    }

    @Test
    fun `hides when offline only if consent already allowed`() {
        assertEquals(NativeAdDecision.Hide("offline"), decide(online = false))
        assertEquals(NativeAdDecision.Hide("consent_pending"), decide(online = false, consent = AdConsentStatus.UPDATING))
    }

    @Test
    fun `placement specific flag controls language and onboarding full ads`() {
        assertEquals(
            NativeAdDecision.Hide("disabled"),
            NativeAdPolicy.decide(
                flags = AppFlags(nativeLanguage1Enabled = false),
                premium = false,
                placementEnabled = false,
                consent = AdConsentStatus.ALLOWED,
                online = true,
            ),
        )
        assertEquals(
            NativeAdDecision.Show,
            NativeAdPolicy.decide(
                flags = AppFlags(nativeHomeEnabled = false, nativeOnboardingFullEnabled = true),
                premium = false,
                placementEnabled = true,
                consent = AdConsentStatus.ALLOWED,
                online = true,
            ),
        )
    }
}
