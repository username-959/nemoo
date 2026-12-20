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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.compose.HydraBorderLight
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.HydraTealSoft
import com.v2ray.ang.ui.compose.LocalDarkTheme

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
    isTesting: Boolean = false,
    onSelectFastest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val compact = LocalConfiguration.current.screenHeightDp < 760
    val darkTheme = LocalDarkTheme.current
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_menu_24dp),
                    contentDescription = stringResource(R.string.acc_open_menu),
                    tint = colors.onBackground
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
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = colors.onBackground
                )
            }
            IconButton(
                onClick = { if (isRunning && !connecting) onTestConnection() },
                enabled = isRunning && !connecting
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_privacy_24dp),
                    contentDescription = null,
                    tint = if (isRunning) HydraTeal else colors.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        AnimatedVisibility(visible = clipboardOffer != null) {
            if (clipboardOffer != null) {
                ClipboardCard(
                    count = clipboardOffer.count,
                    onAdd = onClipboardAdd,
                    onDismiss = onClipboardDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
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
            val globeSize = if (compact) 250.dp else 296.dp
            val buttonSize = if (compact) 118.dp else 132.dp
            val geo = remember(serverName) { CountryCoordinates.fromRemarks(serverName) }
            val horizonColor = colors.background

            // 3D Globe + Curved Horizon Arch + Dual-Tone Power Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(globeSize + buttonSize * 0.24f),
                contentAlignment = Alignment.TopCenter
            ) {
                HydraGlobe(
                    isRunning = isRunning,
                    connecting = connecting,
                    target = geo,
                    pinLabel = serverName,
                    modifier = Modifier.size(globeSize)
                )

                // Soft curved horizon arch overlapping the bottom edge of the globe
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonSize * 0.72f)
                        .align(Alignment.BottomCenter)
                ) {
                    val archPath = Path().apply {
                        moveTo(0f, size.height * 0.55f)
                        quadraticTo(
                            size.width / 2f,
                            -size.height * 0.35f,
                            size.width,
                            size.height * 0.55f
                        )
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path = archPath, color = horizonColor)
                }

                PowerButton(
                    isRunning = isRunning,
                    connecting = connecting,
                    onClick = onTogglePower,
                    outerSize = buttonSize,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

            // Status Title + Green Dot
            val stateCode = when {
                connecting -> 1
                isRunning -> 2
                else -> 0
            }
            Crossfade(
                targetState = stateCode,
                animationSpec = tween(400),
                label = "statusTitle"
            ) { code ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = when (code) {
                            1 -> "Connecting..."
                            2 -> "Connected"
                            else -> "Disconnected"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.onBackground
                    )
                    if (code == 2) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(HydraTeal)
                        )
                    }
                }
            }

            // Timer
            AnimatedVisibility(visible = isRunning && !connecting) {
                Box(modifier = Modifier.padding(top = 2.dp)) {
                    ConnectionTimer(connectedSince = connectedSince)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Pill Status Badge
            val pillBg = when {
                isRunning && !darkTheme -> HydraTealSoft
                isRunning && darkTheme -> HydraTeal.copy(alpha = 0.16f)
                else -> colors.surfaceVariant.copy(alpha = 0.7f)
            }
            val pillTextColor = if (isRunning) HydraTeal else colors.onSurfaceVariant

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillBg)
                    .then(
                        if (isRunning && !connecting) Modifier.clickable(onClick = onTestConnection)
                        else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) HydraTeal else colors.outline)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        connecting -> "Establishing Secure Tunnel..."
                        isRunning -> statusText.ifBlank { "Secure Tunnel Active" }
                        else -> "Tap power button to connect"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = pillTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 12.dp else 18.dp))

            // Live Traffic Card
            LiveTrafficCard(
                isRunning = isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                height = if (compact) 122.dp else 142.dp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Server Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 14.dp)
                    .animateContentSize()
                    .shadow(
                        elevation = if (darkTheme) 0.dp else 6.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = Color.Black.copy(alpha = 0.06f),
                        spotColor = Color.Black.copy(alpha = 0.06f)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 1.dp,
                        color = if (darkTheme) colors.outlineVariant else HydraBorderLight,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(onClick = onSelectServer),
                color = colors.surface,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) HydraTealSoft else colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        GlobeIcon(color = if (isRunning) HydraTeal else colors.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = serverName?.takeIf { it.isNotBlank() } ?: "Select Server",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (!serverName.isNullOrBlank()) "Tap to change server" else "No configuration selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isTesting) HydraOrange.copy(alpha = 0.16f)
                                else if (darkTheme) HydraTeal.copy(alpha = 0.18f)
                                else HydraTealSoft
                            )
                            .clickable(enabled = !isTesting, onClick = onSelectFastest)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTesting) "Testing..." else "⚡ Fastest",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isTesting) HydraOrange else HydraTeal,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, colors.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "\u203A",
                            fontSize = 18.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PowerButton(
    isRunning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    connecting: Boolean = false,
    outerSize: Dp = 132.dp
) {
    val accent = HydraTeal
    val idle = MaterialTheme.colorScheme.outline
    val lit = isRunning || connecting
    val ringColor by animateColorAsState(
        targetValue = if (lit) accent else idle,
        animationSpec = tween(450),
        label = "powerRing"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = when {
            isRunning -> 0.45f
            connecting -> 0.35f
            else -> 0.14f
        },
        animationSpec = tween(550),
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

    val innerSize = outerSize * 0.72f
    val darkTheme = LocalDarkTheme.current
    val buttonFill = if (darkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF0F1B30), Color(0xFF060C18)))
    } else {
        Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F8FA)))
    }

    val ringBrush = if (isRunning) {
        Brush.sweepGradient(
            listOf(HydraTeal, HydraOrange, HydraOrange, HydraTeal, HydraTeal)
        )
    } else {
        Brush.linearGradient(listOf(ringColor, ringColor))
    }

    Box(
        modifier = modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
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
                        colors = if (isRunning) {
                            listOf(
                                accent.copy(alpha = glowAlpha),
                                HydraOrange.copy(alpha = glowAlpha * 0.40f),
                                Color.Transparent
                            )
                        } else {
                            listOf(accent.copy(alpha = glowAlpha), Color.Transparent)
                        }
                    ),
                    shape = CircleShape
                )
        )

        if (isRunning) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inner = innerSize.toPx() / 2f
                val outer = size.minDimension / 2f
                listOf(rippleA.value, rippleB.value).forEach { t ->
                    val radius = inner + (outer - inner) * t
                    val alpha = (1f - t) * (1f - t) * 0.45f
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = radius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        if (connecting) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val radius = innerSize.toPx() / 2f + 8.dp.toPx()
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)
                val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                val start = spin.value
                drawArc(accent.copy(alpha = 0.22f), start - 45f, 45f, false, topLeft, arcSize, style = stroke)
                drawArc(accent.copy(alpha = 0.55f), start, 45f, false, topLeft, arcSize, style = stroke)
                drawArc(accent, start + 45f, 70f, false, topLeft, arcSize, style = stroke)
            }
        }

        Box(
            modifier = Modifier
                .size(innerSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(
                    if (darkTheme) Modifier
                    else Modifier.shadow(14.dp, CircleShape, spotColor = ringColor.copy(alpha = 0.45f))
                )
                .clip(CircleShape)
                .background(buttonFill)
                .border(4.dp, ringBrush, CircleShape)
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PowerGlyph(
                    color = ringColor,
                    modifier = Modifier
                        .size(innerSize * 0.33f)
                        .graphicsLayer {
                            alpha = if (connecting) 0.55f + 0.45f * ((pulseScale - 1f) / 0.07f) else 1f
                        }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isRunning) "ON" else if (connecting) "..." else "OFF",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ringColor,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun PowerGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.10f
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
    Canvas(modifier = Modifier.size(20.dp)) {
        val sw = 1.6.dp.toPx()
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
