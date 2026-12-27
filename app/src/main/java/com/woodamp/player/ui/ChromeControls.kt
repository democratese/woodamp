package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile 1980s beveled chrome push-button with optional glowing status LED.
 */
@Composable
fun ChromeBevelButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    ledColor: Color = WoodChromePalette.VfdAmber,
    showLed: Boolean = false,
    fontSize: TextUnit = 10.sp,
    height: Dp = 34.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)

    val faceBrush = if (pressed) {
        Brush.verticalGradient(
            listOf(
                WoodChromePalette.ChromeDark,
                WoodChromePalette.ChromeMid,
                WoodChromePalette.ChromeLight
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                WoodChromePalette.ChromeBright,
                WoodChromePalette.ChromeLight,
                WoodChromePalette.ChromeMid,
                WoodChromePalette.ChromeDark
            )
        )
    }

    Box(
        modifier = modifier
            .height(height)
            .shadow(if (pressed) 1.dp else 4.dp, shape)
            .clip(shape)
            .background(WoodChromePalette.ChromeShadow)
            .padding(1.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(faceBrush)
            .border(
                width = 1.dp,
                color = if (pressed) WoodChromePalette.ChromeDark else WoodChromePalette.ChromeBright,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (showLed) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isActive) ledColor else Color(0xFF3A3F44)
                        )
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = label,
                color = WoodChromePalette.EngravedInk,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.SansSerif,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

/**
 * Knurled 1980s chrome rotary dial knob (for Volume and Balance).
 * Drag vertically or horizontally to turn; double-tap to reset to defaultValue.
 */
@Composable
fun ChromeRotaryKnob(
    label: String,
    value: Float, // 0f..1f
    onValueChange: (Float) -> Unit,
    defaultValue: Float = 0.5f,
    valueReadout: String,
    modifier: Modifier = Modifier,
    knobSize: Dp = 48.dp
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = WoodChromePalette.EngravedInk,
            letterSpacing = 0.8.sp
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(value) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y + dragAmount.x * 0.6f) / 140f
                        onValueChange((value + delta).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(defaultValue) {
                    detectTapGestures(onDoubleTap = { onValueChange(defaultValue) })
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f

                // Engraved tick marks around the dial (-135 deg to +135 deg)
                val tickCount = 11
                for (i in 0 until tickCount) {
                    val frac = i / (tickCount - 1f)
                    val angleDeg = -225f + frac * 270f
                    val rad = angleDeg * PI / 180.0
                    val innerTick = outerR * 0.84f
                    val outerTick = outerR * 0.98f
                    val active = frac <= value + 0.02f
                    drawLine(
                        color = if (active) WoodChromePalette.VfdAmber else WoodChromePalette.EngravedSubtle,
                        start = Offset(
                            center.x + (cos(rad) * innerTick).toFloat(),
                            center.y + (sin(rad) * innerTick).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(rad) * outerTick).toFloat(),
                            center.y + (sin(rad) * outerTick).toFloat()
                        ),
                        strokeWidth = if (i == 0 || i == 5 || i == 10) 2.2f else 1.3f,
                        cap = StrokeCap.Round
                    )
                }

                val knobR = outerR * 0.74f
                // Drop shadow
                drawCircle(
                    color = Color(0x70000000),
                    radius = knobR,
                    center = Offset(center.x + 2f, center.y + 3f)
                )
                // Knurled metallic rim
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            WoodChromePalette.ChromeDark,
                            WoodChromePalette.ChromeBright,
                            WoodChromePalette.ChromeMid,
                            WoodChromePalette.ChromeShadow,
                            WoodChromePalette.ChromeLight,
                            WoodChromePalette.ChromeDark
                        ),
                        center = center
                    ),
                    radius = knobR,
                    center = center
                )
                // Brushed aluminum cap face
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            WoodChromePalette.ChromeBright,
                            WoodChromePalette.ChromeMid,
                            WoodChromePalette.ChromeDark
                        ),
                        center = Offset(center.x - knobR * 0.25f, center.y - knobR * 0.25f),
                        radius = knobR * 1.25f
                    ),
                    radius = knobR * 0.80f,
                    center = center
                )
                drawCircle(
                    color = WoodChromePalette.ChromeShadow,
                    radius = knobR,
                    center = center,
                    style = Stroke(width = 1.2f)
                )

                // Orange/Amber pointer notch
                val pointerDeg = -225f + value * 270f
                val pointerRad = pointerDeg * PI / 180.0
                drawLine(
                    color = WoodChromePalette.VfdAmber,
                    start = Offset(
                        center.x + (cos(pointerRad) * (knobR * 0.25f)).toFloat(),
                        center.y + (sin(pointerRad) * (knobR * 0.25f)).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(pointerRad) * (knobR * 0.75f)).toFloat(),
                        center.y + (sin(pointerRad) * (knobR * 0.75f)).toFloat()
                    ),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = valueReadout,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = WoodChromePalette.EngravedSubtle
        )
    }
}

