package com.midas.habitflow.data.firebase

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker

class FirebaseAnalyticsTracker(
    private val analytics: FirebaseAnalytics,
) : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) {
        val bundle = Bundle()
        event.params.forEach { (key, value) ->
            when (value) {
                is String -> bundle.putString(key, value.take(MAX_PARAM_LENGTH))
                is Boolean -> bundle.putString(key, value.toString())
                is Int -> bundle.putLong(key, value.toLong())
                is Long -> bundle.putLong(key, value)
                is Float -> bundle.putDouble(key, value.toDouble())
                is Double -> bundle.putDouble(key, value)
                else -> bundle.putString(key, value.toString().take(MAX_PARAM_LENGTH))
            }
        }
        analytics.logEvent(event.name.take(MAX_EVENT_NAME_LENGTH), bundle)
    }

    override fun setUserProperty(name: String, value: String) {
        analytics.setUserProperty(name, value.take(MAX_PARAM_LENGTH))
    }

    companion object {
        const val MAX_EVENT_NAME_LENGTH = 40
        const val MAX_PARAM_LENGTH = 100
    }
}
