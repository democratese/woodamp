package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

object WoodChromePalette {
    // 1980s American Walnut & Mahogany Cabinet Tones
    val WalnutDeep = Color(0xFF1E0F07)
    val WalnutDark = Color(0xFF2E170B)
    val WalnutMid = Color(0xFF4A2713)
    val WalnutWarm = Color(0xFF69391C)
    val WalnutHighlight = Color(0xFF834A26)
    val CabinetBackdrop = Color(0xFF140A05)

    // Brushed Aluminum & Mirror Chrome Accents
    val ChromeBright = Color(0xFFF3F6FA)
    val ChromeLight = Color(0xFFD5DCE3)
    val ChromeMid = Color(0xFFAEB6BF)
    val ChromeDark = Color(0xFF6B737D)
    val ChromeShadow = Color(0xFF2B3036)
    val FaceplateTop = Color(0xFFDCE1E7)
    val FaceplateMid = Color(0xFFBDC4CC)
    val FaceplateBottom = Color(0xFF9EA6B0)
    val EngravedInk = Color(0xFF1B1F24)
    val EngravedSubtle = Color(0xFF3E454E)

    // Smoked-Glass Vacuum Fluorescent Display (VFD)
    val VfdBgTop = Color(0xFF060B09)
    val VfdBgBottom = Color(0xFF0D1814)
    val VfdBezel = Color(0xFF1F2429)
    val VfdCyan = Color(0xFF32F5C8)
    val VfdCyanDim = Color(0xFF145446)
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

    val WalnutRackBrush = Brush.horizontalGradient(
        colors = listOf(WalnutDeep, WalnutMid, WalnutWarm, WalnutDark, WalnutMid, WalnutDeep)
    )
}

/**
 * Procedural 1980s walnut wood-grain cabinet side cheek / trim panel.
 */
@Composable
fun WalnutWoodPanel(
    modifier: Modifier = Modifier,
    verticalGrain: Boolean = true
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Rich satin walnut base gradient
        drawRect(
            brush = if (verticalGrain) {
                Brush.horizontalGradient(
                    colors = listOf(
                        WoodChromePalette.WalnutDeep,
                        WoodChromePalette.WalnutMid,
                        WoodChromePalette.WalnutWarm,
                        WoodChromePalette.WalnutMid,
                        WoodChromePalette.WalnutDark
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        WoodChromePalette.WalnutWarm,
                        WoodChromePalette.WalnutMid,
                        WoodChromePalette.WalnutDark,
                        WoodChromePalette.WalnutDeep
                    )
                )
            }
        )

        // Procedural organic wood grain streaks
        val grainLines = if (verticalGrain) 14 else 10
        for (i in 0 until grainLines) {
            val frac = (i + 0.5f) / grainLines
            val path = Path()
            val darkTone = if (i % 2 == 0) Color(0x48180A03) else Color(0x308F542D)
            val strokeWidth = if (i % 3 == 0) 2.2f else 1.2f

            if (verticalGrain) {
                val baseX = w * frac
                path.moveTo(baseX, 0f)
                val steps = 10
                for (s in 1..steps) {
                    val y = (h * s) / steps
                    val wobble = sin((s * 0.8 + i * 1.3).toDouble()).toFloat() * (w * 0.14f)
                    path.lineTo((baseX + wobble).coerceIn(0f, w), y)
                }
            } else {
                val baseY = h * frac
                path.moveTo(0f, baseY)
                val steps = 14
                for (s in 1..steps) {
                    val x = (w * s) / steps
                    val wobble = sin((s * 0.7 + i * 1.1).toDouble()).toFloat() * (h * 0.18f)
                    path.lineTo(x, (baseY + wobble).coerceIn(0f, h))
                }
            }
            drawPath(path = path, color = darkTone, style = Stroke(width = strokeWidth))
        }

        // Subtle varnish specular sheen along the outer edge
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x28FFFFFF), Color.Transparent, Color(0x44000000))
            )
        )
    }
}

/**
 * Wraps an 80s hi-fi stack component (Main Receiver, Equalizer, or Playlist Deck)
 * in walnut wood-grain side cheeks, chrome bezel trim, brushed aluminum faceplate,
 * and corner Phillips-head mounting screws.
 */
@Composable
fun HiFiStackDeck(
    modifier: Modifier = Modifier,
    cheekWidth: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(8.dp)
    val innerShape = RoundedCornerShape(4.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, outerShape)
            .clip(outerShape)
            .background(WoodChromePalette.WalnutDeep)
            .border(1.dp, Color(0xFF5A341C), outerShape)
    ) {
        // Main brushed aluminum/chrome faceplate inset between the left/right walnut wood cheeks
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = cheekWidth, vertical = 4.dp)
                .clip(innerShape)
                .background(WoodChromePalette.FaceplateBrush)
                .drawBehind {
                    // Horizontal brushed aluminum hairline texture
                    val step = 3.dp.toPx()
                    var y = 0f
                    var idx = 0
                    while (y < size.height) {
                        val alpha = if (idx % 2 == 0) 0.06f else 0.03f
                        val c = if (idx % 3 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha)
                        drawLine(c, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                        idx++
                    }
                    // Top chrome bevel highlight & bottom bevel shadow
                    drawLine(WoodChromePalette.ChromeBright, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 2.5f)
                    drawLine(WoodChromePalette.ChromeShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), strokeWidth = 2.5f)
                }
                .border(1.5.dp, WoodChromePalette.ChromeHorizontalBrush, innerShape)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Corner mounting screws
            ChromeScrew(Modifier.align(Alignment.TopStart))
            ChromeScrew(Modifier.align(Alignment.TopEnd))
            ChromeScrew(Modifier.align(Alignment.BottomStart))
            ChromeScrew(Modifier.align(Alignment.BottomEnd))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                content = content
            )
        }

        // Left & right full-height walnut wood cheeks overlaid cleanly on edges
        WalnutWoodPanel(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(cheekWidth)
                .matchParentSize()
        )
        WalnutWoodPanel(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(cheekWidth)
                .matchParentSize()
        )

        // Chrome divider strips separating wood cheeks from the aluminum faceplate
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = cheekWidth - 1.dp)
                .width(2.dp)
                .matchParentSize()
                .background(WoodChromePalette.ChromeHorizontalBrush)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = cheekWidth - 1.dp)
                .width(2.dp)
                .matchParentSize()
                .background(WoodChromePalette.ChromeHorizontalBrush)
        )
    }
}

private fun Modifier.matchParentSizeOrMinHeight(): Modifier = this.height(4.dp)

@Composable
fun ChromeScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(7.dp)) {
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
        // Screw slot
        drawLine(
            color = WoodChromePalette.ChromeShadow,
            start = Offset(center.x - r * 0.55f, center.y - r * 0.55f),
            end = Offset(center.x + r * 0.55f, center.y + r * 0.55f),
            strokeWidth = 1.1f
        )
    }
}
