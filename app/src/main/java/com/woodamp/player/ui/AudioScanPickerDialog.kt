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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.woodamp.player.model.Track

/**
 * Simple, clear device audio picker dialog opened when scanning device storage.
 * Duplicates are already filtered out; each item clearly shows Title, Artist, Format (MP3/WAV),
 * Duration, and Folder name so users know exactly what they are adding to the playlist.
 */
@Composable
fun AudioScanPickerDialog(
    candidates: List<Track>,
    onConfirm: (List<Track>) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val selectedIds = remember(candidates) {
        mutableStateListOf<String>()
    }

    val visible = if (filter.isBlank()) {
        candidates
    } else {
        val q = filter.trim().lowercase()
        candidates.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q) ||
                it.formatLabel.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WoodChromePalette.WalnutDark)
                .border(2.dp, WoodChromePalette.ChromeBezelBrush, shape)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select Device Audio (${candidates.size} unique)",
                    color = WoodChromePalette.WoodLegendBright,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )

                // Simple search + Select All / Clear row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(WoodChromePalette.VfdBgTop)
                            .border(1.dp, WoodChromePalette.ChromeMid, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (filter.isEmpty()) {
                            Text(
                                text = "Search title, artist, or folder...",
                                color = WoodChromePalette.VfdCyanDim,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        BasicTextField(
                            value = filter,
                            onValueChange = { filter = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = WoodChromePalette.VfdCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            cursorBrush = SolidColor(WoodChromePalette.VfdAmber),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ChromeBevelButton(
                        label = "ALL",
                        onClick = {
                            selectedIds.clear()
                            selectedIds.addAll(visible.map { it.id })
                        },
                        fontSize = 8.sp,
                        height = 28.dp
                    )
                    ChromeBevelButton(
                        label = "NONE",
                        onClick = { selectedIds.clear() },
                        fontSize = 8.sp,
                        height = 28.dp
                    )
                }

                // Clear checklist of unique device audio files
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 320.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(WoodChromePalette.VfdBgTop)
                        .border(1.5.dp, WoodChromePalette.ChromeMid, RoundedCornerShape(5.dp))
                        .padding(4.dp)
                ) {
                    if (visible.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (candidates.isEmpty()) {
                                    "No MP3 or WAV files found on device."
                                } else {
                                    "No matching songs."
                                },
                                color = WoodChromePalette.VfdAmber,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(visible, key = { it.id }) { track ->
                                val checked = track.id in selectedIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (checked) Color(0xFF173D31) else Color.Transparent)
                                        .clickable {
                                            if (checked) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked) {
                                                if (track.id !in selectedIds) selectedIds.add(track.id)
                                            } else {
                                                selectedIds.remove(track.id)
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = WoodChromePalette.VfdAmber,
                                            uncheckedColor = WoodChromePalette.VfdCyanDim,
                                            checkmarkColor = Color.Black
                                        )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            color = if (checked) WoodChromePalette.VfdAmber else WoodChromePalette.VfdCyan,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.artist}  •  ${track.folderName}  •  ${track.formatLabel}",
                                            color = WoodChromePalette.VfdCyan.copy(alpha = 0.72f),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = formatTime(track.durationMs),
                                        color = WoodChromePalette.VfdAmber,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChromeBevelButton(
                        label = "CANCEL",
                        onClick = onDismiss,
                        fontSize = 9.sp,
                        height = 32.dp,
                        modifier = Modifier.weight(1f)
                    )
                    ChromeBevelButton(
                        label = "ADD SELECTED (${selectedIds.size})",
                        onClick = {
                            val chosen = candidates.filter { it.id in selectedIds }
                            onConfirm(chosen)
                        },
                        isActive = selectedIds.isNotEmpty(),
                        ledColor = WoodChromePalette.VfdGreen,
                        showLed = true,
                        fontSize = 9.sp,
                        height = 32.dp,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
        }
    }
}
