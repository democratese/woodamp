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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

@Composable
fun ChromeBevelButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    ledColor: Color = WoodChromePalette.VfdAmber,
    showLed: Boolean = false,
    fontSize: TextUnit = 9.sp,
    height: Dp = 28.dp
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
            .shadow(if (pressed) 1.dp else 3.dp, shape)
            .clip(shape)
            .background(WoodChromePalette.ChromeShadow)
            .padding(1.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(faceBrush)
            .border(
                width = 0.8.dp,
                color = if (pressed) WoodChromePalette.ChromeDark else WoodChromePalette.ChromeBright,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (showLed) {
                Box(
                    modifier = Modifier
                        .size(width = 11.dp, height = 2.5.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(if (isActive) ledColor else Color(0xFF3A3F44))
                )
                Spacer(Modifier.height(1.5.dp))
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

@Composable
fun ChromeRotaryKnob(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    defaultValue: Float = 0.5f,
    valueReadout: String,
    modifier: Modifier = Modifier,
    knobSize: Dp = 36.dp
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(value) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y + dragAmount.x * 0.6f) / 130f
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

                val tickCount = 9
                for (i in 0 until tickCount) {
                    val frac = i / (tickCount - 1f)
                    val angleDeg = -225f + frac * 270f
                    val rad = angleDeg * PI / 180.0
                    val innerTick = outerR * 0.82f
                    val outerTick = outerR * 0.98f
                    val active = frac <= value + 0.02f
                    drawLine(
                        color = if (active) WoodChromePalette.VfdAmber else WoodChromePalette.WoodLegendSubtle.copy(alpha = 0.65f),
                        start = Offset(
                            center.x + (cos(rad) * innerTick).toFloat(),
                            center.y + (sin(rad) * innerTick).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(rad) * outerTick).toFloat(),
                            center.y + (sin(rad) * outerTick).toFloat()
                        ),
                        strokeWidth = if (i == 0 || i == 4 || i == 8) 2f else 1.2f,
                        cap = StrokeCap.Round
                    )
                }

                val knobR = outerR * 0.74f
                drawCircle(
                    color = Color(0x88000000),
                    radius = knobR,
                    center = Offset(center.x + 1.5f, center.y + 2.5f)
                )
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
                    style = Stroke(width = 1f)
                )

                val pointerDeg = -225f + value * 270f
                val pointerRad = pointerDeg * PI / 180.0
                drawLine(
                    color = WoodChromePalette.VfdAmber,
                    start = Offset(
                        center.x + (cos(pointerRad) * (knobR * 0.22f)).toFloat(),
                        center.y + (sin(pointerRad) * (knobR * 0.22f)).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(pointerRad) * (knobR * 0.76f)).toFloat(),
                        center.y + (sin(pointerRad) * (knobR * 0.76f)).toFloat()
                    ),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }
        }
        Column {
            Text(
                text = label,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                color = WoodChromePalette.WoodLegendBright,
                letterSpacing = 0.6.sp
            )
            Text(
                text = valueReadout,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = WoodChromePalette.WoodLegendSubtle
            )
        }
    }
}

@Composable
fun ChromeSeekBar(
    positionMs: Long,
    durationMs: Long,
    isLiveStream: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = when {
        isLiveStream -> 1f
        durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
            .pointerInput(durationMs, isLiveStream) {
                detectTapGestures { offset ->
                    if (!isLiveStream && durationMs > 0L && size.width > 0) {
                        val f = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((f * durationMs).toLong())
                    }
                }
            }
            .pointerInput(durationMs, isLiveStream) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (!isLiveStream && durationMs > 0L && size.width > 0) {
                        val f = (change.position.x / size.width).coerceIn(0f, 1f)
                        onSeek((f * durationMs).toLong())
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = 6.dp.toPx()
            val y = (size.height - trackH) / 2f
            val thumbW = 20.dp.toPx()
            val thumbH = 12.dp.toPx()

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

            val fillW = (size.width * fraction).coerceIn(0f, size.width)
            if (fillW > 2f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        if (isLiveStream) {
                            listOf(WoodChromePalette.VfdAmberDim, WoodChromePalette.VfdAmber, WoodChromePalette.VfdRed)
                        } else {
                            listOf(WoodChromePalette.VfdCyanDim, WoodChromePalette.VfdCyan, WoodChromePalette.VfdAmber)
                        }
                    ),
                    topLeft = Offset(1f, y + 1f),
                    size = Size((fillW - 2f).coerceAtLeast(0f), trackH - 2f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }

            if (!isLiveStream) {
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
                    cornerRadius = CornerRadius(2.5f, 2.5f)
                )
                drawRoundRect(
                    color = WoodChromePalette.ChromeShadow,
                    topLeft = Offset(thumbX, thumbY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                    style = Stroke(width = 1f)
                )
                val cx = thumbX + thumbW / 2f
                drawLine(WoodChromePalette.VfdAmber, Offset(cx, thumbY + 2.5f), Offset(cx, thumbY + thumbH - 2.5f), strokeWidth = 1.8f)
            }
        }
    }
}

