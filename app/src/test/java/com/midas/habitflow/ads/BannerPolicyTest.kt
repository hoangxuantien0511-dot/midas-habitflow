package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import org.junit.Assert.assertEquals
import org.junit.Test

class BannerPolicyTest {

    private fun decide(
        placement: BannerPlacement = BannerPlacement.HOME,
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        consent: AdConsentStatus = AdConsentStatus.ALLOWED,
        online: Boolean = true,
    ): BannerDecision = BannerPolicy.decide(placement, flags, premium, consent, online)

    @Test
    fun `shows banner when free online consent allowed and enabled`() {
        assertEquals(BannerDecision.Show, decide(BannerPlacement.HOME))
        assertEquals(BannerDecision.Show, decide(BannerPlacement.INSIGHTS))
    }

    @Test
    fun `hides for premium or when paywall is disabled`() {
        assertEquals(BannerDecision.Hide("premium"), decide(premium = true))
        assertEquals(BannerDecision.Hide("premium"), decide(flags = AppFlags(paywallEnabled = false)))
        assertEquals(BannerDecision.Hide("premium"), decide(premium = true, consent = AdConsentStatus.DENIED))
    }

    @Test
    fun `hides when ads or placement flag is disabled`() {
        assertEquals(BannerDecision.Hide("disabled"), decide(flags = AppFlags(adsEnabled = false)))
        assertEquals(BannerDecision.Hide("disabled"), decide(flags = AppFlags(bannerHomeEnabled = false)))
        assertEquals(BannerDecision.Hide("disabled"), decide(flags = AppFlags(bannerInsightsEnabled = false), placement = BannerPlacement.INSIGHTS))
        assertEquals(BannerDecision.Show, decide(flags = AppFlags(bannerInsightsEnabled = false), placement = BannerPlacement.HOME))
    }

    @Test
    fun `consent states gate the banner`() {
        assertEquals(BannerDecision.Hide("consent"), decide(consent = AdConsentStatus.DENIED))
        assertEquals(BannerDecision.Hide("consent"), decide(consent = AdConsentStatus.FAILED))
        assertEquals(BannerDecision.Hide("consent_pending"), decide(consent = AdConsentStatus.NOT_STARTED))
        assertEquals(BannerDecision.Hide("consent_pending"), decide(consent = AdConsentStatus.UPDATING))
    }

    @Test
    fun `hides when offline only if consent already allowed`() {
        assertEquals(BannerDecision.Hide("offline"), decide(online = false))
        assertEquals(BannerDecision.Hide("consent_pending"), decide(online = false, consent = AdConsentStatus.UPDATING))
    }
}