/**
 * Horizontal Winamp-style chrome seek bar with glowing VFD progress track.
 */
@Composable
fun ChromeSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    if (durationMs > 0L && size.width > 0) {
                        val f = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((f * durationMs).toLong())
                    }
                }
            }
            .pointerInput(durationMs) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (durationMs > 0L && size.width > 0) {
                        val f = (change.position.x / size.width).coerceIn(0f, 1f)
                        onSeek((f * durationMs).toLong())
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = 7.dp.toPx()
            val y = (size.height - trackH) / 2f
            val thumbW = 24.dp.toPx()
            val thumbH = 15.dp.toPx()

            // Recessed dark groove
            drawRoundRect(
                color = Color(0xFF14181B),
                topLeft = Offset(0f, y),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = WoodChromePalette.ChromeBright.copy(alpha = 0.45f),
                topLeft = Offset(0f, y),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1f)
            )

            // Illuminated VFD progress bar
            val fillW = (size.width * fraction).coerceIn(0f, size.width)
            if (fillW > 2f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(WoodChromePalette.VfdCyanDim, WoodChromePalette.VfdCyan, WoodChromePalette.VfdAmber)
                    ),
                    topLeft = Offset(1f, y + 1f),
                    size = Size((fillW - 2f).coerceAtLeast(0f), trackH - 2f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }

            // Chunky beveled chrome slider cap
            val thumbX = ((size.width - thumbW) * fraction).coerceIn(0f, (size.width - thumbW).coerceAtLeast(0f))
            val thumbY = (size.height - thumbH) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        WoodChromePalette.ChromeBright,
                        WoodChromePalette.ChromeLight,
                        WoodChromePalette.ChromeDark
                    )
                ),
                topLeft = Offset(thumbX, thumbY),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = WoodChromePalette.ChromeShadow,
                topLeft = Offset(thumbX, thumbY),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.2f)
            )
            // Center grip lines on chrome thumb
            val cx = thumbX + thumbW / 2f
            drawLine(WoodChromePalette.VfdAmber, Offset(cx, thumbY + 3f), Offset(cx, thumbY + thumbH - 3f), strokeWidth = 2f)
        }
    }
}

/**
 * Vertical 80s hi-fi chrome fader for Preamp and 10-Band Graphic Equalizer.
 * Double-tap resets to 0.0 dB.
 */
