package com.midas.habitflow

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.midas.habitflow.ads.AdConsentGate
import com.midas.habitflow.ads.AdConsentStatus
import com.midas.habitflow.ads.AppOpenAdCoordinator
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class HabitFlowApp : Application(), DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {
    @Inject
    lateinit var appOpenAdCoordinator: AppOpenAdCoordinator

    @Inject
    lateinit var adConsentGate: AdConsentGate

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var firstForeground = true

    override fun onCreate() {
        super<Application>.onCreate()
        registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        appScope.launch {
            adConsentGate.status.collect { status ->
                if (status == AdConsentStatus.ALLOWED) {
                    appOpenAdCoordinator.preload(appScope)
                }
            }
        }
    }

    override fun onActivityResumed(activity: Activity) {
        if (firstForeground) {
            firstForeground = false
            return
        }
        // Only MainActivity returns to the foreground after a backgrounding; ad SDK activities
        // (AdMob, Play Store) also resume the activity they were opened from, hence gate + gap.
        if (activity is MainActivity) {
            appOpenAdCoordinator.onAppForeground(activity, appScope)
        }
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onStart(owner: LifecycleOwner) = Unit

    override fun onStop(owner: LifecycleOwner) {
        appOpenAdCoordinator.preload(appScope)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
