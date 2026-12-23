package com.midas.habitflow.data.firebase

import com.google.android.gms.tasks.Task
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseFeatureFlagRepository(
    private val remoteConfig: FirebaseRemoteConfig,
    private val analyticsTracker: AnalyticsTracker,
    private val debug: Boolean,
    private val cache: RemoteConfigCache,
) : FeatureFlagRepository {
    private val state = MutableStateFlow(AppFlags.defaults)
    override val flags: Flow<AppFlags> = state.asStateFlow()

    private val mutex = Mutex()
    private var configured = false

    override suspend fun initialize() {
        mutex.withLock {
            if (configured) return
            configured = true
            configureAndFetch()
        }
    }

    override suspend fun refresh(): Result<Unit> = mutex.withLock {
        configureAndFetch()
    }

    private suspend fun configureAndFetch(): Result<Unit> {
        val cached = runCatching { cache.read() }.getOrDefault(emptyMap())
        val fallbackSource = if (cached.isEmpty()) "defaults" else "cache"
        val mergedDefaults = RemoteConfigFlags.mergeDefaults(cached)
        state.value = RemoteConfigFlags.fromLookup { key -> mergedDefaults[key]?.toString() }
        try {
            remoteConfig.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(if (debug) DEBUG_FETCH_INTERVAL else PROD_FETCH_INTERVAL)
                    .build()
            ).awaitUnit()
            remoteConfig.setDefaultsAsync(mergedDefaults).awaitUnit()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            trackFailure("config_error", fallbackSource)
            return Result.failure(e)
        }

        return try {
            val updated = remoteConfig.fetchAndActivate().awaitBoolean()
            val values = mergedDefaults.keys.associateWith { key -> remoteConfig.getString(key) }
            state.value = RemoteConfigFlags.fromLookup { key -> values[key] }
            runCatching { cache.write(values) }
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "remote_config_fetched",
                    params = mapOf("success" to true, "updated" to updated, "source" to "firebase"),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = (e as? FirebaseRemoteConfigException)?.code?.name?.lowercase() ?: "unknown"
            trackFailure(code, fallbackSource)
            Result.failure(e)
        }
    }

    private fun trackFailure(code: String, source: String) {
        analyticsTracker.track(
            AnalyticsEvent(
                name = "remote_config_fetched",
                params = mapOf(
                    "success" to false,
                    "updated" to false,
                    "error_code" to code,
                    "source" to source,
                ),
            )
        )
        analyticsTracker.track(
            AnalyticsEvent(name = "remote_config_fetch_failed", params = mapOf("error_code" to code))
        )
    }

    private suspend fun Task<Void>.awaitUnit() {
        suspendCancellableCoroutine<Unit> { cont ->
            addOnCompleteListener { task ->
                if (!cont.isActive) return@addOnCompleteListener
                if (task.isSuccessful) cont.resume(Unit)
                else cont.resumeWithException(task.exception ?: IllegalStateException("Remote Config task failed"))
            }
        }
    }

    private suspend fun Task<Boolean>.awaitBoolean(): Boolean =
        suspendCancellableCoroutine { cont ->
            addOnCompleteListener { task ->
                if (!cont.isActive) return@addOnCompleteListener
                if (task.isSuccessful) cont.resume(task.result == true)
                else cont.resumeWithException(task.exception ?: IllegalStateException("Remote Config task failed"))
            }
        }

    companion object {
        const val DEBUG_FETCH_INTERVAL = 60L
        const val PROD_FETCH_INTERVAL = 3600L
    }
}
