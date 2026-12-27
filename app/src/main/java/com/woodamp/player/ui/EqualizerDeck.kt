package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.woodamp.player.model.EqPreset
import com.woodamp.player.model.PlayerUiState
import com.woodamp.player.model.WinampEqConfig

@Composable
fun EqualizerDeck(
    state: PlayerUiState,
    onToggleEq: () -> Unit,
    onToggleLoudness: () -> Unit,
    onPreampChange: (Float) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onResetFlat: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    HiFiStackDeck(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Engraved Deck Header + Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "GRAPHIC EQUALIZER GE-880",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = WoodChromePalette.EngravedInk,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "PRESET: ${state.activePresetName.uppercase()}  •  ${state.eqEngineLabel}",
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = WoodChromePalette.EngravedSubtle
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChromeBevelButton(
                        label = "ON",
                        onClick = onToggleEq,
                        isActive = state.eqEnabled,
                        ledColor = WoodChromePalette.VfdGreen,
                        showLed = true,
                        fontSize = 8.sp,
                        height = 28.dp
                    )
                    ChromeBevelButton(
                        label = "LOUD",
                        onClick = onToggleLoudness,
                        isActive = state.loudnessEnabled && state.eqEnabled,
                        ledColor = WoodChromePalette.VfdAmber,
                        showLed = true,
                        fontSize = 8.sp,
                        height = 28.dp
                    )
                    ChromeBevelButton(
                        label = "FLAT",
                        onClick = onResetFlat,
                        fontSize = 8.sp,
                        height = 28.dp
                    )
                    ChromeBevelButton(
                        label = "SAVE",
                        onClick = { showSaveDialog = true },
                        fontSize = 8.sp,
                        height = 28.dp
                    )
                }
            }

            // Classic Winamp Recessed VFD Frequency Response Curve Window
            EqResponseCurveWindow(
                preampDb = state.preampDb,
                bandsDb = state.bandGainsDb,
                enabled = state.eqEnabled
            )

            // Horizontal Scrollable Chrome Preset Bank
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                state.allPresets.forEach { preset ->
                    val selected = state.activePresetName.equals(preset.name, ignoreCase = true)
                    ChromeBevelButton(
                        label = preset.name.uppercase(),
                        onClick = { onApplyPreset(preset) },
                        isActive = selected,
                        ledColor = if (preset.isCustom) WoodChromePalette.VfdCyan else WoodChromePalette.VfdAmber,
                        showLed = true,
                        fontSize = 8.sp,
                        height = 26.dp
                    )
                }
            }

            // Preamp + 10-Band Vertical Chrome Faders (horizontally scrollable on narrow screens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Preamp Fader
                VerticalEqFader(
                    label = "PRE",
                    gainDb = state.preampDb,
                    enabled = state.eqEnabled,
                    onGainChange = onPreampChange,
                    accentColor = WoodChromePalette.VfdAmber
                )

                // Chrome Divider Bar between Preamp & 10 Bands
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .width(2.dp)
                        .height(112.dp)
                        .background(WoodChromePalette.ChromeHorizontalBrush)
                )

                // 10 Winamp Frequency Bands (60Hz .. 16kHz)
                WinampEqConfig.BAND_LABELS.forEachIndexed { idx, freqLabel ->
                    VerticalEqFader(
                        label = freqLabel,
                        gainDb = state.bandGainsDb.getOrElse(idx) { 0f },
                        enabled = state.eqEnabled,
                        onGainChange = { db -> onBandChange(idx, db) },
                        accentColor = WoodChromePalette.VfdCyan
                    )
                }
            }

            Text(
                text = "TIP: DRAG ANY CHROME FADER TO TWEAK • DOUBLE-TAP TO ZERO (0 dB)",
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace,
                color = WoodChromePalette.EngravedSubtle,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = WoodChromePalette.WalnutDark,
            titleContentColor = WoodChromePalette.ChromeBright,
            textContentColor = WoodChromePalette.ChromeLight,
            title = {
                Text(
                    text = "Save Custom EQ Preset",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Store your current Preamp and 10-band EQ curve:",
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        singleLine = true,
                        placeholder = { Text("e.g. Car Stereo, Late Night") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (presetName.isNotBlank()) {
                            onSaveCustomPreset(presetName)
                            showSaveDialog = false
                        }
                    }
                ) {
                    Text("SAVE", color = WoodChromePalette.VfdAmber, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", color = WoodChromePalette.ChromeLight)
                }
            }
        )
    }
}

@Composable
private fun EqResponseCurveWindow(
    preampDb: Float,
    bandsDb: List<Float>,
    enabled: Boolean
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(WoodChromePalette.VfdBgTop, WoodChromePalette.VfdBgBottom)
                )
            )
            .border(1.5.dp, WoodChromePalette.VfdBezel, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f

            // Subtle VFD grid lines (+12, 0, -12 dB)
            drawLine(
                color = Color(0xFF1A342C),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1f
            )
            drawLine(
                color = Color(0xFF10221C),
                start = Offset(0f, size.height * 0.18f),
                end = Offset(size.width, size.height * 0.18f),
                strokeWidth = 0.8f
            )
            drawLine(
                color = Color(0xFF10221C),
                start = Offset(0f, size.height * 0.82f),
                end = Offset(size.width, size.height * 0.82f),
                strokeWidth = 0.8f
            )

            // Preamp reference dashed line
            val preampNorm = ((preampDb + 12f) / 24f).coerceIn(0f, 1f)
            val preampY = size.height * (1f - preampNorm)
            drawLine(
                color = if (enabled) WoodChromePalette.VfdAmber.copy(alpha = 0.5f) else Color(0xFF2B3538),
                start = Offset(0f, preampY),
                end = Offset(size.width, preampY),
                strokeWidth = 1.2f
            )

            if (bandsDb.isEmpty()) return@Canvas
            val count = bandsDb.size
            val stepX = if (count > 1) size.width / (count - 1) else size.width

            val linePath = Path()
            val fillPath = Path()

            bandsDb.forEachIndexed { idx, db ->
                val x = idx * stepX
                val norm = ((db + 12f) / 24f).coerceIn(0f, 1f)
                val y = size.height * (1f - norm)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, midY)
                    fillPath.lineTo(x, y)
                } else {
                    val prevX = (idx - 1) * stepX
                    val prevNorm = ((bandsDb[idx - 1] + 12f) / 24f).coerceIn(0f, 1f)
                    val prevY = size.height * (1f - prevNorm)
                    val ctrlX = (prevX + x) / 2f
                    linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                    fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                }
                if (idx == count - 1) {
                    fillPath.lineTo(x, midY)
                    fillPath.close()
                }
            }

            val curveColor = if (enabled) WoodChromePalette.VfdCyan else Color(0xFF47565B)
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(curveColor.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = curveColor,
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )

            // Glowing node dots on each of the 10 bands
            bandsDb.forEachIndexed { idx, db ->
                val x = idx * stepX
                val norm = ((db + 12f) / 24f).coerceIn(0f, 1f)
                val y = size.height * (1f - norm)
                drawCircle(
                    color = if (enabled) WoodChromePalette.VfdAmber else Color(0xFF56646A),
                    radius = 2.6f,
                    center = Offset(x, y)
                )
            }
        }
    }
}
