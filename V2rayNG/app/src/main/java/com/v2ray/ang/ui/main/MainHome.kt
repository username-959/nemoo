package com.v2ray.ang.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.compose.GlassCard

/**
 * Home tab: app name on top, a big glowing power button, the connection status, a live speed
 * card with a moving wave, and a "Select Server" card at the bottom.
 * Tapping the status text while connected tests the current server.
 */
@Composable
fun MainHome(
    isRunning: Boolean,
    statusText: String,
    onMenuClick: () -> Unit,
    onTogglePower: () -> Unit,
    onTestConnection: () -> Unit,
    onSelectServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    // On short screens the power button and the speed card get a little smaller so everything fits.
    val compact = LocalConfiguration.current.screenHeightDp < 760

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_menu_24dp),
                    contentDescription = stringResource(R.string.acc_open_menu)
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 4.sp)
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.weight(1f))

        PowerButton(
            isRunning = isRunning,
            onClick = onTogglePower,
            outerSize = if (compact) 200.dp else 230.dp
        )

        Spacer(modifier = Modifier.height(if (compact) 16.dp else 28.dp))

        Crossfade(
            targetState = isRunning,
            animationSpec = tween(500),
            label = "statusTitle"
        ) { running ->
            Text(
                text = if (running) "Connected" else "Disconnected",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isRunning) statusText else "Tap to connect",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .then(if (isRunning) Modifier.clickable(onClick = onTestConnection) else Modifier)
        )

        Spacer(modifier = Modifier.weight(1f))

        LiveTrafficCard(
            isRunning = isRunning,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            height = if (compact) 124.dp else 150.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            onClick = onSelectServer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlobeIcon(color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "Select Server",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "\u203A",
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Big round power button. While connected the ring lights up, the glow pulses and two rings
 * spread outward like a signal. The button also shrinks slightly while pressed and gives a
 * short vibration on tap.
 */
@Composable
fun PowerButton(
    isRunning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outerSize: Dp = 230.dp
) {
    val accent = MaterialTheme.colorScheme.secondary
    val idle = MaterialTheme.colorScheme.outline
    val ringColor by animateColorAsState(
        targetValue = if (isRunning) accent else idle,
        animationSpec = tween(500),
        label = "powerRing"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isRunning) 0.55f else 0.16f,
        animationSpec = tween(600),
        label = "powerGlow"
    )
    val transition = rememberInfiniteTransition(label = "power")
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "powerPulse"
    )
    val rippleA = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "rippleA"
    )
    val rippleB = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            initialStartOffset = StartOffset(1300)
        ),
        label = "rippleB"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "powerPress"
    )
    val haptic = LocalHapticFeedback.current
    val description = stringResource(if (isRunning) R.string.acc_stop else R.string.acc_start)

    val innerSize = outerSize * 0.74f

    Box(
        modifier = modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        // Soft glow behind the button
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val s = if (isRunning) pulseScale else 1f
                    scaleX = s
                    scaleY = s
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        // Rings spreading outward while connected
        if (isRunning) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inner = innerSize.toPx() / 2f
                val outer = size.minDimension / 2f
                listOf(rippleA.value, rippleB.value).forEach { t ->
                    val radius = inner + (outer - inner) * t
                    val alpha = (1f - t) * (1f - t) * 0.5f
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = radius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // The button itself
        Box(
            modifier = Modifier
                .size(innerSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0F1B30), Color(0xFF060C18))
                    )
                )
                .border(3.dp, ringColor, CircleShape)
                .semantics { contentDescription = description }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            PowerGlyph(
                color = ringColor,
                modifier = Modifier.size(innerSize * 0.376f)
            )
        }
    }
}

/** The classic power symbol: an open ring with a short line at the top. */
@Composable
private fun PowerGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.09f
        val radius = size.minDimension / 2f - strokeWidth
        val c = center
        drawArc(
            color = color,
            startAngle = -50f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(c.x - radius, c.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        drawLine(
            color = color,
            start = Offset(c.x, c.y - radius),
            end = Offset(c.x, c.y - radius * 0.1f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun GlobeIcon(color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val sw = 1.8.dp.toPx()
        val stroke = Stroke(width = sw)
        val r = size.minDimension / 2f - sw
        drawCircle(color = color, radius = r, style = stroke)
        drawOval(
            color = color,
            topLeft = Offset(center.x - r * 0.45f, center.y - r),
            size = Size(r * 0.9f, r * 2f),
            style = stroke
        )
        drawLine(
            color = color,
            start = Offset(center.x - r, center.y),
            end = Offset(center.x + r, center.y),
            strokeWidth = sw
        )
    }
}
