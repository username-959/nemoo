package com.v2ray.ang.ui.main

import android.graphics.Bitmap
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.compose.HydraBorderLight
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.LocalDarkTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val IDLE_SPIN_DEG_PER_SEC = 7f
private const val CONNECTING_SPIN_DEG_PER_SEC = 140f
private const val SPHERE_TEX_SIZE = 220
private const val TILT_LAT_DEG = 24f

/**
 * Fast real-time 3D orthographic sphere renderer using a precomputed per-pixel LUT.
 * Maps a flat equirectangular earth texture onto a true 3D sphere with Lambertian shading,
 * limb darkening, and atmospheric rim lighting at 60fps with minimal CPU overhead.
 */
private class SphereRenderer(sourceBitmap: Bitmap) {
    private val srcW = sourceBitmap.width
    private val srcH = sourceBitmap.height
    private val srcPixels = IntArray(srcW * srcH).also {
        sourceBitmap.getPixels(it, 0, srcW, 0, 0, srcW, srcH)
    }

    private val size = SPHERE_TEX_SIZE
    private val outPixels = IntArray(size * size)
    private val outBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)

    // Precomputed LUT for each pixel inside the unit disk
    private val validIndices: IntArray
    private val lonOffsetRad: FloatArray
    private val srcRowOffset: IntArray
    private val lightFactor: FloatArray
    private val rimAlpha: FloatArray

    init {
        val half = size / 2f
        val invR = 1f / half
        val tiltRad = TILT_LAT_DEG * (PI / 180.0)
        val sinTilt = sin(tiltRad)
        val cosTilt = cos(tiltRad)

        // Directional light from upper-left-front
        val lx = -0.38
        val ly = -0.35
        val lz = 0.85

        val idxList = ArrayList<Int>(size * size)
        val lonList = ArrayList<Float>(size * size)
        val rowList = ArrayList<Int>(size * size)
        val lightList = ArrayList<Float>(size * size)
        val rimList = ArrayList<Float>(size * size)

        for (py in 0 until size) {
            val ny = (py + 0.5f - half) * invR
            for (px in 0 until size) {
                val nx = (px + 0.5f - half) * invR
                val r2 = nx * nx + ny * ny
                if (r2 <= 1.0f) {
                    val nz = sqrt(1.0 - r2)
                    // Orthographic inverse with latitude tilt
                    val yUp = -ny.toDouble()
                    val lat = asin((yUp * cosTilt + nz * sinTilt).coerceIn(-1.0, 1.0))
                    val dLon = atan2(nx.toDouble(), nz * cosTilt - yUp * sinTilt)

                    val v = ((0.5 - lat / PI) * (srcH - 1)).roundToInt().coerceIn(0, srcH - 1)

                    // 3D diffuse lighting + ambient
                    val dot = (nx * lx + ny * ly + nz * lz).coerceIn(0.0, 1.0)
                    val limb = (0.45 + 0.55 * sqrt(nz)).coerceIn(0.0, 1.0)
                    val shade = ((0.38 + 0.68 * dot) * limb).toFloat().coerceIn(0.22f, 1.12f)

                    // Subtle atmospheric blue-teal rim near edges
                    val edge = (1.0 - nz).coerceIn(0.0, 1.0)
                    val rim = (edge * edge * edge * 0.55).toFloat()

                    idxList.add(py * size + px)
                    lonList.add(dLon.toFloat())
                    rowList.add(v * srcW)
                    lightList.add(shade)
                    rimList.add(rim)
                }
            }
        }

        validIndices = idxList.toIntArray()
        lonOffsetRad = lonList.toFloatArray()
        srcRowOffset = rowList.toIntArray()
        lightFactor = lightList.toFloatArray()
        rimAlpha = rimList.toFloatArray()
    }

    fun render(centerLonDeg: Float): ImageBitmap {
        val centerLonRad = centerLonDeg * (PI / 180.0).toFloat()
        val invTwoPi = (1.0 / (2.0 * PI)).toFloat()
        val count = validIndices.size

        for (i in 0 until count) {
            var lon = centerLonRad + lonOffsetRad[i]
            // Normalize to [-PI, PI]
            var u = (lon * invTwoPi + 0.5f) % 1f
            if (u < 0f) u += 1f
            val sx = (u * (srcW - 1)).toInt()
            val argb = srcPixels[srcRowOffset[i] + sx]

            val shade = lightFactor[i]
            val rim = rimAlpha[i]

            var r = (((argb ushr 16) and 0xFF) * shade).toInt()
            var g = (((argb ushr 8) and 0xFF) * shade).toInt()
            var b = ((argb and 0xFF) * shade).toInt()

            if (rim > 0.01f) {
                r = (r + (45 - r) * rim).toInt()
                g = (g + (205 - g) * rim).toInt()
                b = (b + (225 - b) * rim).toInt()
            }

            val cr = r.coerceIn(0, 255)
            val cg = g.coerceIn(0, 255)
            val cb = b.coerceIn(0, 255)
            outPixels[validIndices[i]] = (0xFF shl 24) or (cr shl 16) or (cg shl 8) or cb
        }

        outBitmap.setPixels(outPixels, 0, size, 0, 0, size, size)
        return outBitmap.asImageBitmap()
    }

    /** Projects a geographic (lat, lon) onto the 2D unit circle of the tilted sphere. */
    fun projectPoint(latDeg: Float, lonDeg: Float, centerLonDeg: Float): Offset? {
        val lat = latDeg * (PI / 180.0)
        val dLon = (lonDeg - centerLonDeg) * (PI / 180.0)
        val tilt = TILT_LAT_DEG * (PI / 180.0)

        val cosLat = cos(lat)
        val sinLat = sin(lat)
        val cosTilt = cos(tilt)
        val sinTilt = sin(tilt)

        val x = cosLat * sin(dLon)
        val yUp = cosTilt * sinLat - sinTilt * cosLat * cos(dLon)
        val z = sinTilt * sinLat + cosTilt * cosLat * cos(dLon)

        if (z < 0.0) return null
        return Offset(x.toFloat(), (-yUp).toFloat())
    }
}

