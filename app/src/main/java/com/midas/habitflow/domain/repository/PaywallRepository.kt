package com.midas.habitflow.domain.repository

import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface PaywallRepository {
    val premium: Flow<Boolean>
    val planId: Flow<String?>
    suspend fun isPremium(): Boolean
    suspend fun activateMock(planId: String, activatedAt: Instant)
    suspend fun reset()
}
