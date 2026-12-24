package com.midas.habitflow.ads

/**
 * Process-wide mutex so only one full-screen ad (launch interstitial, in-app interstitial,
 * app open, rewarded) can be in flight or on screen at a time.
 */
object FullScreenGate {
    private val owner = java.util.concurrent.atomic.AtomicReference<Any?>(null)

    fun acquire(candidate: Any): Boolean = owner.compareAndSet(null, candidate)

    fun release(candidate: Any) {
        owner.compareAndSet(candidate, null)
    }

    fun isBusy(): Boolean = owner.get() != null

    fun clearForTest() {
        owner.set(null)
    }
}
