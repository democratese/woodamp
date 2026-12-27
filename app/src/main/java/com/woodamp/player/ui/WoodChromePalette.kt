package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

object WoodChromePalette {
    // Pronounced 1970s & 1980s Oiled American Walnut / Rosewood Veneer Palette
    val WalnutDeep = Color(0xFF1D0B03)
    val WalnutDark = Color(0xFF3A1909)
    val WalnutMid = Color(0xFF6B3514)
    val WalnutWarm = Color(0xFF9C5523)
    val WalnutHoney = Color(0xFFC27838)
    val WalnutVein = Color(0xFF210C03)
    val CabinetBackdrop = Color(0xFF1A0B04)

    // Brushed Aluminum & Mirror Chrome Accents
    val ChromeBright = Color(0xFFF6F9FC)
    val ChromeLight = Color(0xFFD8DFE6)
    val ChromeMid = Color(0xFFAEB7C0)
    val ChromeDark = Color(0xFF656E78)
    val ChromeShadow = Color(0xFF262B30)
    val FaceplateTop = Color(0xFFE0E5EB)
    val FaceplateMid = Color(0xFFC2C9D1)
    val FaceplateBottom = Color(0xFFA0A8B2)
    val EngravedInk = Color(0xFF171B20)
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

    val ChromeHorizontalBrush = Brush.verticalGradient(
        colors = listOf(ChromeBright, ChromeLight, ChromeMid, ChromeDark, ChromeLight)
    )

    val FaceplateBrush = Brush.verticalGradient(
        colors = listOf(FaceplateTop, FaceplateMid, FaceplateBottom)
    )
}

/**
 * High-contrast 1970s/80s oiled American walnut wood-grain panel with rich honey-amber
 * figure, deep espresso grain ribbons, cathedral arches, and satin varnish sheen.
 */
@Composable
fun WalnutWoodPanel(
    modifier: Modifier = Modifier,
    verticalGrain: Boolean = true,
    seed: Int = 1
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Rich warm oiled-walnut base gradient with pronounced light/dark heartwood bands
        drawRect(
            brush = if (verticalGrain) {
                Brush.horizontalGradient(
                    colors = listOf(
                        WoodChromePalette.WalnutDark,
                        WoodChromePalette.WalnutWarm,
                        WoodChromePalette.WalnutHoney,
                        WoodChromePalette.WalnutMid,
                        WoodChromePalette.WalnutWarm,
                        WoodChromePalette.WalnutDark
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        WoodChromePalette.WalnutHoney,
                        WoodChromePalette.WalnutWarm,
                        WoodChromePalette.WalnutMid,
                        WoodChromePalette.WalnutDark
                    )
                )
            }
        )

        // Pronounced cathedral grain ribbons (alternating dark espresso & warm golden veins)
        val grainLines = if (verticalGrain) 12 else 7
        for (i in 0 until grainLines) {
            val frac = (i + 0.5f) / grainLines
            val path = Path()
            val isDarkRibbon = i % 2 == 0
            val color = if (isDarkRibbon) {
                WoodChromePalette.WalnutVein.copy(alpha = if (i % 4 == 0) 0.78f else 0.52f)
            } else {
                WoodChromePalette.WalnutHoney.copy(alpha = 0.42f)
            }
            val strokeW = if (i % 3 == 0) 3.2f else if (isDarkRibbon) 2.0f else 1.4f

            if (verticalGrain) {
                val baseX = w * frac
                path.moveTo(baseX, 0f)
                val steps = 14
                for (s in 1..steps) {
                    val y = (h * s) / steps
                    val wave = sin((s * 0.65 + i * 1.15 + seed * 0.9).toDouble()).toFloat() * (w * 0.24f) +
                        cos((s * 0.35 - i * 0.7).toDouble()).toFloat() * (w * 0.10f)
                    path.lineTo((baseX + wave).coerceIn(0f, w), y)
                }
            } else {
                val baseY = h * frac
                path.moveTo(0f, baseY)
                val steps = 18
                for (s in 1..steps) {
                    val x = (w * s) / steps
                    val wave = sin((s * 0.55 + i * 1.2 + seed * 1.3).toDouble()).toFloat() * (h * 0.32f)
                    path.lineTo(x, (baseY + wave).coerceIn(0f, h))
                }
            }
            drawPath(path = path, color = color, style = Stroke(width = strokeW))
        }

        // Characteristic 70s walnut knot / cathedral figure ring on vertical cheeks
        if (verticalGrain && h > 60f) {
            val knotY = h * (0.28f + ((seed * 19) % 45) / 100f)
            val knotX = w * 0.55f
            for (ring in 1..3) {
                drawOval(
                    color = WoodChromePalette.WalnutVein.copy(alpha = 0.35f / ring),
                    topLeft = Offset(knotX - w * 0.25f * ring, knotY - ring * 10f),
                    size = Size(w * 0.5f * ring, ring * 20f),
                    style = Stroke(width = 1.6f)
                )
            }
        }

        // Fine dark open-grain wood pores
        val poreCount = if (verticalGrain) 26 else 20
        for (p in 0 until poreCount) {
            val px = ((p * 37 + seed * 13) % 97) / 97f * w
            val py = ((p * 53 + seed * 29) % 97) / 97f * h
            if (verticalGrain) {
                drawLine(
                    color = WoodChromePalette.WalnutDeep.copy(alpha = 0.45f),
                    start = Offset(px, py),
                    end = Offset(px, (py + 9f).coerceAtMost(h)),
                    strokeWidth = 0.9f
                )
            } else {
                drawLine(
                    color = WoodChromePalette.WalnutDeep.copy(alpha = 0.45f),
                    start = Offset(px, py),
                    end = Offset((px + 14f).coerceAtMost(w), py),
                    strokeWidth = 0.9f
                )
            }
        }

        // Satin lacquer sheen + chamfered cabinet bevel shadow
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x36FFE3C2), Color.Transparent, Color(0x55000000))
            )
        )
    }
}

