package com.midas.habitflow.domain.repository

import com.midas.habitflow.domain.model.AppFlags
import kotlinx.coroutines.flow.Flow

interface FeatureFlagRepository {
    val flags: Flow<AppFlags>
    suspend fun initialize()
    suspend fun refresh(): Result<Unit>
}

data class AnalyticsEvent(
    val name: String,
    val params: Map<String, Any> = emptyMap(),
)

interface AnalyticsTracker {
    fun track(event: AnalyticsEvent)
    fun setUserProperty(name: String, value: String)
}