/**
 * Compact full-width-responsive vertical chrome EQ fader so Preamp + all 10 bands
 * fit side-by-side on one screen without horizontal scrolling.
 */
@Composable
fun VerticalEqFader(
    label: String,
    gainDb: Float,
    enabled: Boolean,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    faderHeight: Dp = 76.dp,
    accentColor: Color = WoodChromePalette.VfdCyan
) {
    val norm = ((gainDb + 12f) / 24f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (gainDb >= 0f) "+${gainDb.roundToInt()}" else "${gainDb.roundToInt()}",
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (enabled) WoodChromePalette.WoodLegendBright else WoodChromePalette.WoodLegendSubtle.copy(alpha = 0.5f),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(faderHeight)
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
                val trackW = 4.dp.toPx()
                val cx = size.width / 2f
                val padV = 7.dp.toPx()
                val usableH = (size.height - padV * 2f).coerceAtLeast(10f)

                val ticks = 5
                for (i in 0 until ticks) {
                    val ty = padV + (usableH * i) / (ticks - 1)
                    val isCenter = i == 2
                    val tickW = if (isCenter) 3.5.dp.toPx() else 2.dp.toPx()
                    val color = if (isCenter) WoodChromePalette.WoodLegendBright else WoodChromePalette.WoodLegendSubtle.copy(alpha = 0.65f)
                    drawLine(color, Offset(cx - trackW / 2f - tickW - 1f, ty), Offset(cx - trackW / 2f - 1f, ty), if (isCenter) 1.4f else 0.8f)
                    drawLine(color, Offset(cx + trackW / 2f + 1f, ty), Offset(cx + trackW / 2f + tickW + 1f, ty), if (isCenter) 1.4f else 0.8f)
                }

                // Recessed fader slot framed with thin chrome rim
                drawRoundRect(
                    color = Color(0xFF0E1215),
                    topLeft = Offset(cx - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = WoodChromePalette.ChromeLight.copy(alpha = 0.45f),
                    topLeft = Offset(cx - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 0.7f)
                )

                val zeroY = padV + usableH / 2f
                val thumbCenterY = padV + usableH * (1f - norm)
                if (enabled) {
                    val topY = minOf(zeroY, thumbCenterY)
                    val fillH = kotlin.math.abs(thumbCenterY - zeroY)
                    if (fillH > 1f) {
                        val barColor = if (gainDb >= 0f) accentColor else WoodChromePalette.VfdAmber
                        drawRect(
                            color = barColor,
                            topLeft = Offset(cx - trackW / 2f + 0.8f, topY),
                            size = Size((trackW - 1.6f).coerceAtLeast(1f), fillH)
                        )
                    }
                }

                val capW = (size.width * 0.84f).coerceIn(14.dp.toPx(), 19.dp.toPx())
                val capH = 11.dp.toPx()
                val capTop = (thumbCenterY - capH / 2f).coerceIn(0f, size.height - capH)
                val capLeft = cx - capW / 2f

                drawRoundRect(
                    color = Color(0x88000000),
                    topLeft = Offset(capLeft + 1f, capTop + 2f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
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
                    style = Stroke(width = 0.9f)
                )
                drawLine(
                    color = if (enabled) WoodChromePalette.VfdAmber else WoodChromePalette.ChromeShadow,
                    start = Offset(capLeft + 2f, capTop + capH / 2f),
                    end = Offset(capLeft + capW - 2f, capTop + capH / 2f),
                    strokeWidth = 1.8f
                )
            }
        }
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WoodChromePalette.WoodLegendBright,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun VfdDisplayWindow(
    trackTitle: String,
    liveNowPlaying: String?,
    positionMs: Long,
    durationMs: Long,
    bitrateKbps: Int,
    sampleRateKhz: Int,
    isLiveStream: Boolean,
    isPlaying: Boolean,
    isPaused: Boolean,
    eqEnabled: Boolean,
    eqEngineLabel: String,
    visualizerMode: com.woodamp.player.model.VisualizerMode,
    onCycleVisualizer: () -> Unit,
    spectrumBars: List<Float>,
    peakBars: List<Float>,
    waveformSamples: List<Float>,
    vuLeft: Float,
    vuRight: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(WoodChromePalette.VfdBgTop, WoodChromePalette.VfdBgBottom)
                )
            )
            .border(2.dp, WoodChromePalette.ChromeBezelBrush, shape)
            .clickable(onClick = onCycleVisualizer)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isPlaying && isLiveStream -> WoodChromePalette.VfdRed
                                        isPlaying -> WoodChromePalette.VfdGreen
                                        isPaused -> WoodChromePalette.VfdAmber
                                        else -> WoodChromePalette.VfdRed
                                    }
                                )
                        )
                        Text(
                            text = when {
                                isPlaying && isLiveStream -> "LIVE"
                                isPlaying -> "PLAY"
                                isPaused -> "PAUSE"
                                else -> "STOP"
                            },
                            color = if (isLiveStream && isPlaying) WoodChromePalette.VfdRed else WoodChromePalette.VfdAmber,
                            fontSize = 7.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = formatTime(positionMs),
                        color = WoodChromePalette.VfdCyan,
                        fontSize = 19.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = liveNowPlaying ?: trackTitle.ifBlank { "WOODAMP WA-880 READY" },
                        color = WoodChromePalette.VfdAmber,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLiveStream) {
                            VfdBadge("FM LIVE", active = true, highlightAmber = true)
                        } else {
                            VfdBadge("${bitrateKbps}K")
                        }
                        VfdBadge(if (eqEnabled) eqEngineLabel else "EQ OFF", active = eqEnabled)
                        VfdBadge("VIS:${visualizerMode.label}", active = true, highlightAmber = true)
                    }
                }
            }

            // Switchable 1970s/80s Visualizer Display (tap VFD to cycle modes!)
            when (visualizerMode) {
                com.woodamp.player.model.VisualizerMode.BARS -> {
                    BarsSpectrumVisualizer(spectrumBars, peakBars)
                }
                com.woodamp.player.model.VisualizerMode.OSCILLOSCOPE -> {
                    OscilloscopeVisualizer(waveformSamples, isPlaying)
                }
                com.woodamp.player.model.VisualizerMode.SPECTROSCOPE -> {
                    SpectroscopeVisualizer(spectrumBars, peakBars)
                }
                com.woodamp.player.model.VisualizerMode.ANALOG_VU -> {
                    AnalogNeedleVuVisualizer(vuLeft, vuRight)
                }
            }

            // Dual Stereo L / R LED VU Meters (shown in non-analog modes)
            if (visualizerMode != com.woodamp.player.model.VisualizerMode.ANALOG_VU) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    VuMeterRow(channel = "L", level = vuLeft)
                    VuMeterRow(channel = "R", level = vuRight)
                }
            }
        }
    }
}

