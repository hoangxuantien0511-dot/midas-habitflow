package com.midas.habitflow.data.firebase

import android.util.Log
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import javax.inject.Inject

class LogcatAnalyticsTracker @Inject constructor() : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) {
        Log.i(TAG, format(event))
    }

    override fun setUserProperty(name: String, value: String) {
        Log.i(TAG, "ANALYTICS_USER_PROPERTY name=$name value=$value")
    }

    companion object {
        const val TAG = "HabitFlowAnalytics"

        fun format(event: AnalyticsEvent): String {
            val params = event.params.entries.joinToString(separator = ", ", prefix = "{", postfix = "}") {
                "${it.key}=${it.value}"
            }
            return "ANALYTICS_EVENT name=${event.name} params=$params"
        }
    }
}
