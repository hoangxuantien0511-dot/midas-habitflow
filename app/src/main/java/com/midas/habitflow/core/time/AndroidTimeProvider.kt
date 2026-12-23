package com.midas.habitflow.core.time

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class AndroidTimeProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : TimeProvider {

    override fun now(): Instant = Instant.now()

    override fun currentZone(): ZoneId = ZoneId.systemDefault()

    override fun observeToday(): Flow<TodaySnapshot> = callbackFlow {
        fun emitSnapshot() {
            val instant = now()
            val zone = currentZone()
            trySend(TodaySnapshot(instant, zone, instant.atZone(zone).toLocalDate()))
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                emitSnapshot()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        registerTimeReceiver(context, receiver, filter)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) emitSnapshot()
        }
        withContext(Dispatchers.Main.immediate) {
            ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver)
        }

        val ticker = launch {
            while (isActive) {
                val now = now()
                val zone = currentZone()
                val nextMidnight = now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
                val waitMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(waitMs)
                emitSnapshot()
            }
        }

        emitSnapshot()

        awaitClose {
            ticker.cancel()
            runCatching { context.unregisterReceiver(receiver) }
            ProcessLifecycleOwner.get().lifecycle.removeObserver(lifecycleObserver)
        }
    }

    @Suppress("UnspecifiedRegisterReceiverFlag")
    private fun registerTimeReceiver(context: Context, receiver: BroadcastReceiver, filter: IntentFilter) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }
}
