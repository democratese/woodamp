package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.woodamp.player.model.PlayerUiState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Modular 1980s Direct-Drive Turntable & Multi-Touch Remix Deck (TT-880).
 * Occupies the exact same modular bay size as EqualizerDeck so swapping never shifts the UI.
 *
 * Multi-touch ready: the vinyl jog platter, pitch fader, and hold-to-brake/cue/loop pads
 * each track their own independent pointer streams so users can scratch with one finger
 * while pitching, braking, or triggering cues/loops with another finger simultaneously.
 */
@Composable
fun TurntableDeck(
    state: PlayerUiState,
    onSwapModule: () -> Unit,
    onScratchStart: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onBrakeChange: (Boolean) -> Unit,
    onToggleLoop: () -> Unit,
    onTriggerCue: () -> Unit,
    onResetDj: () -> Unit,
    modifier: Modifier = Modifier
) {
    HiFiStackDeck(
        modifier = modifier,
        woodSeed = 9,
        fillVertical = true
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Header + Modular SWAP button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TURNTABLE REMIX TT-880",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = WoodChromePalette.WoodLegendBright,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "PITCH ${if (state.djPitchPercent >= 0f) "+" else ""}${state.djPitchPercent.roundToInt()}% • MULTI-TOUCH JOG",
                        fontSize = 7.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = WoodChromePalette.WoodLegendSubtle
                    )
                }

                ChromeBevelButton(
                    label = "⇄ EQ",
                    onClick = onSwapModule,
                    isActive = true,
                    ledColor = WoodChromePalette.VfdCyan,
                    showLed = true,
                    fontSize = 8.sp,
                    height = 24.dp
                )
            }

            // Main Multi-Touch DJ Surface: Vinyl Jog Platter + Pitch Fader + Performance Pads
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT: Multi-Touch Direct-Drive Vinyl Jog Wheel Platter
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    VinylJogPlatter(
                        angleDeg = state.djPlatterAngleDeg,
                        isScratching = state.djIsScratching,
                        isBraking = state.djIsBraking,
                        isPlaying = state.isPlaying,
                        onScratchStart = onScratchStart,
                        onScratchDelta = onScratchDelta,
                        onScratchEnd = onScratchEnd,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // MIDDLE: Independent Multi-Touch Chrome Pitch/Tempo Fader (-25%..+25%)
                DjPitchFader(
                    pitchPercent = state.djPitchPercent,
                    onPitchChange = onPitchChange,
                    modifier = Modifier
                        .width(38.dp)
                        .fillMaxHeight()
                )

                // RIGHT: Independent Multi-Touch Performance Pads (BRAKE hold, CUE, LOOP, RESET)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Hold-to-Brake Pad (multi-touch press & release!)
                    MultiTouchHoldPad(
                        label = "BRAKE",
                        isActive = state.djIsBraking,
                        ledColor = WoodChromePalette.VfdRed,
                        onHoldChanged = onBrakeChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ChromeBevelButton(
                            label = if (state.djCuePositionMs != null) "CUE ●" else "SET CUE",
                            onClick = onTriggerCue,
                            isActive = state.djCuePositionMs != null,
                            ledColor = WoodChromePalette.VfdAmber,
                            showLed = true,
                            fontSize = 7.5.sp,
                            height = 38.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ChromeBevelButton(
                            label = "LOOP",
                            onClick = onToggleLoop,
                            isActive = state.djLoopActive,
                            ledColor = WoodChromePalette.VfdCyan,
                            showLed = true,
                            fontSize = 7.5.sp,
                            height = 38.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ChromeBevelButton(
                        label = "RESET DECK (0%)",
                        onClick = onResetDj,
                        fontSize = 7.5.sp,
                        height = 26.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun VinylJogPlatter(
    angleDeg: Float,
    isScratching: Boolean,
    isBraking: Boolean,
    isPlaying: Boolean,
    onScratchStart: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val center = Offset(size.width / 2f, size.height / 2f)
                var lastAngle = atan2(
                    (down.position.y - center.y).toDouble(),
                    (down.position.x - center.x).toDouble()
                ) * 180.0 / PI

                onScratchStart()
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val curAngle = atan2(
                            (change.position.y - center.y).toDouble(),
                            (change.position.x - center.x).toDouble()
                        ) * 180.0 / PI
                        var delta = (curAngle - lastAngle).toFloat()
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        lastAngle = curAngle
                        if (kotlin.math.abs(delta) > 0.3f) {
                            onScratchDelta(delta)
                            change.consume()
                        }
                    }
                } finally {
                    onScratchEnd()
                }
            }
        }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f

            // Outer chrome platter housing shadow & strobe rim
            drawCircle(
                color = Color(0x99000000),
                radius = outerR,
                center = Offset(center.x + 2f, center.y + 3f)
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
                radius = outerR,
                center = center
            )

            // 80s Technics-style illuminated strobe dots around the chrome platter rim
            val dots = 24
            for (i in 0 until dots) {
                val a = ((i * (360f / dots)) + angleDeg) * PI / 180.0
                val dr = outerR * 0.91f
                drawCircle(
                    color = when {
                        isBraking -> WoodChromePalette.VfdRed
                        isScratching -> WoodChromePalette.VfdAmber
                        isPlaying -> WoodChromePalette.ChromeBright
                        else -> WoodChromePalette.ChromeMid
                    },
                    radius = 1.6.dp.toPx(),
                    center = Offset(
                        center.x + (cos(a) * dr).toFloat(),
                        center.y + (sin(a) * dr).toFloat()
                    )
                )
            }

            // Deep black vinyl record disc
            val vinylR = outerR * 0.83f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1D2024), Color(0xFF0A0C0E), Color(0xFF1A1E22)),
                    center = center,
                    radius = vinylR
                ),
                radius = vinylR,
                center = center
            )

            // Concentric micro-grooves
            for (g in 4..8) {
                drawCircle(
                    color = Color(0x28FFFFFF),
                    radius = vinylR * (g / 9.2f),
                    center = center,
                    style = Stroke(width = 0.8f)
                )
            }

            // Spinning vinyl cue marker stripe (rotates live with angleDeg!)
            val markerRad = (angleDeg - 90f) * PI / 180.0
            drawLine(
                color = if (isScratching) WoodChromePalette.VfdCyan else WoodChromePalette.VfdAmber,
                start = Offset(
                    center.x + (cos(markerRad) * (vinylR * 0.38f)).toFloat(),
                    center.y + (sin(markerRad) * (vinylR * 0.38f)).toFloat()
                ),
                end = Offset(
                    center.x + (cos(markerRad) * (vinylR * 0.94f)).toFloat(),
                    center.y + (sin(markerRad) * (vinylR * 0.94f)).toFloat()
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Warm 70s/80s center vinyl label
            val labelR = vinylR * 0.36f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WoodChromePalette.WalnutHoney, WoodChromePalette.WalnutMid),
                    center = center,
                    radius = labelR
                ),
                radius = labelR,
                center = center
            )
            drawCircle(
                color = WoodChromePalette.ChromeLight,
                radius = labelR,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Mirror-chrome center spindle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WoodChromePalette.ChromeBright, WoodChromePalette.ChromeDark),
                    center = Offset(center.x - 1.5f, center.y - 1.5f),
                    radius = 6.dp.toPx()
                ),
                radius = 4.5.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
