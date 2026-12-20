package com.v2ray.ang.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.ui.compose.HydraBorderLight
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.LocalDarkTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

@Composable
fun LiveTrafficCard(
    isRunning: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 142.dp
) {
    val traffic by TrafficMonitor.state.collectAsState()
    val colors = MaterialTheme.colorScheme
    val darkTheme = LocalDarkTheme.current
    val downloadColor = HydraTeal
    val uploadColor = HydraOrange

    val latest = traffic.samples.lastOrNull()
    val upTarget = if (isRunning) (latest?.uploadBps ?: 0L).toFloat() else 0f
    val downTarget = if (isRunning) (latest?.downloadBps ?: 0L).toFloat() else 0f
    val upShown by animateFloatAsState(upTarget, tween(700), label = "upShown")
    val downShown by animateFloatAsState(downTarget, tween(700), label = "downShown")

    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (darkTheme) 0.dp else 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            )
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (darkTheme) colors.outlineVariant else HydraBorderLight,
                shape = shape
            ),
        color = colors.surface,
        shape = shape
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            TrafficWave(
                samples = if (isRunning) traffic.samples else emptyList(),
                tick = traffic.tick,
                isRunning = isRunning,
                downloadColor = downloadColor,
                uploadColor = uploadColor,
                idleColor = colors.outline,
                modifier = Modifier.matchParentSize()
            )

            // Top Row: Left (Upload & Download stacked), Right (Session Pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SpeedInlineRow(
                        arrow = "\u2191",
                        label = "Upload:",
                        value = formatSpeed(upShown.toLong()),
                        color = uploadColor
                    )
                    SpeedInlineRow(
                        arrow = "\u2193",
                        label = "Download:",
                        value = formatSpeed(downShown.toLong()),
                        color = downloadColor
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceContainer)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Session: ${formatBytes(if (isRunning) traffic.sessionBytes else 0L)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedInlineRow(
    arrow: String,
    label: String,
    value: String,
    color: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = arrow, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TrafficWave(
    samples: List<SpeedSample>,
    tick: Long,
    isRunning: Boolean,
    downloadColor: Color,
    uploadColor: Color,
    idleColor: Color,
    modifier: Modifier = Modifier
) {
    val slide = remember { Animatable(1f) }
    LaunchedEffect(tick) {
        slide.snapTo(0f)
        slide.animateTo(1f, tween(1000, easing = LinearEasing))
    }

    val transition = rememberInfiniteTransition(label = "trafficWave")
    val phaseA = transition.animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "phaseA"
    )
    val phaseB = transition.animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(tween(8300, easing = LinearEasing), RepeatMode.Restart),
        label = "phaseB"
    )
    val pulse = transition.animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )

    val live = animateFloatAsState(if (isRunning) 1f else 0f, tween(800), label = "live")
    val rawPeak = (samples.maxOfOrNull { max(it.uploadBps, it.downloadBps) } ?: 0L).toFloat()
    val peakTarget = max(rawPeak, 64f * 1024f)
    val peak = animateFloatAsState(peakTarget, tween(900), label = "peak")
    val latestTotal = (samples.lastOrNull()?.total ?: 0L).toFloat()
    val energy = animateFloatAsState(
        targetValue = if (isRunning) normalize(latestTotal, peakTarget) else 0f,
        animationSpec = tween(700),
        label = "energy"
    )

    Canvas(modifier = modifier.clipToBounds()) {
        val w = size.width
        val h = size.height
        val liveValue = live.value
        val top = h * 0.48f
        val bottom = h - 6.dp.toPx()
        val chartHeight = bottom - top
        val energyValue = energy.value

        ambientWave(
            color = lerp(idleColor, downloadColor, liveValue),
            phase = phaseA.value,
            baseline = bottom - chartHeight * 0.30f,
            amplitude = chartHeight * (0.06f + 0.10f * energyValue),
            cycles = 1.6f,
            alpha = 0.12f + 0.10f * liveValue
        )
        ambientWave(
            color = lerp(idleColor, uploadColor, liveValue),
            phase = -phaseB.value,
            baseline = bottom - chartHeight * 0.22f,
            amplitude = chartHeight * (0.05f + 0.08f * energyValue),
            cycles = 2.4f,
            alpha = 0.09f + 0.08f * liveValue
        )

        if (liveValue > 0.02f) {
            val stepX = w / (TrafficMonitor.MAX_SAMPLES - 1)
            val peakValue = peak.value

            fun points(selector: (SpeedSample) -> Long): List<Offset> {
                val missing = max(0, TrafficMonitor.MAX_SAMPLES + 1 - samples.size)
                val values = List(missing) { 0L } + samples.map(selector)
                val n = values.size
                return values.mapIndexed { i, value ->
                    val x = w + stepX - (n - 1 - i) * stepX - slide.value * stepX
                    val y = bottom - normalize(value.toFloat(), peakValue) * chartHeight * 0.90f
                    Offset(x, y)
                }
            }

            val pulseValue = 0.65f + 0.35f * sin(pulse.value)
            drawCurve(points { it.uploadBps }, uploadColor, top, bottom, liveValue, pulseValue)
            drawCurve(points { it.downloadBps }, downloadColor, top, bottom, liveValue, pulseValue)
        }
    }
}

