package com.v2ray.ang.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.compose.GlassCard
import com.v2ray.ang.ui.compose.LocalDarkTheme

/**
 * Home tab: logo and app name on top, an optional "config found in clipboard" card, the globe with
 * the glowing power button on it, the connection status with a running timer, a live speed card
 * with a moving wave, and a server card at the bottom that shows the selected config.
 * The globe turns to the selected server's country when connected (see [CountryCoordinates]).
 * Tapping the status text while connected tests the current server.
 */
@Composable
fun MainHome(
    isRunning: Boolean,
    connecting: Boolean,
    statusText: String,
    serverName: String?,
    connectedSince: Long,
    clipboardOffer: ClipboardOffer?,
    onClipboardAdd: () -> Unit,
    onClipboardDismiss: () -> Unit,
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
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_hydra),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 3.sp)
                )
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        AnimatedVisibility(visible = clipboardOffer != null) {
            if (clipboardOffer != null) {
                ClipboardCard(
                    count = clipboardOffer.count,
                    onAdd = onClipboardAdd,
                    onDismiss = onClipboardDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val globeSize = if (compact) 250.dp else 300.dp
            val buttonSize = if (compact) 128.dp else 144.dp
            val geo = remember(serverName) { CountryCoordinates.fromRemarks(serverName) }

            // The power button sits on the lower edge of the globe.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(globeSize + buttonSize * 0.35f),
                contentAlignment = Alignment.TopCenter
            ) {
                HydraGlobe(
                    isRunning = isRunning,
                    connecting = connecting,
                    target = geo,
                    pinLabel = serverName,
                    modifier = Modifier.size(globeSize)
                )
                PowerButton(
                    isRunning = isRunning,
                    connecting = connecting,
                    onClick = onTogglePower,
                    outerSize = buttonSize,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 8.dp else 12.dp))

            // 0 = disconnected, 1 = connecting, 2 = connected
            val stateCode = when {
                connecting -> 1
                isRunning -> 2
                else -> 0
            }
            Crossfade(
                targetState = stateCode,
                animationSpec = tween(500),
                label = "statusTitle"
            ) { code ->
                Text(
                    text = when (code) {
                        1 -> "Connecting..."
                        2 -> "Connected"
                        else -> "Disconnected"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            AnimatedVisibility(visible = isRunning && !connecting) {
                ConnectionTimer(
                    connectedSince = connectedSince,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    connecting -> "Please wait"
                    isRunning -> statusText
                    else -> "Tap to connect"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .then(
                        if (isRunning && !connecting) Modifier.clickable(onClick = onTestConnection)
                        else Modifier
                    )
            )

            Spacer(modifier = Modifier.height(if (compact) 12.dp else 20.dp))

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
                    .padding(bottom = 12.dp)
                    .animateContentSize(),
                onClick = onSelectServer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlobeIcon(color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = serverName?.takeIf { it.isNotBlank() } ?: "Select Server",
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!serverName.isNullOrBlank()) {
                            Text(
                                text = "Tap to change server",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "\u203A",
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Big round power button. While connecting a bright arc spins around the ring; while connected
 * the ring lights up, the glow pulses and two rings spread outward like a signal. The button
 * shrinks slightly while pressed and gives a short vibration on tap.
 */
@Composable
fun PowerButton(
    isRunning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    connecting: Boolean = false,
    outerSize: Dp = 230.dp
) {
    val accent = MaterialTheme.colorScheme.secondary
    val idle = MaterialTheme.colorScheme.outline
    val lit = isRunning || connecting
    val ringColor by animateColorAsState(
        targetValue = if (lit) accent else idle,
        animationSpec = tween(500),
        label = "powerRing"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = when {
            isRunning -> 0.55f
            connecting -> 0.38f
            else -> 0.16f
        },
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
    val spin = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "spin"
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
    val darkTheme = LocalDarkTheme.current
    val buttonFill = if (darkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF0F1B30), Color(0xFF060C18)))
    } else {
        Brush.verticalGradient(listOf(Color.White, Color(0xFFE8F0FA)))
    }

    Box(
        modifier = modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        // Soft glow behind the button
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val s = if (lit) pulseScale else 1f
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

        // Spinning arc while the connection is being made
        if (connecting) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val radius = innerSize.toPx() / 2f + 10.dp.toPx()
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)
                val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                val start = spin.value
                drawArc(accent.copy(alpha = 0.22f), start - 45f, 45f, false, topLeft, arcSize, style = stroke)
                drawArc(accent.copy(alpha = 0.55f), start, 45f, false, topLeft, arcSize, style = stroke)
                drawArc(accent, start + 45f, 70f, false, topLeft, arcSize, style = stroke)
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
                .then(if (darkTheme) Modifier else Modifier.shadow(12.dp, CircleShape, spotColor = ringColor))
                .clip(CircleShape)
                .background(buttonFill)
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
                modifier = Modifier
                    .size(innerSize * 0.376f)
                    .graphicsLayer {
                        // The symbol breathes while connecting
                        alpha = if (connecting) 0.55f + 0.45f * ((pulseScale - 1f) / 0.07f) else 1f
                    }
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