private fun DjPitchFader(
    pitchPercent: Float,
    onPitchChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val norm = ((pitchPercent + 25f) / 50f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PITCH",
            fontSize = 7.sp,
            fontWeight = FontWeight.Black,
            color = WoodChromePalette.WoodLegendBright
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun applyY(y: Float) {
                            val frac = (1f - (y / size.height)).coerceIn(0f, 1f)
                            onPitchChange(frac * 50f - 25f)
                        }
                        applyY(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            applyY(ch.position.y)
                            ch.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val trackW = 5.dp.toPx()
                val padV = 8.dp.toPx()
                val usableH = (size.height - padV * 2f).coerceAtLeast(10f)

                drawRoundRect(
                    color = Color(0xFF0E1215),
                    topLeft = Offset(cx - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = WoodChromePalette.ChromeLight.copy(alpha = 0.5f),
                    topLeft = Offset(cx - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 0.8f)
                )

                val zeroY = padV + usableH / 2f
                drawLine(WoodChromePalette.WoodLegendBright, Offset(cx - 10.dp.toPx(), zeroY), Offset(cx + 10.dp.toPx(), zeroY), 1.5f)

                val thumbY = padV + usableH * (1f - norm)
                val capW = 24.dp.toPx()
                val capH = 12.dp.toPx()
                val capTop = (thumbY - capH / 2f).coerceIn(0f, size.height - capH)
                val capLeft = cx - capW / 2f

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
                drawLine(
                    color = WoodChromePalette.VfdAmber,
                    start = Offset(capLeft + 3f, capTop + capH / 2f),
                    end = Offset(capLeft + capW - 3f, capTop + capH / 2f),
                    strokeWidth = 2f
                )
            }
        }
        Text(
            text = "${if (pitchPercent >= 0f) "+" else ""}${pitchPercent.roundToInt()}%",
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = WoodChromePalette.WoodLegendSubtle
        )
    }
}

@Composable
private fun MultiTouchHoldPad(
    label: String,
    isActive: Boolean,
    ledColor: Color,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)

    val faceBrush = if (pressed || isActive) {
        Brush.verticalGradient(
            listOf(WoodChromePalette.ChromeDark, WoodChromePalette.ChromeMid, WoodChromePalette.ChromeLight)
        )
    } else {
        Brush.verticalGradient(
            listOf(WoodChromePalette.ChromeBright, WoodChromePalette.ChromeLight, WoodChromePalette.ChromeMid, WoodChromePalette.ChromeDark)
        )
    }

    Box(
        modifier = modifier
            .shadow(if (pressed) 1.dp else 3.dp, shape)
            .clip(shape)
            .background(WoodChromePalette.ChromeShadow)
            .padding(1.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(faceBrush)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChanged(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        onHoldChanged(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(width = 14.dp, height = 3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (isActive || pressed) ledColor else Color(0xFF3A3F44))
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = WoodChromePalette.EngravedInk,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