@Composable
private fun BarsSpectrumVisualizer(spectrumBars: List<Float>, peakBars: List<Float>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val barCount = spectrumBars.size.coerceAtLeast(1)
        val gap = 2.5.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        val segments = 8
        val segGap = 1.2.dp.toPx()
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
                    s >= 6 -> WoodChromePalette.VfdRed
                    s >= 4 -> WoodChromePalette.VfdAmber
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
}

@Composable
private fun OscilloscopeVisualizer(waveform: List<Float>, isPlaying: Boolean) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val midY = size.height / 2f
        // CRT oscilloscope graticule grid
        drawLine(Color(0xFF13362B), Offset(0f, midY), Offset(size.width, midY), 1f)
        for (i in 1..7) {
            val gx = size.width * i / 8f
            drawLine(Color(0xFF0E2720), Offset(gx, 0f), Offset(gx, size.height), 0.8f)
        }
        val count = waveform.size.coerceAtLeast(2)
        val stepX = size.width / (count - 1)
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0 until count) {
            val x = i * stepX
            val sample = if (isPlaying) waveform[i].coerceIn(-1f, 1f) else 0f
            val y = midY - sample * (size.height * 0.44f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        // Phosphor outer glow + bright core beam
        drawPath(path, WoodChromePalette.VfdCyan.copy(alpha = 0.28f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, WoodChromePalette.VfdCyan, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun SpectroscopeVisualizer(spectrumBars: List<Float>, peakBars: List<Float>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        // Horizontal frequency/dB grid lines
        for (r in 1..3) {
            val gy = size.height * r / 4f
            drawLine(Color(0xFF102A22), Offset(0f, gy), Offset(size.width, gy), 0.8f)
        }
        val count = spectrumBars.size.coerceAtLeast(2)
        val stepX = size.width / (count - 1)
        val linePath = androidx.compose.ui.graphics.Path()
        val fillPath = androidx.compose.ui.graphics.Path()
        for (i in 0 until count) {
            val x = i * stepX
            val y = size.height - spectrumBars[i].coerceIn(0f, 1f) * (size.height * 0.92f)
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val px = (i - 1) * stepX
                val py = size.height - spectrumBars[i - 1].coerceIn(0f, 1f) * (size.height * 0.92f)
                val cx = (px + x) / 2f
                linePath.cubicTo(cx, py, cx, y, x, y)
                fillPath.cubicTo(cx, py, cx, y, x, y)
            }
            if (i == count - 1) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }
        drawPath(
            fillPath,
            Brush.verticalGradient(listOf(WoodChromePalette.VfdAmber.copy(alpha = 0.42f), WoodChromePalette.VfdCyan.copy(alpha = 0.12f)))
        )
        drawPath(linePath, WoodChromePalette.VfdAmber, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
        for (i in 0 until count) {
            val x = i * stepX
            val py = size.height - peakBars.getOrElse(i) { 0f }.coerceIn(0f, 1f) * (size.height * 0.92f)
            drawCircle(WoodChromePalette.VfdCyan, radius = 1.6.dp.toPx(), center = Offset(x, py))
        }
    }
}

@Composable
private fun AnalogNeedleVuVisualizer(vuLeft: Float, vuRight: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SingleAnalogVuDial(channel = "L", level = vuLeft, modifier = Modifier.weight(1f))
        SingleAnalogVuDial(channel = "R", level = vuRight, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SingleAnalogVuDial(channel: String, level: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    listOf(WoodChromePalette.AnalogDialBg, WoodChromePalette.AnalogDialWarm)
                )
            )
            .border(1.dp, WoodChromePalette.ChromeMid, RoundedCornerShape(3.dp))
            .padding(2.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width / 2f, size.height * 1.18f)
            val radius = size.height * 0.96f

            // Arc scale (-132 deg to -48 deg)
            val ticks = 9
            for (i in 0 until ticks) {
                val frac = i / (ticks - 1f)
                val deg = -132f + frac * 84f
                val rad = deg * PI / 180.0
                val isRed = i >= 6
                val rIn = radius * 0.80f
                val rOut = radius * 0.96f
                drawLine(
                    color = if (isRed) Color(0xFFC62828) else Color(0xFF2B1C0E),
                    start = Offset(pivot.x + (cos(rad) * rIn).toFloat(), pivot.y + (sin(rad) * rIn).toFloat()),
                    end = Offset(pivot.x + (cos(rad) * rOut).toFloat(), pivot.y + (sin(rad) * rOut).toFloat()),
                    strokeWidth = if (i % 2 == 0) 2f else 1.2f
                )
            }

            // Swinging analog VU needle
            val needleDeg = -132f + level.coerceIn(0f, 1f) * 84f
            val needleRad = needleDeg * PI / 180.0
            drawLine(
                color = Color(0xFF1A1109),
                start = pivot,
                end = Offset(pivot.x + (cos(needleRad) * (radius * 0.94f)).toFloat(), pivot.y + (sin(needleRad) * (radius * 0.94f)).toFloat()),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFF2B1C0E), radius = 3.dp.toPx(), center = pivot)
        }
        Text(
            text = "VU $channel",
            color = Color(0xFF3A220B),
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 3.dp, bottom = 1.dp)
        )
    }
}

@Composable
private fun VuMeterRow(channel: String, level: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = channel,
            color = WoodChromePalette.VfdAmber,
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
        ) {
            val leds = 24
            val gap = 1.8.dp.toPx()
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
private fun VfdBadge(text: String, active: Boolean = true, highlightAmber: Boolean = false) {
    val fg = when {
        !active -> Color(0xFF56636B)
        highlightAmber -> WoodChromePalette.VfdAmber
        else -> WoodChromePalette.VfdCyan
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (active) Color(0xFF123028) else Color(0xFF15191C))
            .border(0.6.dp, fg.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
            .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 6.5.sp,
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
