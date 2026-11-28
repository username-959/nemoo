package com.v2ray.ang.ui.main

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.compose.GlassCard
import kotlinx.coroutines.delay

/** Settings key that remembers the last clipboard content the user already saw. */
private const val PREF_LAST_CLIP = "pref_last_clipboard_offer"

private val CONFIG_SCHEMES = listOf(
    "vmess://", "vless://", "trojan://", "ss://", "ssr://",
    "hysteria://", "hysteria2://", "hy2://", "tuic://",
    "wireguard://", "socks://", "socks5://"
)

/** A config link found in the clipboard. [key] identifies this clipboard content. */
data class ClipboardOffer(val text: String, val count: Int, val key: Long)

class ClipboardOfferState(
    val offer: ClipboardOffer?,
    /** Call after the user added or dismissed the offer so it does not come back. */
    val consume: () -> Unit
)

/**
 * Looks at the clipboard every time the app comes to the front. If a new text with config links
 * is found, [ClipboardOfferState.offer] is set. The same clipboard content is offered only once.
 */
@Composable
fun rememberClipboardOffer(enabled: Boolean = true): ClipboardOfferState {
    val context = LocalContext.current
    var offer by remember { mutableStateOf<ClipboardOffer?>(null) }
    var resumeCount by remember { mutableStateOf(0) }

    DisposableEffect(context) {
        val owner = context.findLifecycleOwner()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeCount++
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(resumeCount, enabled) {
        if (!enabled) {
            offer = null
            return@LaunchedEffect
        }
        // Android only lets an app read the clipboard once its window has focus.
        delay(500)
        offer = readOffer(context)
    }

    val current = offer
    return ClipboardOfferState(
        offer = current,
        consume = {
            current?.let { MmkvManager.encodeSettings(PREF_LAST_CLIP, it.key.toString()) }
            offer = null
        }
    )
}

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}

private fun readOffer(context: Context): ClipboardOffer? {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    return try {
        if (!manager.hasPrimaryClip()) return null
        val description = manager.primaryClipDescription ?: return null
        if (!description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) &&
            !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
        ) return null

        val timestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) description.timestamp else 0L
        val lastHandled = MmkvManager.decodeSettingsString(PREF_LAST_CLIP, "0")?.toLongOrNull() ?: 0L
        if (timestamp != 0L && timestamp == lastHandled) return null

        val text = manager.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            ?: return null

        val key = if (timestamp != 0L) timestamp else text.hashCode().toLong()
        if (key == lastHandled) return null

        val count = text.lineSequence()
            .map { it.trim() }
            .count { line -> CONFIG_SCHEMES.any { line.startsWith(it, ignoreCase = true) } }
        if (count == 0) null else ClipboardOffer(text = text, count = count, key = key)
    } catch (e: Exception) {
        null
    }
}

/** Glass card: "Config found in clipboard" with Add and Dismiss buttons. */
@Composable
fun ClipboardCard(
    count: Int,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClipboardIcon(color = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Config found in clipboard",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (count == 1) "1 config ready to add" else "$count configs ready to add",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Dismiss") }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) { Text("Add") }
            }
        }
    }
}

@Composable
private fun ClipboardIcon(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.8.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.14f),
            size = Size(w * 0.64f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.1f),
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.34f, h * 0.04f),
            size = Size(w * 0.32f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawLine(color, Offset(w * 0.32f, h * 0.48f), Offset(w * 0.68f, h * 0.48f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.32f, h * 0.65f), Offset(w * 0.60f, h * 0.65f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}
