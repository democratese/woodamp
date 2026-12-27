package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

object WoodChromePalette {
    // Vivid, High-Contrast 1970s & 1980s Oiled American Walnut Palette
    val WalnutDeep = Color(0xFF1A0802)
    val WalnutDark = Color(0xFF3A1606)
    val WalnutMid = Color(0xFF703412)
    val WalnutWarm = Color(0xFFA85921)
    val WalnutHoney = Color(0xFFD6883E)
    val WalnutHighlight = Color(0xFFE9A45A)
    val WalnutVein = Color(0xFF230B02)
    val CabinetBackdrop = Color(0xFF1B0A03)

    // Mirror Chrome Bezels, Buttons, Knobs & Faders
    val ChromeBright = Color(0xFFFAFDFF)
    val ChromeLight = Color(0xFFDDE4EB)
    val ChromeMid = Color(0xFFB1BAC4)
    val ChromeDark = Color(0xFF666F79)
    val ChromeShadow = Color(0xFF23282D)

    // High-contrast silkscreened silver/cream legends on walnut wood
    val WoodLegendBright = Color(0xFFFFF7EC)
    val WoodLegendSubtle = Color(0xFFE7D0B5)
    // Engraved dark ink on chrome button caps
    val EngravedInk = Color(0xFF15191E)

    // Smoked-Glass Vacuum Fluorescent Display (VFD) & Warm Analog Dial
    val VfdBgTop = Color(0xFF050A08)
    val VfdBgBottom = Color(0xFF0C1713)
    val VfdCyan = Color(0xFF32F5C8)
    val VfdCyanDim = Color(0xFF165B4B)
    val VfdAmber = Color(0xFFFFB84D)
    val VfdAmberDim = Color(0xFF5A3B12)
    val VfdRed = Color(0xFFFF4B3E)
    val VfdGreen = Color(0xFF44E87A)
    val AnalogDialBg = Color(0xFFF3D089)
    val AnalogDialWarm = Color(0xFFE5AE54)

    val ChromeBezelBrush = Brush.linearGradient(
        colors = listOf(ChromeBright, ChromeMid, ChromeDark, ChromeLight, ChromeBright)
    )

    val ChromeHorizontalBrush = Brush.verticalGradient(
        colors = listOf(ChromeBright, ChromeLight, ChromeMid, ChromeDark, ChromeLight)
    )
}

/**
 * Density-scaled (dp.toPx) high-contrast 1970s/80s oiled American walnut wood-grain slab.
 * Uses bold cathedral grain ribbons, warm honey-amber heartwood, dark espresso veins,
 * realistic wood knots, and open-grain pores so the grain is unmistakable on high-DPI phones.
 */
