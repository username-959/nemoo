package com.v2ray.ang.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val IDLE_SPIN_DEG_PER_SEC = 6f
private const val CONNECTING_SPIN_DEG_PER_SEC = 150f
private val RouteStartColor = Color(0xFFFF5A36)

/**
 * Home globe. Idle: turns slowly. Connecting: spins fast. Connected: slows down and stops with
 * [target] in the middle, a pulsing pin and [pinLabel] appear, and a route arc is drawn to it.
 * Without a known [target] the globe keeps its slow turn. The size comes from [modifier].
 */
@Composable
fun HydraGlobe(
    isRunning: Boolean,
    connecting: Boolean,
    target: GeoPoint?,
    pinLabel: String?,
    modifier: Modifier = Modifier
) {
    val earth: ImageBitmap = ImageBitmap.imageResource(R.drawable.earth_map)
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val accent = colors.secondary
    val chipFill = colors.surface
    val chipText = colors.onSurface

    // Longitude (degrees) currently facing the viewer.
    var rotation by remember { mutableFloatStateOf(0f) }
    val route = remember { Animatable(0f) }
    val settled = isRunning && !connecting && target != null

    LaunchedEffect(settled, connecting, target?.countryCode) {
        route.snapTo(0f)
        if (settled && target != null) {
            val start = rotation
            // Shortest way to the target plus one extra turn, so the spin slows down instead of jumping.
            val delta = ((target.lon - start + 540f) % 360f + 360f) % 360f - 180f + 360f
            coroutineScope {
                launch {
                    Animatable(0f).animateTo(1f, tween(2200, easing = LinearOutSlowInEasing)) {
                        rotation = start + delta * value
                    }
                }
                launch {
                    delay(1500)
                    route.animateTo(1f, tween(900))
                }
            }
        } else {
            val speed = if (connecting) CONNECTING_SPIN_DEG_PER_SEC else IDLE_SPIN_DEG_PER_SEC
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                rotation = (rotation + (now - last) / 1_000_000_000f * speed) % 360f
                last = now
            }
        }
    }

    val pulse by rememberInfiniteTransition(label = "pinPulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
        label = "pinPulseValue"
    )

    Canvas(modifier = modifier) {
        val diameter = size.minDimension * 0.84f
        val radius = diameter / 2f
        val c = center

        // Soft glow and a thin ring around the planet.
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent), c, radius * 1.3f),
            radius = radius * 1.3f,
            center = c
        )
        drawCircle(accent.copy(alpha = 0.25f), radius * 1.07f, c, style = Stroke(1.5.dp.toPx()))

        clipPath(Path().apply { addOval(Rect(c, radius)) }) {
            // Ocean behind the map, in case the texture does not cover everything.
            drawRect(
                brush = Brush.radialGradient(listOf(Color(0xFF2B6CB0), Color(0xFF0B2A57)), c, radius),
                topLeft = Offset(c.x - radius, c.y - radius),
                size = Size(diameter, diameter)
            )
            // The map is a flat 2:1 picture slid sideways by the longitude and repeated for the wrap-around.
            val mapWidth = diameter * 2f
            val turn = ((rotation % 360f) + 360f) % 360f
            val left = c.x + (-180f - turn) / 360f * mapWidth
            for (copy in -1..1) {
                drawImage(
                    image = earth,
                    dstOffset = IntOffset((left + copy * mapWidth).roundToInt(), (c.y - radius).roundToInt()),
                    dstSize = IntSize(mapWidth.roundToInt(), diameter.roundToInt())
                )
            }
            // Dark edge and a highlight so the flat map reads as a ball.
            drawRect(
                brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    0.7f to Color.Transparent,
                    1f to Color(0xAA001030),
                    center = c,
                    radius = radius
                ),
                topLeft = Offset(c.x - radius, c.y - radius),
                size = Size(diameter, diameter)
            )
            drawRect(
                brush = Brush.radialGradient(
                    listOf(Color(0x55FFFFFF), Color.Transparent),
                    Offset(c.x - radius * 0.35f, c.y - radius * 0.4f),
                    radius * 0.8f
                ),
                topLeft = Offset(c.x - radius, c.y - radius),
                size = Size(diameter, diameter)
            )
        }
        drawCircle(accent.copy(alpha = 0.4f), radius, c, style = Stroke(2.dp.toPx()))

        if (settled && target != null) {
            val pin = Offset(
                c.x,
                (c.y - target.lat / 180f * diameter).coerceIn(c.y - radius * 0.8f, c.y + radius * 0.8f)
            )
            // Route from the left edge of the planet to the pin, drawn progressively.
            val full = Path().apply {
                moveTo(c.x - radius * 1.05f, c.y - radius * 0.15f)
                quadraticTo(c.x - radius * 0.5f, pin.y - radius * 0.75f, pin.x, pin.y)
            }
            val partial = Path()
            PathMeasure().apply {
                setPath(full, false)
                getSegment(0f, length * route.value, partial, true)
            }
            drawPath(
                path = partial,
                brush = Brush.horizontalGradient(listOf(RouteStartColor, accent), c.x - radius, pin.x),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
            // Pulsing pin.
            drawCircle(accent.copy(alpha = 1f - pulse), 8.dp.toPx() + pulse * 22.dp.toPx(), pin)
            drawCircle(Color.White, 7.dp.toPx(), pin)
            drawCircle(RouteStartColor, 4.5.dp.toPx(), pin)

            if (route.value > 0.9f && !pinLabel.isNullOrBlank()) {
                val label = measurer.measure(
                    text = pinLabel,
                    style = TextStyle(color = chipText, fontSize = 11.sp),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = (size.width * 0.6f).toInt())
                )
                val padX = 10.dp.toPx()
                val padY = 5.dp.toPx()
                val topLeft = Offset(pin.x - label.size.width / 2f, pin.y - 36.dp.toPx())
                drawRoundRect(
                    color = chipFill,
                    topLeft = Offset(topLeft.x - padX, topLeft.y - padY),
                    size = Size(label.size.width + 2 * padX, label.size.height + 2 * padY),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )
                drawText(label, topLeft = topLeft)
            }
        }
    }
}
