package com.v2ray.ang.ui.main

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Settings key where the VPN service stores the time (in milliseconds) when the current
 * connection started, so the main screen can show how long the VPN has been on.
 */
const val PREF_CONNECTED_SINCE = "pref_connected_since"

/** Formats a duration as HH:MM:SS (hours can go above 24). */
fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

/** Ticking timer that shows how long the connection has been up. */
@Composable
fun ConnectionTimer(connectedSince: Long, modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(connectedSince) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val elapsed = if (connectedSince in 1L..now) now - connectedSince else 0L
    Text(
        text = formatDuration(elapsed),
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFeatureSettings = "tnum",
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.secondary
    )
}
