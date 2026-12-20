package com.v2ray.ang.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.v2ray.ang.ui.compose.LocalDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    val x: Float,
    val startY: Float,
    val speed: Float,
    val radius: Float,
    val twinkle: Float
)

/**
 * Animated background for the home screen. It reacts to the connection:
 * - disconnected: calm navy with slowly drifting blue glows
 * - connected: the glows turn teal and brighter, and small light particles float upward
 * - while data is moving: everything gets a little brighter and faster
 */
@Composable
fun AmbientBackground(
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val dark = LocalDarkTheme.current
    val background = MaterialTheme.colorScheme.background

    val connected = animateFloatAsState(if (isRunning) 1f else 0f, tween(1600), label = "connected")
    val traffic by TrafficMonitor.state.collectAsState()
    val latest = (traffic.samples.lastOrNull()?.total ?: 0L).toFloat()
    val activityTarget = if (isRunning) {
        (ln(1f + latest / 20480f) / ln(1f + 2_000_000f / 20480f)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val activity = animateFloatAsState(activityTarget, tween(900), label = "activity")

    val particles = remember {
        val random = Random(7)
        List(30) {
            Particle(
                x = random.nextFloat(),
                startY = random.nextFloat(),
                speed = 0.012f + random.nextFloat() * 0.03f,
                radius = 0.8f + random.nextFloat() * 1.8f,
                twinkle = random.nextFloat() * TWO_PI_F
            )
        }
    }

    // Our own clock: it runs faster while data is moving, so the motion follows the traffic.
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val delta = ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    time += delta * (0.6f + 1.6f * activity.value)
                }
                last = now
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val c = connected.value
        val a = activity.value
        val t = time
        val strength = if (dark) 1f else 0.35f

        if (dark) {
            drawRect(
                Brush.verticalGradient(
                    listOf(background, lerp(Color(0xFF0A1B36), Color(0xFF07302F), c), background)
                )
            )
        } else {
            drawRect(
                Brush.verticalGradient(
                    listOf(lerp(Color(0xFFDDF4EF), Color(0xFFE2E7FB), c), background)
                )
            )
        }

        val blue = Color(0xFF38B6FF)
        val aqua = Color(0xFF2EE6C5)
        val indigo = Color(0xFF4D6BFF)
        val mint = Color(0xFF2ED47A)

        glow(
            lerp(blue, aqua, c),
            Offset(w * (0.22f + 0.14f * sin(0.31f * t)), h * (0.20f + 0.07f * cos(0.23f * t))),
            w * 0.95f,
            (0.16f + 0.10f * c + 0.10f * a) * strength
        )
        glow(
            lerp(indigo, mint, c),
            Offset(w * (0.82f + 0.10f * cos(0.27f * t + 1f)), h * (0.46f + 0.08f * sin(0.19f * t + 2f))),
            w * 0.85f,
            (0.12f + 0.08f * c + 0.10f * a) * strength
        )
        glow(
            blue,
            Offset(w * 0.5f, h * (0.95f + 0.02f * sin(0.4f * t))),
            w * 1.1f,
            (0.18f + 0.08f * a) * strength
        )

        // Light particles floating upward, more visible once connected
        particles.forEach { p ->
            val y = ((p.startY - t * p.speed) % 1f + 1f) % 1f
            val x = p.x * w + 6.dp.toPx() * sin(t * 0.5f + p.twinkle)
            val edgeFade = sin(PI.toFloat() * y)
            val twinkle = 0.5f + 0.5f * sin(t * 1.5f + p.twinkle)
            val alpha = (0.10f + 0.45f * (0.35f * c + a)) * twinkle * edgeFade * strength
            drawCircle(
                color = Color.White.copy(alpha = alpha.coerceIn(0f, 1f)),
                radius = p.radius.dp.toPx(),
                center = Offset(x, y * h)
            )
        }
    }
}

private const val TWO_PI_F = (2.0 * PI).toFloat()

private fun DrawScope.glow(color: Color, center: Offset, radius: Float, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha.coerceIn(0f, 1f)), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
