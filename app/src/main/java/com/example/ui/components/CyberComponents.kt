package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576f)
        bytes >= 1_024L -> "${bytes / 1_024L} KB"
        else -> "$bytes B"
    }
}

@Composable
fun CyberStudioBackdrop(
    glowEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_club_bg)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        if (glowEnabled) {
            AsyncImage(
                model = R.drawable.img_club_bg,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.65f }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianVoid.copy(alpha = 0.55f),
                        0.5f to ObsidianVoid.copy(alpha = 0.35f),
                        1f to ObsidianVoid.copy(alpha = 0.85f)
                    )
                )
        )
        content()
    }
}

@Composable
fun NeonPanelCard(
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan,
    glowIntensity: Float = 0.35f,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.linearGradient(
        listOf(
            accentColor.copy(alpha = 0.65f * glowIntensity + 0.18f),
            HairlineBorder.copy(alpha = 0.5f),
            accentColor.copy(alpha = 0.25f * glowIntensity + 0.08f)
        )
    )
    val baseModifier = modifier
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Surface(
        modifier = baseModifier,
        shape = shape,
        color = CarbonPanel.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 4.dp
    ) {
        Box(content = content)
    }
}

/**
 * Interactive 3D-tilted spinning vinyl jog wheel with authentic angular touch scratching,
 * glowing neon strobe ring, and live track progress arc.
 */
@Composable
fun JogWheel3D(
    drawableRes: Int,
    rotationDeg: Float,
    progressFraction: Float,
    accentColor: Color,
    isPlaying: Boolean,
    isScratching: Boolean,
    bpm: Float,
    contentDesc: String,
    glowEnabled: Boolean = true,
    onBeginScratch: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onEndScratch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentBegin by rememberUpdatedState(onBeginScratch)
    val currentDelta by rememberUpdatedState(onScratchDelta)
    val currentEnd by rememberUpdatedState(onEndScratch)

    val tiltX by animateFloatAsState(
        targetValue = if (isScratching) 18f else if (isPlaying) 12f else 6f,
        animationSpec = spring(stiffness = 300f),
        label = "jog_tilt"
    )
    val scale by animateFloatAsState(
        targetValue = if (isScratching) 0.96f else 1f,
        animationSpec = spring(stiffness = 400f),
        label = "jog_scale"
    )
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    Box(
        modifier = modifier
            .semantics { contentDescription = contentDesc }
            .graphicsLayer {
                cameraDistance = 14f * density
                rotationX = tiltX
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var lastAngle = atan2(down.position.y - cy, down.position.x - cx)
                    currentBegin()
                    down.consume()

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val newAngle = atan2(change.position.y - cy, change.position.x - cx)
                            var deltaRad = newAngle - lastAngle
                            if (deltaRad > PI) deltaRad -= (2.0 * PI).toFloat()
                            if (deltaRad < -PI) deltaRad += (2.0 * PI).toFloat()
                            lastAngle = newAngle
                            currentDelta((deltaRad * 180.0 / PI).toFloat())
                            change.consume()
                        }
                    } finally {
                        currentEnd()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer neon halo glow
        if (glowEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isPlaying || isScratching) 0.42f else 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius
                )
            }
        }

        // Spinning carbon vinyl platter image
        Box(
            modifier = Modifier
                .fillMaxSize(0.88f)
                .clip(CircleShape)
                .shadow(elevation = if (isPlaying) 14.dp else 6.dp, shape = CircleShape, spotColor = accentColor)
                .graphicsLayer { rotationZ = rotationDeg }
        ) {
            AsyncImage(
                model = drawableRes,
                contentDescription = contentDesc,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Rotating cue needle indicator strip
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                drawLine(
                    color = accentColor,
                    start = Offset(cx, size.height * 0.08f),
                    end = Offset(cx, size.height * 0.30f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Stationary LED progress arc + scratch badge overlay
        Canvas(modifier = Modifier.fillMaxSize(0.95f)) {
            val strokePx = 6f
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = if (isScratching) Color.White else accentColor,
                startAngle = -90f,
                sweepAngle = (progressFraction.coerceIn(0f, 1f)) * 360f,
                useCenter = false,
                style = Stroke(width = strokePx + 1f, cap = StrokeCap.Round)
            )
        }

        // Center OLED BPM readout pill
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(ObsidianVoid.copy(alpha = 0.86f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%.1f".format(bpm),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isScratching) Color.White else accentColor
                    )
                )
                Text(
                    text = if (isScratching) "SCR" else "BPM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        color = TextSecondary
                    )
                )
            }
        }
    }
}

/**
 * Interactive real PCM waveform bar with playhead, cue marker, and tap/drag seeking.
 */
