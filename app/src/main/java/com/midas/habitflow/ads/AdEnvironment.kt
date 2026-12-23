package com.midas.habitflow.ads

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface AdClock {
    fun nowMs(): Long
}

class SystemAdClock @Inject constructor() : AdClock {
    override fun nowMs(): Long = SystemClock.elapsedRealtime()
}

interface NetworkStatus {
    fun isOnline(): Boolean
}

class AndroidNetworkStatus @Inject constructor(
    @ApplicationContext private val context: Context,
) : NetworkStatus {
    override fun isOnline(): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