@Composable
fun HydraGlobe(
    isRunning: Boolean,
    connecting: Boolean,
    target: GeoPoint?,
    pinLabel: String?,
    modifier: Modifier = Modifier
) {
    val earth: ImageBitmap = ImageBitmap.imageResource(R.drawable.earth_map)
    val renderer = remember(earth) { SphereRenderer(earth.asAndroidBitmap()) }
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val darkTheme = LocalDarkTheme.current
    val accent = HydraTeal
    val chipFill = if (darkTheme) Color(0xEE0F1C30) else Color(0xF5FFFFFF)
    val chipBorder = if (darkTheme) Color(0xFF284366) else HydraBorderLight
    val chipText = colors.onSurface

    var rotation by remember { mutableFloatStateOf(15f) }
    val route = remember { Animatable(0f) }
    val settled = isRunning && !connecting && target != null

    LaunchedEffect(settled, connecting, target?.countryCode) {
        route.snapTo(0f)
        if (settled && target != null) {
            val start = rotation
            val delta = ((target.lon - start + 540f) % 360f + 360f) % 360f - 180f + 360f
            coroutineScope {
                launch {
                    Animatable(0f).animateTo(1f, tween(2000, easing = LinearOutSlowInEasing)) {
                        rotation = start + delta * value
                    }
                }
                launch {
                    delay(1300)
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

    val sphereBitmap = renderer.render(rotation)

    Canvas(modifier = modifier) {
        val diameter = size.minDimension * 0.78f
        val radius = diameter / 2f
        val c = center

        // Outer soft atmospheric halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = if (darkTheme) 0.28f else 0.20f),
                    Color.Transparent
                ),
                center = c,
                radius = radius * 1.32f
            ),
            radius = radius * 1.32f,
            center = c
        )

        // Compass tick ring around the globe
        val tickInner = radius * 1.07f
        val tickOuter = radius * 1.13f
        val tickColor = if (darkTheme) Color(0xFF47698E).copy(alpha = 0.55f) else Color(0xFF94A3B8).copy(alpha = 0.55f)
        for (deg in 0 until 360 step 5) {
            val rad = deg * (PI / 180.0)
            val isMajor = deg % 30 == 0
            val lenOuter = if (isMajor) tickOuter + 2.dp.toPx() else tickOuter
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            drawLine(
                color = if (isMajor) accent.copy(alpha = 0.55f) else tickColor,
                start = Offset(c.x + tickInner * cosA, c.y + tickInner * sinA),
                end = Offset(c.x + lenOuter * cosA, c.y + lenOuter * sinA),
                strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Subtle outer orbital arcs
        val orbitR = radius * 1.21f
        val orbitTopLeft = Offset(c.x - orbitR, c.y - orbitR)
        val orbitSize = Size(orbitR * 2f, orbitR * 2f)
        val orbitStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = accent.copy(alpha = 0.35f),
            startAngle = -70f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = orbitTopLeft,
            size = orbitSize,
            style = orbitStroke
        )
        drawArc(
            color = accent.copy(alpha = 0.35f),
            startAngle = 155f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = orbitTopLeft,
            size = orbitSize,
            style = orbitStroke
        )

        // 3D Orthographic Sphere Bitmap
        drawImage(
            image = sphereBitmap,
            dstOffset = IntOffset((c.x - radius).roundToInt(), (c.y - radius).roundToInt()),
            dstSize = IntSize(diameter.roundToInt(), diameter.roundToInt())
        )

        // Subtle specular sheen & crisp rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x38FFFFFF), Color.Transparent),
                center = Offset(c.x - radius * 0.35f, c.y - radius * 0.38f),
                radius = radius * 0.72f
            ),
            radius = radius,
            center = c
        )
        drawCircle(
            color = accent.copy(alpha = 0.45f),
            radius = radius,
            center = c,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Glowing 3D route arc & destination pin
        if (settled && target != null) {
            val projected = renderer.projectPoint(target.lat, target.lon, rotation)
            val pin = if (projected != null) {
                Offset(
                    c.x + projected.x * radius,
                    (c.y + projected.y * radius).coerceIn(c.y - radius * 0.75f, c.y + radius * 0.45f)
                )
            } else {
                Offset(c.x, c.y - radius * 0.25f)
            }

            val full = Path().apply {
                moveTo(c.x - radius * 0.92f, c.y - radius * 0.30f)
                quadraticTo(c.x - radius * 0.35f, pin.y - radius * 0.65f, pin.x, pin.y)
            }
            val partial = Path()
            PathMeasure().apply {
                setPath(full, false)
                getSegment(0f, length * route.value, partial, true)
            }

            // Soft glow under the route arc
            drawPath(
                path = partial,
                brush = Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.35f), HydraOrange.copy(alpha = 0.35f)),
                    c.x - radius,
                    pin.x
                ),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            // Crisp route arc
            drawPath(
                path = partial,
                brush = Brush.horizontalGradient(listOf(accent, HydraOrange), c.x - radius, pin.x),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Pulsing destination pin
            drawCircle(accent.copy(alpha = (1f - pulse) * 0.75f), 7.dp.toPx() + pulse * 18.dp.toPx(), pin)
            drawCircle(Color.White, 6.5.dp.toPx(), pin)
            drawCircle(HydraOrange, 4.dp.toPx(), pin)

            // Floating Server Chip
            if (route.value > 0.85f && !pinLabel.isNullOrBlank()) {
                val label = measurer.measure(
                    text = pinLabel,
                    style = TextStyle(
                        color = chipText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = (size.width * 0.58f).toInt())
                )
                val padX = 11.dp.toPx()
                val padY = 5.dp.toPx()
                val chipW = label.size.width + 2 * padX
                val chipH = label.size.height + 2 * padY
                val chipX = (pin.x - chipW / 2f).coerceIn(8.dp.toPx(), size.width - chipW - 8.dp.toPx())
                val chipY = (pin.y - chipH - 14.dp.toPx()).coerceAtLeast(6.dp.toPx())

                drawRoundRect(
                    color = chipFill,
                    topLeft = Offset(chipX, chipY),
                    size = Size(chipW, chipH),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )
                drawRoundRect(
                    color = chipBorder,
                    topLeft = Offset(chipX, chipY),
                    size = Size(chipW, chipH),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawText(label, topLeft = Offset(chipX + padX, chipY + padY))
            }
        }
    }
}