@Composable
fun InteractiveWaveform(
    peaks: FloatArray,
    progressFraction: Float,
    cueFraction: Float,
    accentColor: Color,
    isLooping: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    hotCueFractions: List<Float?> = emptyList()
) {
    val currentSeek by rememberUpdatedState(onSeek)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianVoid.copy(alpha = 0.85f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        currentSeek((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        currentSeek((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val count = if (peaks.isEmpty()) 48 else peaks.size
            val barSpace = w / count
            val barW = (barSpace * 0.65f).coerceAtLeast(1.5f)
            val progressX = w * progressFraction.coerceIn(0f, 1f)

            for (i in 0 until count) {
                val amp = if (peaks.isEmpty()) {
                    0.2f + 0.15f * sin(i * 0.6f).let { kotlin.math.abs(it) }
                } else {
                    peaks[i]
                }
                val barH = (amp * h * 0.88f).coerceAtLeast(3f)
                val x = i * barSpace
                val played = x <= progressX
                val barColor = when {
                    played && isLooping -> NeonGreen
                    played -> accentColor
                    else -> accentColor.copy(alpha = 0.28f)
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, midY - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }

            // Cue marker line
            val cueX = w * cueFraction.coerceIn(0f, 1f)
            drawLine(
                color = NeonAmber,
                start = Offset(cueX, 0f),
                end = Offset(cueX, h),
                strokeWidth = 2.5f
            )

            // Hot Cue marker pins
            val hcColors = listOf(NeonCyan, NeonPurple, NeonGreen, Color(0xFFFF2E93))
            hotCueFractions.forEachIndexed { idx, frac ->
                if (frac != null) {
                    val hx = w * frac.coerceIn(0f, 1f)
                    val hc = hcColors.getOrElse(idx) { NeonAmber }
                    drawLine(color = hc, start = Offset(hx, 0f), end = Offset(hx, h), strokeWidth = 2.5f)
                    drawCircle(color = hc, radius = 4f, center = Offset(hx, 4f))
                }
            }

            // Playhead needle
            drawLine(
                color = Color.White,
                start = Offset(progressX, 0f),
                end = Offset(progressX, h),
                strokeWidth = 3f
            )
        }
    }
}

/**
 * Tactile vertical-drag Rotary Knob with double-tap reset and luminous sweep arc.
 */
@Composable
fun RotaryKnob(
    label: String,
    value: Float,           // normalized 0f..1f
    accentColor: Color,
    defaultValue: Float = 0.5f,
    bipolar: Boolean = false,
    valueText: String? = null,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    val currentVal by rememberUpdatedState(value)
    val currentChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size.coerceAtLeast(48.dp))
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { currentChange(defaultValue) })
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (currentVal - dragAmount / 180f).coerceIn(0f, 1f)
                        currentChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize(0.92f)) {
                val strokeW = 5.5f
                val startAngle = 135f
                val totalSweep = 270f
                val knobRadius = this.size.minDimension * 0.34f

                // Track arc
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Active sweep
                if (bipolar) {
                    val midAngle = 270f
                    val sweep = (value - 0.5f) * totalSweep
                    drawArc(
                        color = accentColor,
                        startAngle = midAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeW + 1f, cap = StrokeCap.Round)
                    )
                } else {
                    drawArc(
                        color = accentColor,
                        startAngle = startAngle,
                        sweepAngle = value.coerceIn(0f, 1f) * totalSweep,
                        useCenter = false,
                        style = Stroke(width = strokeW + 1f, cap = StrokeCap.Round)
                    )
                }

                // Knob cap
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF2B314D), Color(0xFF0E111E)),
                        center = Offset(center.x - knobRadius * 0.25f, center.y - knobRadius * 0.25f)
                    ),
                    radius = knobRadius
                )
                drawCircle(
                    color = HairlineBorder,
                    radius = knobRadius,
                    style = Stroke(width = 1.5f)
                )

                // Indicator needle
                val angleRad = ((startAngle + value.coerceIn(0f, 1f) * totalSweep) * PI / 180.0)
                val ix = center.x + (knobRadius * 0.72f * cos(angleRad)).toFloat()
                val iy = center.y + (knobRadius * 0.72f * sin(angleRad)).toFloat()
                drawLine(
                    color = accentColor,
                    start = center,
                    end = Offset(ix, iy),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = valueText ?: "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = accentColor,
                fontSize = 9.sp
            ),
            maxLines = 1
        )
    }
}

/**
 * Live segmented LED peak meter (horizontal or vertical).
 */
@Composable
fun LedPeakMeter(
    level: Float,
    modifier: Modifier = Modifier,
    segments: Int = 14,
    vertical: Boolean = false
) {
    val clamped = level.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        if (vertical) {
            val segH = (size.height / segments)
            val drawH = (segH * 0.72f).coerceAtLeast(2f)
            for (i in 0 until segments) {
                val threshold = (i + 1).toFloat() / segments
                val active = clamped >= threshold * 0.9f
                val color = when {
                    i >= segments - 2 -> NeonRed
                    i >= segments - 5 -> NeonAmber
                    i >= segments - 8 -> NeonPurple
                    else -> NeonCyan
                }
                val y = size.height - (i + 1) * segH
                drawRoundRect(
                    color = if (active) color else color.copy(alpha = 0.14f),
                    topLeft = Offset(0f, y),
                    size = Size(size.width, drawH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        } else {
            val segW = (size.width / segments)
            val drawW = (segW * 0.72f).coerceAtLeast(2f)
            for (i in 0 until segments) {
                val threshold = (i + 1).toFloat() / segments
                val active = clamped >= threshold * 0.9f
                val color = when {
                    i >= segments - 2 -> NeonRed
                    i >= segments - 4 -> NeonAmber
                    i >= segments - 8 -> NeonPurple
                    else -> NeonCyan
                }
                drawRoundRect(
                    color = if (active) color else color.copy(alpha = 0.14f),
                    topLeft = Offset(i * segW, 0f),
                    size = Size(drawW, size.height),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
    }
}

@Composable
fun StereoMeterStrip(
    peakL: Float,
    peakR: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("L", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = TextSecondary))
            Spacer(Modifier.width(6.dp))
            LedPeakMeter(
                level = peakL,
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("R", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = TextSecondary))
            Spacer(Modifier.width(6.dp))
            LedPeakMeter(
                level = peakR,
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
            )
        }
    }
}