/**
 * Wraps an 80s hi-fi stack component inside a pronounced 1970s/80s oiled walnut
 * wooden cabinet (top/bottom wood rails + thick side cheeks) with chrome divider trim
 * and brushed aluminum faceplate.
 */
@Composable
fun HiFiStackDeck(
    modifier: Modifier = Modifier,
    cheekWidth: Dp = 16.dp,
    railHeight: Dp = 6.dp,
    woodSeed: Int = 1,
    fillVertical: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(7.dp)
    val innerShape = RoundedCornerShape(3.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, outerShape)
            .clip(outerShape)
            .background(WoodChromePalette.WalnutDeep)
            .border(1.2.dp, WoodChromePalette.WalnutWarm, outerShape)
    ) {
        // Top & Bottom horizontal walnut cabinet rails
        WalnutWoodPanel(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(railHeight),
            verticalGrain = false,
            seed = woodSeed
        )
        WalnutWoodPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(railHeight),
            verticalGrain = false,
            seed = woodSeed + 7
        )

        // Brushed aluminum/chrome faceplate inset inside the walnut sleeve
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillVertical) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = cheekWidth, vertical = railHeight)
                .clip(innerShape)
                .background(WoodChromePalette.FaceplateBrush)
                .drawBehind {
                    val step = 2.5.dp.toPx()
                    var y = 0f
                    var idx = 0
                    while (y < size.height) {
                        val alpha = if (idx % 2 == 0) 0.06f else 0.03f
                        val c = if (idx % 3 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha)
                        drawLine(c, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                        idx++
                    }
                    drawLine(WoodChromePalette.ChromeBright, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 2.2f)
                    drawLine(WoodChromePalette.ChromeShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), strokeWidth = 2.2f)
                }
                .border(1.5.dp, WoodChromePalette.ChromeHorizontalBrush, innerShape)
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

        // Thick left & right walnut wood-grain side cheeks
        WalnutWoodPanel(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(cheekWidth)
                .matchParentSize(),
            verticalGrain = true,
            seed = woodSeed + 11
        )
        WalnutWoodPanel(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(cheekWidth)
                .matchParentSize(),
            verticalGrain = true,
            seed = woodSeed + 23
        )

        // Bright mirror-chrome divider trim between walnut cabinet and aluminum faceplate
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = cheekWidth - 1.dp, top = railHeight, bottom = railHeight)
                .width(2.5.dp)
                .matchParentSize()
                .background(WoodChromePalette.ChromeHorizontalBrush)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = cheekWidth - 1.dp, top = railHeight, bottom = railHeight)
                .width(2.5.dp)
                .matchParentSize()
                .background(WoodChromePalette.ChromeHorizontalBrush)
        )
    }
}

@Composable
fun ChromeScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(6.dp)) {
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
        drawCircle(color = WoodChromePalette.ChromeShadow, radius = r, style = Stroke(width = 0.7f))
        drawLine(
            color = WoodChromePalette.ChromeShadow,
            start = Offset(center.x - r * 0.55f, center.y - r * 0.55f),
            end = Offset(center.x + r * 0.55f, center.y + r * 0.55f),
            strokeWidth = 1f
        )
    }
}
