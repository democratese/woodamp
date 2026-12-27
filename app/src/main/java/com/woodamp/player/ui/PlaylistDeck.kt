package com.woodamp.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.woodamp.player.model.PlayerUiState

@Composable
fun PlaylistDeck(
    state: PlayerUiState,
    onSelectTrack: (Int) -> Unit,
    onRemoveTrack: (Int) -> Unit,
    onPickFiles: () -> Unit,
    onScanDevice: () -> Unit,
    onLoadRadio: () -> Unit,
    onLoadDemos: () -> Unit,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = if (state.searchQuery.isBlank()) {
        state.playlist.mapIndexed { idx, track -> idx to track }
    } else {
        val q = state.searchQuery.trim().lowercase()
        state.playlist.mapIndexedNotNull { idx, track ->
            if (track.displayTitle.lowercase().contains(q) || track.album.lowercase().contains(q)) {
                idx to track
            } else null
        }
    }

    HiFiStackDeck(
        modifier = modifier,
        woodSeed = 13,
        fillVertical = true
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header row + search filter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ROCK TUNER & PLAYLIST PL-880",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = WoodChromePalette.WoodLegendBright,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${state.playlist.size} STATIONS / MP3 & WAV",
                        fontSize = 7.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = WoodChromePalette.WoodLegendSubtle
                    )
                }

                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .height(21.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(WoodChromePalette.VfdBgTop)
                        .border(1.2.dp, WoodChromePalette.ChromeBezelBrush, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "FILTER...",
                            color = WoodChromePalette.VfdCyanDim,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = WoodChromePalette.VfdCyan,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        cursorBrush = SolidColor(WoodChromePalette.VfdAmber),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Internal scrolling Winamp dark phosphor track/stream list inlaid with chrome bezel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(WoodChromePalette.VfdBgTop, WoodChromePalette.VfdBgBottom)
                        )
                    )
                    .border(1.8.dp, WoodChromePalette.ChromeBezelBrush, RoundedCornerShape(4.dp))
                    .padding(3.dp)
            ) {
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "TAP RADIO, + FILES, OR SCAN",
                            color = WoodChromePalette.VfdCyanDim,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { _, pair -> pair.second.id }
                        ) { _, (originalIndex, track) ->
                            val isCurrent = originalIndex == state.currentTrackIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (isCurrent) Color(0xFF173D31) else Color.Transparent
                                    )
                                    .clickable { onSelectTrack(originalIndex) }
                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${originalIndex + 1}. ",
                                    color = if (isCurrent) WoodChromePalette.VfdAmber else WoodChromePalette.VfdCyanDim,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = track.displayTitle,
                                    color = if (isCurrent) WoodChromePalette.VfdAmber else WoodChromePalette.VfdCyan,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (track.isLiveStream) "LIVE" else formatTime(track.durationMs),
                                    color = when {
                                        track.isLiveStream -> WoodChromePalette.VfdRed
                                        isCurrent -> WoodChromePalette.VfdAmber
                                        else -> WoodChromePalette.VfdCyan.copy(alpha = 0.7f)
                                    },
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (track.isLiveStream) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "✕",
                                    color = WoodChromePalette.VfdRed.copy(alpha = 0.75f),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .clickable { onRemoveTrack(originalIndex) }
                                        .padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Chrome Micro-Buttons Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChromeBevelButton(
                    label = "RADIO",
                    onClick = onLoadRadio,
                    fontSize = 7.5.sp,
                    height = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "+ FILES",
                    onClick = onPickFiles,
                    fontSize = 7.5.sp,
                    height = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "SCAN",
                    onClick = onScanDevice,
                    fontSize = 7.5.sp,
                    height = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "DEMO",
                    onClick = onLoadDemos,
                    fontSize = 7.5.sp,
                    height = 24.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
