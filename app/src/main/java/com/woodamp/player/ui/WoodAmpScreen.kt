package com.woodamp.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.woodamp.player.model.EqPreset
import com.woodamp.player.model.PlayerUiState
import com.woodamp.player.model.RepeatMode
import kotlin.math.roundToInt

/**
 * Single-screen, non-scrolling 1970s/80s Walnut & Chrome Hi-Fi Audio Stack.
 * All three decks fit on one screen; only the playlist list and preset chips scroll internally.
 */
@Composable
fun WoodAmpScreen(
    state: PlayerUiState,
    onPlayPause: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleEqDeck: () -> Unit,
    onTogglePlaylistDeck: () -> Unit,
    onToggleEqEnabled: () -> Unit,
    onToggleLoudness: () -> Unit,
    onPreampChange: (Float) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onResetFlat: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onSelectTrack: (Int) -> Unit,
    onRemoveTrack: (Int) -> Unit,
    onPickFiles: () -> Unit,
    onScanDevice: () -> Unit,
    onLoadRadio: () -> Unit,
    onLoadDemos: () -> Unit,
    onSearchChange: (String) -> Unit,
    onDismissBanner: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        WoodChromePalette.CabinetBackdrop,
                        Color(0xFF281207),
                        WoodChromePalette.CabinetBackdrop
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Optional compact VFD status toast
            if (state.statusBanner != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(WoodChromePalette.VfdBgBottom)
                        .border(1.dp, WoodChromePalette.VfdAmber, RoundedCornerShape(3.dp))
                        .clickable(onClick = onDismissBanner)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.statusBanner,
                        color = WoodChromePalette.VfdAmber,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "OK",
                        color = WoodChromePalette.VfdCyan,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // DECK 1: MAIN STEREO RECEIVER / WINAMP TRANSPORT DECK
            MainTransportDeck(
                state = state,
                onPlay = onPlay,
                onPause = onPause,
                onStop = onStop,
                onPrevious = onPrevious,
                onNext = onNext,
                onPickFiles = onPickFiles,
                onSeek = onSeek,
                onVolumeChange = onVolumeChange,
                onBalanceChange = onBalanceChange,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onToggleEqDeck = onToggleEqDeck,
                onTogglePlaylistDeck = onTogglePlaylistDeck
            )

            // DECK 2: 10-BAND GRAPHIC EQUALIZER COMPONENT
            if (state.eqDeckExpanded) {
                EqualizerDeck(
                    state = state,
                    onToggleEq = onToggleEqEnabled,
                    onToggleLoudness = onToggleLoudness,
                    onPreampChange = onPreampChange,
                    onBandChange = onBandChange,
                    onApplyPreset = onApplyPreset,
                    onResetFlat = onResetFlat,
                    onSaveCustomPreset = onSaveCustomPreset
                )
            }

            // DECK 3: TUNER & PLAYLIST DECK (fills remaining screen height; internal LazyColumn scrolls)
            if (state.playlistDeckExpanded) {
                PlaylistDeck(
                    state = state,
                    onSelectTrack = onSelectTrack,
                    onRemoveTrack = onRemoveTrack,
                    onPickFiles = onPickFiles,
                    onScanDevice = onScanDevice,
                    onLoadRadio = onLoadRadio,
                    onLoadDemos = onLoadDemos,
                    onSearchChange = onSearchChange,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MainTransportDeck(
    state: PlayerUiState,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickFiles: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleEqDeck: () -> Unit,
    onTogglePlaylistDeck: () -> Unit
) {
    val track = state.currentTrack
    val isLive = track?.isLiveStream == true

    HiFiStackDeck(woodSeed = 1) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Engraved Brand Nameplate + Winamp EQ/PL Toggle Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "WOODAMP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = WoodChromePalette.WoodLegendBright,
                        letterSpacing = 2.4.sp
                    )
                    Text(
                        text = "HI-FI STEREO WA-880",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = WoodChromePalette.WoodLegendSubtle,
                        letterSpacing = 0.6.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChromeBevelButton(
                        label = "EQ",
                        onClick = onToggleEqDeck,
                        isActive = state.eqDeckExpanded,
                        ledColor = WoodChromePalette.VfdCyan,
                        showLed = true,
                        fontSize = 8.sp,
                        height = 23.dp
                    )
                    ChromeBevelButton(
                        label = "PL",
                        onClick = onTogglePlaylistDeck,
                        isActive = state.playlistDeckExpanded,
                        ledColor = WoodChromePalette.VfdAmber,
                        showLed = true,
                        fontSize = 8.sp,
                        height = 23.dp
                    )
                }
            }

            // Smoked-Glass VFD Display
            VfdDisplayWindow(
                trackTitle = track?.displayTitle ?: "WOODAMP WA-880 READY",
                liveNowPlaying = state.liveNowPlaying,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                bitrateKbps = track?.bitrateKbps ?: 128,
                sampleRateKhz = track?.sampleRateKhz ?: 44,
                isLiveStream = isLive,
                isPlaying = state.isPlaying,
                isPaused = state.isPaused,
                eqEnabled = state.eqEnabled,
                eqEngineLabel = state.eqEngineLabel,
                spectrumBars = state.spectrumBars,
                peakBars = state.peakBars,
                vuLeft = state.vuLeft,
                vuRight = state.vuRight
            )

            // Chrome Seek Bar
            ChromeSeekBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isLiveStream = isLive,
                onSeek = onSeek
            )

            // Compact Single Row: Chrome Rotary Volume + Balance Knobs & Shuffle/Repeat Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChromeRotaryKnob(
                        label = "VOL",
                        value = state.volume,
                        onValueChange = onVolumeChange,
                        defaultValue = 0.85f,
                        valueReadout = "${(state.volume * 100).roundToInt()}%"
                    )
                    ChromeRotaryKnob(
                        label = "BAL",
                        value = (state.balance + 1f) / 2f,
                        onValueChange = { norm -> onBalanceChange(norm * 2f - 1f) },
                        defaultValue = 0.5f,
                        valueReadout = when {
                            state.balance < -0.05f -> "L${(-state.balance * 100).roundToInt()}"
                            state.balance > 0.05f -> "R${(state.balance * 100).roundToInt()}"
                            else -> "CTR"
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChromeBevelButton(
                        label = "SHUF",
                        onClick = onToggleShuffle,
                        isActive = state.shuffleEnabled,
                        ledColor = WoodChromePalette.VfdGreen,
                        showLed = true,
                        fontSize = 7.5.sp,
                        height = 26.dp
                    )
                    ChromeBevelButton(
                        label = when (state.repeatMode) {
                            RepeatMode.OFF -> "REP"
                            RepeatMode.ALL -> "REP ALL"
                            RepeatMode.ONE -> "REP 1"
                        },
                        onClick = onCycleRepeat,
                        isActive = state.repeatMode != RepeatMode.OFF,
                        ledColor = WoodChromePalette.VfdAmber,
                        showLed = true,
                        fontSize = 7.5.sp,
                        height = 26.dp
                    )
                }
            }

            // Classic Winamp 6-Button Chrome Transport Deck
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChromeBevelButton(
                    label = "⏮",
                    onClick = onPrevious,
                    fontSize = 13.sp,
                    height = 31.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "▶",
                    onClick = onPlay,
                    isActive = state.isPlaying,
                    ledColor = WoodChromePalette.VfdGreen,
                    showLed = true,
                    fontSize = 13.sp,
                    height = 31.dp,
                    modifier = Modifier.weight(1.25f)
                )
                ChromeBevelButton(
                    label = "⏸",
                    onClick = onPause,
                    isActive = state.isPaused,
                    ledColor = WoodChromePalette.VfdAmber,
                    showLed = true,
                    fontSize = 13.sp,
                    height = 31.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "⏹",
                    onClick = onStop,
                    fontSize = 13.sp,
                    height = 31.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "⏭",
                    onClick = onNext,
                    fontSize = 13.sp,
                    height = 31.dp,
                    modifier = Modifier.weight(1f)
                )
                ChromeBevelButton(
                    label = "⏏",
                    onClick = onPickFiles,
                    fontSize = 13.sp,
                    height = 31.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
