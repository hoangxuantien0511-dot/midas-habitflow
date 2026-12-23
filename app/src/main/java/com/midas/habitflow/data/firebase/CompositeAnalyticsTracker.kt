package com.midas.habitflow.data.firebase

import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker

class CompositeAnalyticsTracker(
    private val delegates: List<AnalyticsTracker>,
) : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) {
        delegates.forEach { delegate -> runCatching { delegate.track(event) } }
    }

    override fun setUserProperty(name: String, value: String) {
        delegates.forEach { delegate -> runCatching { delegate.setUserProperty(name, value) } }
    }
}