private fun DrawScope.ambientWave(
    color: Color,
    phase: Float,
    baseline: Float,
    amplitude: Float,
    cycles: Float,
    alpha: Float
) {
    val steps = 56
    val path = Path()
    for (i in 0..steps) {
        val fraction = i.toFloat() / steps
        val x = size.width * fraction
        val y = baseline + amplitude * sin(cycles * TWO_PI * fraction + phase)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.lineTo(size.width, size.height)
    path.lineTo(0f, size.height)
    path.close()
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            startY = baseline - amplitude,
            endY = size.height
        )
    )
}

private fun DrawScope.drawCurve(
    points: List<Offset>,
    color: Color,
    top: Float,
    bottom: Float,
    live: Float,
    pulse: Float
) {
    if (points.size < 2) return
    val line = smoothPath(points)

    val fill = Path().apply {
        addPath(line)
        lineTo(points.last().x, bottom)
        lineTo(points.first().x, bottom)
        close()
    }
    drawPath(
        path = fill,
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = 0.24f * live), Color.Transparent),
            startY = top,
            endY = bottom
        )
    )

    drawPath(line, color.copy(alpha = 0.14f * live), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(line, color.copy(alpha = live), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

    drawHead(line, color, pulse, live)
}

private fun DrawScope.drawHead(path: Path, color: Color, pulse: Float, live: Float) {
    val measure = PathMeasure()
    measure.setPath(path, false)
    val length = measure.length
    if (length <= 0f) return
    var low = 0f
    var high = length
    repeat(14) {
        val mid = (low + high) / 2f
        if (measure.getPosition(mid).x < size.width) low = mid else high = mid
    }
    val position = measure.getPosition(low)
    drawCircle(color.copy(alpha = 0.18f * live * pulse), 10.dp.toPx(), position)
    drawCircle(color.copy(alpha = 0.40f * live), 5.dp.toPx(), position)
    drawCircle(Color.White.copy(alpha = 0.95f * live), 2.5.dp.toPx(), position)
}

private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    path.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        val previous = points[i - 1]
        val current = points[i]
        val controlX = (previous.x + current.x) / 2f
        path.cubicTo(controlX, previous.y, controlX, current.y, current.x, current.y)
    }
    return path
}

private fun normalize(value: Float, peak: Float): Float {
    val reference = 4096f
    return (ln(1f + value / reference) / ln(1f + peak / reference)).coerceIn(0f, 1f)
}

fun formatSpeed(bytesPerSecond: Long): String {
    val v = bytesPerSecond.coerceAtLeast(0L)
    return when {
        v < 1024L -> "$v B/s"
        v < 1024L * 1024L -> String.format(Locale.US, "%.1f KB/s", v / 1024.0)
        v < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB/s", v / 1048576.0)
        else -> String.format(Locale.US, "%.2f GB/s", v / 1073741824.0)
    }
}

fun formatBytes(bytes: Long): String {
    val v = bytes.coerceAtLeast(0L)
    return when {
        v < 1024L -> "$v B"
        v < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", v / 1024.0)
        v < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", v / 1048576.0)
        else -> String.format(Locale.US, "%.2f GB", v / 1073741824.0)
    }
}
