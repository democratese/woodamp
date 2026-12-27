package com.woodamp.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.woodamp.player.R

object WoodChromePalette {
    // Vintage 1970s/80s Weathered Matte Walnut Cabinet Companion Tones
    val WalnutDeep = Color(0xFF1E130B)
    val WalnutDark = Color(0xFF3A2618)
    val WalnutMid = Color(0xFF6B4C35)
    val WalnutWarm = Color(0xFF8C6648)
    val WalnutHoney = Color(0xFFB08762)
    val CabinetBackdrop = Color(0xFF1A110A)

    // Mirror Chrome Bezels, Buttons, Knobs & Faders
    val ChromeBright = Color(0xFFFAFDFF)
    val ChromeLight = Color(0xFFDDE4EB)
    val ChromeMid = Color(0xFFB1BAC4)
    val ChromeDark = Color(0xFF666F79)
    val ChromeShadow = Color(0xFF23282D)

    // Crisp silkscreened legends on natural weathered walnut wood
    val WoodLegendBright = Color(0xFFFFFBF4)
    val WoodLegendSubtle = Color(0xFFEADCC9)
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
 * Real photographic 1970s/80s weathered walnut wood-grain veneer texture
 * matched directly to vintage hi-fi stereo cabinets.
 */
@Composable
fun WalnutWoodPanel(
    modifier: Modifier = Modifier,
    seed: Int = 1
) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = R.drawable.wood_cabinet_grain),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle cabinet bevel lighting & edge vignette for 3D stereo rack depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x22FFF2E0),
                            Color(0x16000000),
                            Color(0x38000000)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0x36000000),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0x36000000)
                        )
                    )
                )
        )
    }
}

/**
 * Full photographic walnut wood-grain hi-fi stack unit where controls and visualizers
 * are inlaid directly into the real wood grain, framed by mirror-chrome trim and screws.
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
                .border(1.dp, WoodChromePalette.ChromeLight.copy(alpha = 0.65f), innerTrimShape)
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
