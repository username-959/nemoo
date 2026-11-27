package com.v2ray.ang.ui.main

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Message id the VPN service uses to push one speed sample (about once per second) to the UI. */
const val MSG_SPEED_UPDATE = 90

/** One speed measurement in bytes per second (proxy and direct traffic added together). */
data class SpeedSample(val uploadBps: Long, val downloadBps: Long) {
    val total: Long get() = uploadBps + downloadBps
}

/**
 * Recent speed samples (oldest first, newest last).
 * [tick] grows with every new sample so the chart knows when to slide.
 * [sessionBytes] is the approximate amount of data moved since connecting.
 */
data class TrafficState(
    val samples: List<SpeedSample> = emptyList(),
    val tick: Long = 0L,
    val sessionBytes: Long = 0L
)

/**
 * Collects the live speed samples that the VPN service (a separate process) broadcasts.
 * Call [start] when the main screen is shown and [stop] when it goes away.
 */
object TrafficMonitor {
    const val MAX_SAMPLES = 60

    private val _state = MutableStateFlow(TrafficState())
    val state: StateFlow<TrafficState> = _state.asStateFlow()

    private var receiver: BroadcastReceiver? = null
    private var clients = 0

    @Synchronized
    fun start(context: Context) {
        clients++
        if (receiver != null) return
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.getIntExtra("key", 0) != MSG_SPEED_UPDATE) return
                val values = intent.getStringExtra("content")
                    ?.split(',')
                    ?.map { it.trim().toLongOrNull() ?: 0L }
                    ?: return
                if (values.size < 4) return
                // content: proxy up, proxy down, direct up, direct down
                push(SpeedSample(uploadBps = values[0] + values[2], downloadBps = values[1] + values[3]))
            }
        }
        ContextCompat.registerReceiver(
            context.applicationContext,
            newReceiver,
            IntentFilter(AppConfig.BROADCAST_ACTION_ACTIVITY),
            Utils.receiverFlags()
        )
        receiver = newReceiver
    }

    @Synchronized
    fun stop(context: Context) {
        clients = (clients - 1).coerceAtLeast(0)
        if (clients > 0) return
        receiver?.let {
            runCatching { context.applicationContext.unregisterReceiver(it) }
        }
        receiver = null
    }

    /** Clears the history, for example after the VPN disconnects. */
    fun reset() {
        _state.value = TrafficState()
    }

    private fun push(sample: SpeedSample) {
        val current = _state.value
        _state.value = TrafficState(
            samples = (current.samples + sample).takeLast(MAX_SAMPLES),
            tick = current.tick + 1,
            sessionBytes = current.sessionBytes + sample.total
        )
    }
}
