package com.v2ray.ang.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.ui.compose.HydraBorderLight
import com.v2ray.ang.ui.compose.HydraIndigo
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.LocalDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HydraSplashOverlay() {
    val darkTheme = LocalDarkTheme.current

    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }
    val cardAlpha = remember { Animatable(0f) }
    val cardOffsetY = remember { Animatable(28f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            delay(180)
            launch { textAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
            launch { textOffsetY.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
        }
        launch {
            delay(320)
            launch { cardAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
            launch { cardOffsetY.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
        }
        launch {
            delay(220)
            progress.animateTo(0.68f, tween(950, easing = FastOutSlowInEasing))
            progress.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "hydraSplash")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val nodePulse by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nodePulse"
    )
    val packetTravel by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "packetTravel"
    )
    val shimmerShift by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )

    val bgBrush = if (darkTheme) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF06131F),
                Color(0xFF0A1220),
                Color(0xFF101930)
            ),
            start = Offset(0f, 0f),
            end = Offset(1100f, 2200f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFEEFAF7),
                Color(0xFFF8FBFF),
                Color(0xFFEEF3FD)
            ),
            start = Offset(0f, 0f),
            end = Offset(1100f, 2200f)
        )
    }

    val titleColor = if (darkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val taglineColor = if (darkTheme) Color(0xFF94A3B8) else Color(0xFF5A6B82)
    val subTaglineColor = if (darkTheme) Color(0xFF7B8FA6) else Color(0xFF64748B)
    val cardColor = if (darkTheme) Color(0xFF0F1C30) else Color.White
    val cardBorderColor = if (darkTheme) Color(0xFF1F3454) else HydraBorderLight
    val trackColor = if (darkTheme) Color(0xFF1B2B45) else Color(0xFFE6ECF4)
    val statusTextColor = if (darkTheme) Color(0xFFCBD5E1) else Color(0xFF334155)
    val versionColor = if (darkTheme) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        SplashNetworkBackground(
            darkTheme = darkTheme,
            nodePulse = nodePulse,
            packetTravel = packetTravel,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1.15f))

            Box(
                modifier = Modifier
                    .size(210.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        translationY = floatY
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    HydraIndigo.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                                    HydraTeal.copy(alpha = if (darkTheme) 0.14f else 0.08f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Image(
                    painter = painterResource(R.drawable.logo_hydra),
                    contentDescription = null,
                    modifier = Modifier.size(168.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor,
                                letterSpacing = 1.5.sp
                            )
                        ) {
                            append("HYDRA")
                        }
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Light,
                                color = titleColor,
                                letterSpacing = 1.5.sp
                            )
                        ) {
                            append("VPN")
                        }
                    },
                    fontSize = 38.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "FAST",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        color = taglineColor
                    )
                    Text(
                        text = "  •  ",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = HydraTeal
                    )
                    Text(
                        text = "SECURE",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        color = taglineColor
                    )
                    Text(
                        text = "  •  ",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = HydraOrange
                    )
                    Text(
                        text = "BORDERLESS",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        color = taglineColor
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "SECURE MULTI-NODE TUNNEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.3.sp,
                    color = subTaglineColor
                )
            }

            Spacer(modifier = Modifier.weight(1.1f))

            val cardShape = RoundedCornerShape(16.dp)
            Surface(
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = cardAlpha.value
                        translationY = cardOffsetY.value
                    }
                    .then(
                        if (darkTheme) Modifier
                        else Modifier.shadow(
                            elevation = 14.dp,
                            shape = cardShape,
                            ambientColor = Color(0xFF1E293B).copy(alpha = 0.10f),
                            spotColor = Color(0xFF1E293B).copy(alpha = 0.12f)
                        )
                    )
                    .clip(cardShape)
                    .border(1.dp, cardBorderColor, cardShape),
                color = cardColor,
                shape = cardShape
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(trackColor)
                    ) {
                        val fraction = progress.value.coerceIn(0.06f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            HydraOrange,
                                            Color(0xFFEB5E6E),
                                            Color(0xFF9364E8),
                                            HydraTeal
                                        )
                                    )
                                )
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val highlightX = size.width * shimmerShift
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.42f),
                                            Color.Transparent
                                        ),
                                        startX = highlightX - size.width * 0.28f,
                                        endX = highlightX + size.width * 0.28f
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Connecting to secure network...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = cardAlpha.value }
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = versionColor
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "POWERED BY HYDRA SECURE PROTOCOL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.2.sp,
                    color = subTaglineColor
                )
            }
        }
    }
}

