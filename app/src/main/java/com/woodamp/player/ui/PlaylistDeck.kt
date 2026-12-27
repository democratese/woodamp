package com.woodamp.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
    onLoadDemos: () -> Unit,
    onClearPlaylist: () -> Unit,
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

    HiFiStackDeck(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PLAYLIST DECK PL-880",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = WoodChromePalette.EngravedInk,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "${state.playlist.size} TRACKS LOADED",
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = WoodChromePalette.EngravedSubtle
                    )
                }

                // Search filter box inside brushed faceplate
                Box(
                    modifier = Modifier
                        .width(142.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(WoodChromePalette.VfdBgTop)
                        .border(1.dp, WoodChromePalette.VfdBezel, RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "FILTER TRACKS...",
                            color = WoodChromePalette.VfdCyanDim,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = WoodChromePalette.VfdCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        cursorBrush = SolidColor(WoodChromePalette.VfdAmber),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Winamp Dark Phosphor Playlist Window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 210.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(WoodChromePalette.VfdBgTop, WoodChromePalette.VfdBgBottom)
                        )
                    )
                    .border(1.5.dp, WoodChromePalette.VfdBezel, RoundedCornerShape(4.dp))
                    .padding(4.dp)
            ) {
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NO TRACKS IN QUEUE\nTAP ADD FILES OR SCAN PHONE",
                            color = WoodChromePalette.VfdCyanDim,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${originalIndex + 1}. ",
                                    color = if (isCurrent) WoodChromePalette.VfdAmber else WoodChromePalette.VfdCyanDim,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = track.displayTitle,
                                    color = if (isCurrent) WoodChromePalette.VfdAmber else WoodChromePalette.VfdCyan,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = formatTime(track.durationMs),
                                    color = if (isCurrent) WoodChromePalette.VfdAmber else WoodChromePalette.VfdCyan.copy(alpha = 0.7f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "✕",
                                    color = WoodChromePalette.VfdRed.copy(alpha = 0.75f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .clickable { onRemoveTrack(originalIndex) }
                                        .padding(horizontal = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Chrome Micro-Buttons Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ChromeBevelButton(
                    label = "+ ADD FILES",
                    onClick = onPickFiles,
                    fontSize = 8.sp,
                    height = 28.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "SCAN PHONE",
                    onClick = onScanDevice,
                    fontSize = 8.sp,
                    height = 28.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "DEMO TAPE",
                    onClick = onLoadDemos,
                    fontSize = 8.sp,
                    height = 28.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "CLEAR",
                    onClick = onClearPlaylist,
                    fontSize = 8.sp,
                    height = 28.dp
                )
            }
        }
    }
}
