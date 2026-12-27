package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

object WoodChromePalette {
    // Rich 1970s & 1980s Oiled American Walnut Wood-Grain Stack Palette
    val WalnutDeep = Color(0xFF1A0A03)
    val WalnutDark = Color(0xFF361607)
    val WalnutMid = Color(0xFF633012)
    val WalnutWarm = Color(0xFF944F1F)
    val WalnutHoney = Color(0xFFBE7232)
    val WalnutVein = Color(0xFF1E0B02)
    val CabinetBackdrop = Color(0xFF120702)

    // Mirror Chrome Bezels, Buttons, Knobs & Faders
    val ChromeBright = Color(0xFFFAFDFF)
    val ChromeLight = Color(0xFFDDE4EB)
    val ChromeMid = Color(0xFFB1BAC4)
    val ChromeDark = Color(0xFF666F79)
    val ChromeShadow = Color(0xFF23282D)

    // Silkscreened legends on walnut wood (warm brushed chrome / silver ink)
    val WoodLegendBright = Color(0xFFF6EFE6)
    val WoodLegendSubtle = Color(0xFFD8C2A8)
    // Engraved dark ink on chrome button caps
    val EngravedInk = Color(0xFF161A1F)
    val EngravedSubtle = Color(0xFF3B424B)

    // Smoked-Glass Vacuum Fluorescent Display (VFD)
    val VfdBgTop = Color(0xFF050A08)
    val VfdBgBottom = Color(0xFF0C1713)
    val VfdBezel = Color(0xFF1E2328)
    val VfdCyan = Color(0xFF32F5C8)
    val VfdCyanDim = Color(0xFF165B4B)
    val VfdAmber = Color(0xFFFFB84D)
    val VfdAmberDim = Color(0xFF5A3B12)
    val VfdRed = Color(0xFFFF4B3E)
    val VfdGreen = Color(0xFF44E87A)

    val ChromeBezelBrush = Brush.linearGradient(
        colors = listOf(ChromeBright, ChromeMid, ChromeDark, ChromeLight, ChromeBright)
    )

    val ChromeHorizontalBrush = Brush.verticalGradient(
        colors = listOf(ChromeBright, ChromeLight, ChromeMid, ChromeDark, ChromeLight)
    )
}

/**
 * Full-panel procedural 1970s/80s oiled American walnut wood grain with bold horizontal
 * cathedral grain ribbons, warm honey-amber figure, dark espresso veins, knots, and satin sheen.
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

        // Warm heartwood vertical tonal band variation across the wood slab
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    WoodChromePalette.WalnutWarm,
                    WoodChromePalette.WalnutMid,
                    WoodChromePalette.WalnutHoney,
                    WoodChromePalette.WalnutMid,
                    WoodChromePalette.WalnutDark,
                    WoodChromePalette.WalnutWarm,
                    WoodChromePalette.WalnutDark
                )
            )
        )

        // Pronounced horizontal cathedral grain ribbons spanning the entire deck
        val grainLines = 22
        for (i in 0 until grainLines) {
            val frac = (i + 0.5f) / grainLines
            val baseY = h * frac
            val path = Path()
            val isDarkRibbon = i % 2 == 0
            val color = if (isDarkRibbon) {
                WoodChromePalette.WalnutVein.copy(alpha = if (i % 4 == 0) 0.72f else 0.48f)
            } else {
                WoodChromePalette.WalnutHoney.copy(alpha = 0.36f)
            }
            val strokeW = when {
                i % 5 == 0 -> 3.6f
                isDarkRibbon -> 2.1f
                else -> 1.5f
            }

            path.moveTo(0f, baseY)
            val steps = 22
            for (s in 1..steps) {
                val x = (w * s) / steps
                val wave = sin((s * 0.42 + i * 0.85 + seed * 1.1).toDouble()).toFloat() * (h * 0.045f) +
                    cos((s * 0.23 - i * 0.5 + seed).toDouble()).toFloat() * (h * 0.028f)
                path.lineTo(x, (baseY + wave).coerceIn(0f, h))
            }
            drawPath(path = path, color = color, style = Stroke(width = strokeW))
        }

        // Characteristic 70s/80s walnut cathedral figure rings / subtle wood knots
        val knotX1 = w * (0.20f + ((seed * 17) % 25) / 100f)
        val knotY1 = h * (0.32f + ((seed * 13) % 35) / 100f)
        for (ring in 1..4) {
            drawOval(
                color = WoodChromePalette.WalnutVein.copy(alpha = 0.30f / ring),
                topLeft = Offset(knotX1 - ring * 26f, knotY1 - ring * 7.5f),
                size = Size(ring * 52f, ring * 15f),
                style = Stroke(width = 1.8f)
            )
        }
        val knotX2 = w * (0.72f + ((seed * 11) % 18) / 100f)
        val knotY2 = h * (0.64f - ((seed * 7) % 24) / 100f)
        for (ring in 1..3) {
            drawOval(
                color = WoodChromePalette.WalnutVein.copy(alpha = 0.28f / ring),
                topLeft = Offset(knotX2 - ring * 22f, knotY2 - ring * 6.5f),
                size = Size(ring * 44f, ring * 13f),
                style = Stroke(width = 1.6f)
            )
        }

        // Fine dark open-grain walnut pores across the veneer
        val poreCount = 55
        for (p in 0 until poreCount) {
            val px = ((p * 41 + seed * 19) % 97) / 97f * w
            val py = ((p * 61 + seed * 31) % 97) / 97f * h
            drawLine(
                color = WoodChromePalette.WalnutDeep.copy(alpha = 0.38f),
                start = Offset(px, py),
                end = Offset((px + 18f).coerceAtMost(w), py),
                strokeWidth = 1f
            )
        }

        // Warm satin lacquer sheen + recessed edge vignette for realistic 3D cabinet depth
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x30FFE2C0), Color.Transparent, Color(0x4A000000))
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0x52000000), Color.Transparent, Color.Transparent, Color(0x52000000))
            )
        )
    }
}

/**
 * Full walnut wood-grain hi-fi stack component where controls and VFD displays are
 * inlaid directly into the wood grain, framed by bright mirror-chrome trim and corner screws.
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
            .shadow(10.dp, outerShape)
            .clip(outerShape)
            .background(WoodChromePalette.WalnutDeep)
            .border(1.5.dp, WoodChromePalette.ChromeBezelBrush, outerShape)
    ) {
        // Full-bleed rich walnut wood grain backing the entire deck!
        WalnutWoodPanel(
            modifier = Modifier.matchParentSize(),
            seed = woodSeed
        )

        // Subtle inner chrome pinstripe inset framing the inlaid controls
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillVertical) Modifier.fillMaxHeight() else Modifier)
                .padding(4.dp)
                .clip(innerTrimShape)
                .border(1.dp, WoodChromePalette.ChromeLight.copy(alpha = 0.55f), innerTrimShape)
                .padding(horizontal = 8.dp, vertical = 6.dp)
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