@Composable
private fun SplashNetworkBackground(
    darkTheme: Boolean,
    nodePulse: Float,
    packetTravel: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val lineColor = if (darkTheme) {
            Color(0xFF334E73).copy(alpha = 0.45f)
        } else {
            Color(0xFFCBD5E1).copy(alpha = 0.62f)
        }
        val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)

        val curveTop1 = Path().apply {
            moveTo(w * 0.72f, -h * 0.02f)
            cubicTo(w * 0.65f, h * 0.14f, w * 0.78f, h * 0.22f, w * 1.05f, h * 0.26f)
        }
        val curveTop2 = Path().apply {
            moveTo(w * 0.62f, h * 0.08f)
            cubicTo(w * 0.74f, h * 0.16f, w * 0.88f, h * 0.26f, w * 0.76f, h * 0.38f)
        }
        val curveTop3 = Path().apply {
            moveTo(w * 0.50f, h * 0.15f)
            cubicTo(w * 0.70f, h * 0.17f, w * 0.86f, h * 0.24f, w * 1.05f, h * 0.34f)
        }

        val curveBot1 = Path().apply {
            moveTo(-w * 0.04f, h * 0.54f)
            cubicTo(w * 0.10f, h * 0.72f, w * 0.30f, h * 0.76f, w * 0.52f, h * 0.66f)
        }
        val curveBot2 = Path().apply {
            moveTo(-w * 0.04f, h * 0.68f)
            cubicTo(w * 0.20f, h * 0.71f, w * 0.36f, h * 0.84f, w * 0.26f, h * 1.04f)
        }
        val curveBot3 = Path().apply {
            moveTo(w * 0.19f, h * 0.70f)
            cubicTo(w * 0.36f, h * 0.80f, w * 0.44f, h * 0.90f, w * 0.44f, h * 1.04f)
        }

        val paths = listOf(curveTop1, curveTop2, curveTop3, curveBot1, curveBot2, curveBot3)
        paths.forEach { drawPath(it, color = lineColor, style = stroke) }

        val measure = PathMeasure()
        val pulsePaths = listOf(
            curveTop1 to HydraTeal,
            curveBot1 to HydraOrange,
            curveBot2 to HydraIndigo
        )
        pulsePaths.forEachIndexed { idx, (path, color) ->
            measure.setPath(path, false)
            val len = measure.length
            if (len > 0f) {
                val t = (packetTravel + idx * 0.33f) % 1f
                val pos = measure.getPosition(len * t)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.45f), Color.Transparent),
                        center = pos,
                        radius = 12.dp.toPx()
                    ),
                    radius = 12.dp.toPx(),
                    center = pos
                )
                drawCircle(color = color, radius = 2.4.dp.toPx(), center = pos)
            }
        }

        data class NodeSpec(val x: Float, val y: Float, val radiusDp: Float, val coreColor: Color, val haloColor: Color)

        val nodes = listOf(
            NodeSpec(0.62f, 0.08f, 4.2f, Color(0xFF7C5CE6), HydraOrange),
            NodeSpec(0.79f, 0.21f, 6.2f, HydraTeal, HydraOrange),
            NodeSpec(0.81f, 0.35f, 4.2f, HydraTeal, HydraTeal),
            NodeSpec(0.19f, 0.70f, 6.4f, Color(0xFF7C5CE6), HydraOrange),
            NodeSpec(0.37f, 0.72f, 3.6f, HydraOrange, HydraOrange)
        )

        nodes.forEach { node ->
            val center = Offset(w * node.x, h * node.y)
            val r = node.radiusDp.dp.toPx()
            val haloR = r * 2.8f * nodePulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        node.haloColor.copy(alpha = if (darkTheme) 0.36f else 0.28f),
                        node.haloColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloR
                ),
                radius = haloR,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(node.coreColor, node.haloColor),
                    start = Offset(center.x - r, center.y - r),
                    end = Offset(center.x + r, center.y + r)
                ),
                radius = r,
                center = center
            )
        }
    }
}