@Composable
fun WalnutWoodPanel(
    modifier: Modifier = Modifier,
    seed: Int = 1
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Bold alternating warm honey-amber and rich walnut heartwood bands
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    WoodChromePalette.WalnutWarm,
                    WoodChromePalette.WalnutHoney,
                    WoodChromePalette.WalnutMid,
                    WoodChromePalette.WalnutDark,
                    WoodChromePalette.WalnutWarm,
                    WoodChromePalette.WalnutHoney,
                    WoodChromePalette.WalnutMid,
                    WoodChromePalette.WalnutDark
                )
            )
        )

        // Wide density-scaled dark-espresso and golden cathedral grain ribbons
        val grainLines = 15
        for (i in 0 until grainLines) {
            val frac = (i + 0.45f) / grainLines
            val baseY = h * frac
            val path = Path()
            val isDark = i % 2 == 0
            val color = when {
                i % 4 == 0 -> WoodChromePalette.WalnutVein.copy(alpha = 0.78f)
                isDark -> WoodChromePalette.WalnutDark.copy(alpha = 0.65f)
                else -> WoodChromePalette.WalnutHighlight.copy(alpha = 0.44f)
            }
            val strokeDp = when {
                i % 4 == 0 -> 4.2.dp
                isDark -> 2.8.dp
                else -> 2.4.dp
            }

            path.moveTo(-4.dp.toPx(), baseY)
            val steps = 16
            for (s in 1..steps) {
                val x = (w * s) / steps
                val wave = sin((s * 0.48 + i * 0.9 + seed * 1.2).toDouble()).toFloat() * (8.dp.toPx()) +
                    cos((s * 0.25 - i * 0.6 + seed).toDouble()).toFloat() * (4.dp.toPx())
                path.lineTo(x, (baseY + wave).coerceIn(-4.dp.toPx(), h + 4.dp.toPx()))
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Bold 1970s walnut cathedral figure rings / wood knots (density-scaled!)
        val knotX1 = w * (0.22f + ((seed * 17) % 24) / 100f)
        val knotY1 = h * (0.34f + ((seed * 13) % 30) / 100f)
        for (ring in 1..4) {
            val rx = (ring * 16).dp.toPx()
            val ry = (ring * 4.8f).dp.toPx()
            drawOval(
                color = WoodChromePalette.WalnutVein.copy(alpha = (0.52f / ring).coerceAtLeast(0.16f)),
                topLeft = Offset(knotX1 - rx, knotY1 - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (2.4f - ring * 0.25f).dp.toPx())
            )
        }
        val knotX2 = w * (0.74f + ((seed * 11) % 16) / 100f)
        val knotY2 = h * (0.68f - ((seed * 7) % 22) / 100f)
        for (ring in 1..3) {
            val rx = (ring * 14).dp.toPx()
            val ry = (ring * 4.2f).dp.toPx()
            drawOval(
                color = WoodChromePalette.WalnutVein.copy(alpha = (0.48f / ring).coerceAtLeast(0.16f)),
                topLeft = Offset(knotX2 - rx, knotY2 - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Density-scaled dark open-grain walnut pores
        val poreCount = 48
        val poreStroke = 1.1.dp.toPx()
        val poreLen = 10.dp.toPx()
        for (p in 0 until poreCount) {
            val px = ((p * 41 + seed * 19) % 97) / 97f * w
            val py = ((p * 61 + seed * 31) % 97) / 97f * h
            drawLine(
                color = WoodChromePalette.WalnutDeep.copy(alpha = 0.48f),
                start = Offset(px, py),
                end = Offset((px + poreLen).coerceAtMost(w), py),
                strokeWidth = poreStroke
            )
        }

        // Warm satin lacquer top sheen + subtle cabinet edge depth
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x30FFE5C4), Color.Transparent, Color(0x40000000))
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0x45000000), Color.Transparent, Color.Transparent, Color(0x45000000))
            )
        )
    }
}

/**
 * Full walnut wood-grain hi-fi stack unit where controls and visualizers are inlaid
 * directly into the wood grain, framed by mirror-chrome trim and corner screws.
 */
@Composable
fun HiFiStackDeck(
    modifier: Modifier = Modifier,
    woodSeed: Int = 1,
    fillVertical: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(8.dp)
    val innerTrimShape = RoundedCornerShape(5.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, outerShape)
            .clip(outerShape)
            .background(WoodChromePalette.WalnutDeep)
            .border(1.8.dp, WoodChromePalette.ChromeBezelBrush, outerShape)
    ) {
        WalnutWoodPanel(
            modifier = Modifier.matchParentSize(),
            seed = woodSeed
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillVertical) Modifier.fillMaxHeight() else Modifier)
                .padding(4.dp)
                .clip(innerTrimShape)
                .border(1.dp, WoodChromePalette.ChromeLight.copy(alpha = 0.62f), innerTrimShape)
                .padding(horizontal = 7.dp, vertical = 5.dp)
        ) {
            ChromeScrew(Modifier.align(Alignment.TopStart))
            ChromeScrew(Modifier.align(Alignment.TopEnd))
            ChromeScrew(Modifier.align(Alignment.BottomStart))
            ChromeScrew(Modifier.align(Alignment.BottomEnd))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillVertical) Modifier.fillMaxHeight() else Modifier)
                    .padding(horizontal = 3.dp, vertical = 1.dp),
                content = content
            )
        }
    }
}

@Composable
fun ChromeScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(6.5.dp)) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(WoodChromePalette.ChromeBright, WoodChromePalette.ChromeDark),
                center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                radius = r * 1.4f
            ),
            radius = r
        )
        drawCircle(color = WoodChromePalette.ChromeShadow, radius = r, style = Stroke(width = 0.8f))
        drawLine(
            color = WoodChromePalette.ChromeShadow,
            start = Offset(center.x - r * 0.55f, center.y - r * 0.55f),
            end = Offset(center.x + r * 0.55f, center.y + r * 0.55f),
            strokeWidth = 1f
        )
    }
}