@Composable
fun VerticalEqFader(
    label: String,
    gainDb: Float, // -12f..+12f
    enabled: Boolean,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = WoodChromePalette.VfdCyan
) {
    val norm = ((gainDb + 12f) / 24f).coerceIn(0f, 1f) // 0 = bottom (-12dB), 1 = top (+12dB)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (gainDb >= 0f) "+${gainDb.roundToInt()}" else "${gainDb.roundToInt()}",
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (enabled) WoodChromePalette.EngravedInk else WoodChromePalette.EngravedSubtle
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(112.dp)
                .pointerInput(enabled) {
                    detectTapGestures(
                        onDoubleTap = { onGainChange(0f) },
                        onTap = { offset ->
                            val frac = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                            onGainChange((frac * 24f) - 12f)
                        }
                    )
                }
                .pointerInput(enabled) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val frac = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                        onGainChange((frac * 24f) - 12f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 5.dp.toPx()
                val cx = size.width / 2f
                val padV = 10.dp.toPx()
                val usableH = (size.height - padV * 2f).coerceAtLeast(10f)

                // Engraved tick marks alongside the fader slot
                val ticks = 5
                for (i in 0 until ticks) {
                    val ty = padV + (usableH * i) / (ticks - 1)
                    val isCenter = i == 2
                    val tickW = if (isCenter) 5.dp.toPx() else 3.dp.toPx()
                    val color = if (isCenter) WoodChromePalette.EngravedInk else WoodChromePalette.EngravedSubtle
                    drawLine(color, Offset(cx - trackW / 2f - tickW - 1f, ty), Offset(cx - trackW / 2f - 1f, ty), if (isCenter) 1.6f else 1f)
                    drawLine(color, Offset(cx + trackW / 2f + 1f, ty), Offset(cx + trackW / 2f + tickW + 1f, ty), if (isCenter) 1.6f else 1f)
                }

                // Recessed dark fader channel
                drawRoundRect(
                    color = Color(0xFF121619),
                    topLeft = Offset(cx - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(2f, 2f)
                )

                // LED glow fill from 0dB center toward current gain
                val zeroY = padV + usableH / 2f
                val thumbCenterY = padV + usableH * (1f - norm)
                if (enabled) {
                    val topY = minOf(zeroY, thumbCenterY)
                    val fillH = kotlin.math.abs(thumbCenterY - zeroY)
                    if (fillH > 1f) {
                        val barColor = if (gainDb >= 0f) accentColor else WoodChromePalette.VfdAmber
                        drawRect(
                            color = barColor,
                            topLeft = Offset(cx - trackW / 2f + 1f, topY),
                            size = Size((trackW - 2f).coerceAtLeast(1f), fillH)
                        )
                    }
                }

                // Chunky beveled chrome fader cap
                val capW = 20.dp.toPx()
                val capH = 14.dp.toPx()
                val capTop = (thumbCenterY - capH / 2f).coerceIn(0f, size.height - capH)
                val capLeft = cx - capW / 2f

                // Shadow
                drawRoundRect(
                    color = Color(0x66000000),
                    topLeft = Offset(capLeft + 1f, capTop + 2f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                // Metallic body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            WoodChromePalette.ChromeBright,
                            WoodChromePalette.ChromeLight,
                            WoodChromePalette.ChromeDark,
                            WoodChromePalette.ChromeLight
                        )
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = WoodChromePalette.ChromeShadow,
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 1f)
                )
                // Illuminated indicator groove on fader cap
                drawLine(
                    color = if (enabled) WoodChromePalette.VfdAmber else WoodChromePalette.ChromeShadow,
                    start = Offset(capLeft + 2.5f, capTop + capH / 2f),
                    end = Offset(capLeft + capW - 2.5f, capTop + capH / 2f),
                    strokeWidth = 2f
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WoodChromePalette.EngravedInk,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Smoked-glass Vacuum Fluorescent Display (VFD) window with Winamp digital timer,
 * 16-band peak-hold LED spectrum analyzer, stereo VU meters, and bitrate badges.
 */
@Composable
fun VfdDisplayWindow(
    trackTitle: String,
    positionMs: Long,
    durationMs: Long,
    bitrateKbps: Int,
    sampleRateKhz: Int,
    isPlaying: Boolean,
    isPaused: Boolean,
    eqEnabled: Boolean,
    eqEngineLabel: String,
    spectrumBars: List<Float>,
    peakBars: List<Float>,
    vuLeft: Float,
    vuRight: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(WoodChromePalette.VfdBgTop, WoodChromePalette.VfdBgBottom)
                )
            )
            .border(2.dp, WoodChromePalette.VfdBezel, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Top row: Digital Time + Track Title Marquee + Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Digital LED Timer Box
                Column(horizontalAlignment = Alignment.Start) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isPlaying -> WoodChromePalette.VfdGreen
                                        isPaused -> WoodChromePalette.VfdAmber
                                        else -> WoodChromePalette.VfdRed
                                    }
                                )
                        )
                        Text(
                            text = when {
                                isPlaying -> "PLAY"
                                isPaused -> "PAUSE"
                                else -> "STOP"
                            },
                            color = WoodChromePalette.VfdAmber,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = formatTime(positionMs),
                        color = WoodChromePalette.VfdCyan,
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                }

                // Track title + technical badges
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle.ifBlank { "WOODAMP WA-880 READY — LOAD AUDIO" },
                        color = WoodChromePalette.VfdAmber,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VfdBadge("${bitrateKbps}KBPS")
                        VfdBadge("${sampleRateKhz}KHZ")
                        VfdBadge("STEREO", active = true)
                        VfdBadge(if (eqEnabled) eqEngineLabel else "EQ BYPASS", active = eqEnabled)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "TOTAL ${formatTime(durationMs)}",
                        color = WoodChromePalette.VfdCyan.copy(alpha = 0.72f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Middle: 16-Band LED Spectrum Analyzer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                val barCount = spectrumBars.size.coerceAtLeast(1)
                val gap = 3.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                val segments = 10
                val segGap = 1.5.dp.toPx()
                val segH = (size.height - segGap * (segments - 1)) / segments

                for (b in 0 until barCount) {
                    val x = b * (barW + gap)
                    val level = spectrumBars.getOrElse(b) { 0f }.coerceIn(0f, 1f)
                    val peak = peakBars.getOrElse(b) { 0f }.coerceIn(0f, 1f)
                    val litSegs = (level * segments).roundToInt()
                    val peakSeg = (peak * (segments - 1)).roundToInt()

                    for (s in 0 until segments) {
                        val y = size.height - (s + 1) * segH - s * segGap
                        val isLit = s < litSegs
                        val isPeak = peak > 0.05f && s == peakSeg

                        val segColor = when {
                            isPeak -> WoodChromePalette.VfdRed
                            !isLit -> Color(0xFF10241E)
                            s >= 8 -> WoodChromePalette.VfdRed
                            s >= 6 -> WoodChromePalette.VfdAmber
                            else -> WoodChromePalette.VfdCyan
                        }
                        drawRect(
                            color = segColor,
                            topLeft = Offset(x, y),
                            size = Size(barW, segH)
                        )
                    }
                }
            }

            // Bottom: Dual Stereo L / R LED VU Meters
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                VuMeterRow(channel = "L", level = vuLeft)
                VuMeterRow(channel = "R", level = vuRight)
            }
        }
    }
}

@Composable
private fun VuMeterRow(channel: String, level: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = channel,
            color = WoodChromePalette.VfdAmber,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
        ) {
            val leds = 24
            val gap = 2.dp.toPx()
            val w = (size.width - gap * (leds - 1)) / leds
            val lit = (level.coerceIn(0f, 1f) * leds).roundToInt()
            for (i in 0 until leds) {
                val c = when {
                    i >= lit -> Color(0xFF13241F)
                    i >= 20 -> WoodChromePalette.VfdRed
                    i >= 15 -> WoodChromePalette.VfdAmber
                    else -> WoodChromePalette.VfdGreen
                }
                drawRect(
                    color = c,
                    topLeft = Offset(i * (w + gap), 0f),
                    size = Size(w, size.height)
                )
            }
        }
    }
}

@Composable
private fun VfdBadge(text: String, active: Boolean = true) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (active) Color(0xFF123028) else Color(0xFF15191C))
            .border(
                0.7.dp,
                if (active) WoodChromePalette.VfdCyan.copy(alpha = 0.6f) else Color(0xFF2B3338),
                RoundedCornerShape(2.dp)
            )
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = if (active) WoodChromePalette.VfdCyan else Color(0xFF56636B),
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
