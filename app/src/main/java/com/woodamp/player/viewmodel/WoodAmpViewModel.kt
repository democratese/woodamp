package com.woodamp.player.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.woodamp.player.audio.AudioEngineBridge
import com.woodamp.player.audio.DemoTrackGenerator
import com.woodamp.player.audio.FreeRadioStreams
import com.woodamp.player.audio.MusicLibraryScanner
import com.woodamp.player.audio.PresetRepository
import com.woodamp.player.audio.WoodAmpPlaybackService
import com.woodamp.player.model.EqPreset
import com.woodamp.player.model.MiddleModuleMode
import com.woodamp.player.model.PlayerUiState
import com.woodamp.player.model.RepeatMode
import com.woodamp.player.model.Track
import com.woodamp.player.model.VisualizerMode
import com.woodamp.player.model.WinampEqConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.Context
import android.media.AudioManager
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.sin

class WoodAmpViewModel(application: Application) : AndroidViewModel(application) {

    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val presetRepo = PresetRepository(application)
    private val eqController = AudioEngineBridge.equalizerController

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            volume = readDeviceVolumeFraction(),
            eqEnabled = presetRepo.loadEqEnabled(),
            loudnessEnabled = presetRepo.loadLoudnessEnabled(),
            preampDb = presetRepo.loadPreampDb(),
            bandGainsDb = presetRepo.loadBandGains(),
            activePresetName = presetRepo.loadActivePresetName(),
            customPresets = presetRepo.loadCustomPresets()
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var player: Player? = null

    private val peakLevels = FloatArray(16) { 0f }
    private var loopStartMs: Long = 0L
    private var loopEndMs: Long = 0L
    private var lastScratchSeekMs: Long = 0L
    private var lastKnobWriteMs: Long = 0L

    private fun readDeviceVolumeFraction(): Float {
        return try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            cur.toFloat() / max.toFloat()
        } catch (_: Exception) {
            0.75f
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val p = player
            _uiState.update { state ->
                state.copy(
                    isPlaying = isPlaying,
                    isPaused = !isPlaying && p != null && p.playbackState == Player.STATE_READY && p.currentPosition > 0,
                    eqEngineLabel = eqController.engineLabel
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val p = player ?: return
            val idx = p.currentMediaItemIndex
            _uiState.update { state ->
                if (idx in state.playlist.indices) {
                    val tr = state.playlist[idx]
                    state.copy(
                        currentTrackIndex = idx,
                        liveNowPlaying = null,
                        djLoopActive = false,
                        djCuePositionMs = null,
                        durationMs = if (tr.isLiveStream) 0L else p.duration.coerceAtLeast(tr.durationMs)
                    )
                } else state
            }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val title = mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            val artist = mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
            val combined = when {
                artist != null && title != null -> "$artist - $title"
                title != null -> title
                else -> null
            }
            if (combined != null && _uiState.value.currentTrack?.isLiveStream == true) {
                _uiState.update { it.copy(liveNowPlaying = combined) }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val p = player ?: return
            if (playbackState == Player.STATE_READY) {
                val isLive = _uiState.value.currentTrack?.isLiveStream == true
                val dur = if (isLive) 0L else p.duration
                _uiState.update {
                    it.copy(
                        durationMs = if (dur >= 0) dur else it.durationMs,
                        eqEngineLabel = eqController.engineLabel
                    )
                }
            }
        }
    }

    init {
        val initial = _uiState.value
        eqController.setAllBands(initial.preampDb, initial.bandGainsDb)
        eqController.setEnabled(initial.eqEnabled)
        eqController.setLoudnessEnabled(initial.loudnessEnabled)

        loadRadioStreams(autoSelect = true)
        loadDemoTracks(autoSelect = false)

        connectToPlaybackService()
        startMeterAndTurntableLoop()
    }

    private fun connectToPlaybackService() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, WoodAmpPlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    player = controller
                    controller.addListener(playerListener)
                    // Keep player at 1.0 so Android's hardware STREAM_MUSIC volume is the single source of truth
                    controller.volume = 1.0f
                    controller.repeatMode = when (_uiState.value.repeatMode) {
                        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
                        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
                    }
                    controller.shuffleModeEnabled = _uiState.value.shuffleEnabled

                    if (controller.mediaItemCount > 0) {
                        val idx = controller.currentMediaItemIndex
                        _uiState.update { state ->
                            state.copy(
                                isPlaying = controller.isPlaying,
                                currentTrackIndex = if (idx in state.playlist.indices) idx else state.currentTrackIndex,
                                eqEngineLabel = eqController.engineLabel
                            )
                        }
                    } else if (_uiState.value.playlist.isNotEmpty()) {
                        syncPlaylistToPlayer(
                            startIndex = _uiState.value.currentTrackIndex.coerceAtLeast(0),
                            autoPlay = false
                        )
                    }
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(app)
        )
    }

    fun attachVisualizerIfPermitted() {
        AudioEngineBridge.attachVisualizerIfPermitted()
    }

    private fun startMeterAndTurntableLoop() {
        viewModelScope.launch {
            var tick = 0L
            while (isActive) {
                delay(50L)
                tick++
                val p = player
                val playing = p?.isPlaying == true
                val pos = if (p != null && p.playbackState != Player.STATE_IDLE) {
                    p.currentPosition.coerceAtLeast(0L)
                } else 0L
                val state = _uiState.value
                val isLive = state.currentTrack?.isLiveStream == true
                val dur = if (isLive) 0L else (p?.duration?.takeIf { it > 0 } ?: state.currentTrack?.durationMs ?: 0L)

                // Sync volume knob smoothly with Android's real hardware STREAM_MUSIC volume
                val hwVol = if (System.currentTimeMillis() - lastKnobWriteMs > 350L) {
                    readDeviceVolumeFraction()
                } else {
                    state.volume
                }

                // Handle live DJ stutter loop if active on non-live track
                if (playing && state.djLoopActive && !isLive && p != null && loopEndMs > loopStartMs && pos >= loopEndMs) {
                    p.seekTo(loopStartMs)
                }

                val targetBars = if (playing) {
                    val live = AudioEngineBridge.liveFftSpectrum
                    if (live != null) {
                        live.toList()
                    } else {
                        computeReactiveSpectrum(
                            tick = tick,
                            volume = hwVol,
                            eqEnabled = state.eqEnabled,
                            preampDb = state.preampDb,
                            bandsDb = state.bandGainsDb
                        )
                    }
                } else {
                    List(16) { 0f }
                }

                val smoothed = state.spectrumBars.mapIndexed { i, prev ->
                    val next = targetBars[i]
                    if (next > prev) prev * 0.35f + next * 0.65f else (prev * 0.78f).coerceAtLeast(0f)
                }

                for (i in 0 until 16) {
                    if (smoothed[i] >= peakLevels[i]) {
                        peakLevels[i] = smoothed[i]
                    } else {
                        peakLevels[i] = (peakLevels[i] - 0.018f).coerceAtLeast(smoothed[i])
                    }
                }

                val waveform = if (playing) {
                    val liveWave = AudioEngineBridge.liveWaveform
                    if (liveWave != null) {
                        liveWave.toList()
                    } else {
                        computeReactiveWaveform(tick, hwVol, smoothed)
                    }
                } else {
                    List(48) { 0f }
                }

                val avgEnergy = smoothed.average().toFloat()
                val jitterL = if (playing) (sin(tick * 0.37) * 0.06).toFloat() else 0f
                val jitterR = if (playing) (sin(tick * 0.43 + 1.1) * 0.06).toFloat() else 0f

                val speedFactor = (1f + state.djPitchPercent / 100f).coerceIn(0.75f, 1.25f)
                val nextAngle = if (playing && !state.djIsScratching && !state.djIsBraking) {
                    (state.djPlatterAngleDeg + 10f * speedFactor) % 360f
                } else {
                    state.djPlatterAngleDeg
                }

                _uiState.update {
                    it.copy(
                        volume = hwVol,
                        isPlaying = playing,
                        positionMs = pos,
                        durationMs = dur,
                        djPlatterAngleDeg = nextAngle,
                        spectrumBars = smoothed,
                        peakBars = peakLevels.toList(),
                        waveformSamples = waveform,
                        vuLeft = if (playing) (avgEnergy * 1.28f + jitterL).coerceIn(0f, 1f) else (it.vuLeft * 0.72f),
                        vuRight = if (playing) (avgEnergy * 1.28f + jitterR).coerceIn(0f, 1f) else (it.vuRight * 0.72f)
                    )
                }
            }
        }
    }

    private fun computeReactiveSpectrum(
        tick: Long,
        volume: Float,
        eqEnabled: Boolean,
        preampDb: Float,
        bandsDb: List<Float>
    ): List<Float> {
        val t = tick * 0.14
        val preampScale = if (eqEnabled) (1f + preampDb / 24f).coerceIn(0.55f, 1.45f) else 1f
        return List(16) { idx ->
            val eqIdx = ((idx * 9) / 15).coerceIn(0, 9)
            val eqBoost = if (eqEnabled) (1f + bandsDb[eqIdx] / 18f).coerceIn(0.35f, 1.65f) else 1f
            val baseWave = 0.42f +
                0.28f * sin(t * (1.1 + idx * 0.19) + idx * 0.7).toFloat() +
                0.18f * abs(sin(t * 0.65 - idx * 0.35)).toFloat()
            val tilt = 1.05f - (idx / 28f)
            (baseWave * tilt * eqBoost * preampScale * (0.35f + 0.65f * volume)).coerceIn(0.05f, 1f)
        }
    }

    private fun computeReactiveWaveform(tick: Long, volume: Float, bars: List<Float>): List<Float> {
        val low = bars.take(4).average().toFloat()
        val mid = bars.drop(4).take(6).average().toFloat()
        val high = bars.drop(10).average().toFloat()
        val phase = tick * 0.45
        val amp = (0.35f + 0.65f * volume)
        return List(48) { i ->
            val x = i / 48.0 * Math.PI * 4.0
            val s = low * sin(x + phase) * 0.65 +
                mid * sin(x * 2.3 - phase * 1.4) * 0.35 +
                high * sin(x * 5.1 + phase * 2.1) * 0.22
            (s.toFloat() * amp).coerceIn(-0.95f, 0.95f)
        }
    }

    // ---- Visualizer & Modular Deck Switching ----

    fun cycleVisualizerMode() {
        val modes = VisualizerMode.entries
        _uiState.update { state ->
            val nextIdx = (modes.indexOf(state.visualizerMode) + 1) % modes.size
            state.copy(visualizerMode = modes[nextIdx])
        }
    }

    fun toggleMiddleModuleMode() {
        _uiState.update { state ->
            val next = if (state.middleModuleMode == MiddleModuleMode.EQUALIZER) {
                MiddleModuleMode.TURNTABLE
            } else {
                MiddleModuleMode.EQUALIZER
            }
            state.copy(middleModuleMode = next, middleDeckExpanded = true)
        }
    }

    fun toggleMiddleDeckExpanded() {
        _uiState.update { it.copy(middleDeckExpanded = !it.middleDeckExpanded) }
    }

    fun togglePlaylistDeckExpanded() {
        _uiState.update { it.copy(playlistDeckExpanded = !it.playlistDeckExpanded) }
    }

    // ---- Multi-Touch DJ Turntable / Remix Controls ----

    fun setDjPitchPercent(percent: Float) {
        val clamped = percent.coerceIn(-25f, 25f)
        val snapped = if (abs(clamped) < 1.2f) 0f else clamped
        _uiState.update { it.copy(djPitchPercent = snapped) }
        applyCurrentPlaybackRate()
    }

    fun onJogScratchStart() {
        _uiState.update { it.copy(djIsScratching = true) }
        // Slight vinyl resistance while finger touches platter
        if (_uiState.value.currentTrack?.isLiveStream != true) {
            player?.playbackParameters = PlaybackParameters(0.65f, 0.72f)
        }
    }

    fun onJogScratchDelta(deltaDegrees: Float) {
        _uiState.update { state ->
            val nextAngle = ((state.djPlatterAngleDeg + deltaDegrees) % 360f + 360f) % 360f
            state.copy(djPlatterAngleDeg = nextAngle)
        }
        val p = player ?: return
        val state = _uiState.value
        val isLive = state.currentTrack?.isLiveStream == true

        if (!isLive && state.durationMs > 0L) {
            val now = System.currentTimeMillis()
            // Scrub ~14ms per degree of platter spin, throttled smoothly for crisp audio scratch response
            if (now - lastScratchSeekMs >= 45L && abs(deltaDegrees) > 1.2f) {
                lastScratchSeekMs = now
                val deltaMs = (deltaDegrees * 16f).toLong()
                val target = (p.currentPosition + deltaMs).coerceIn(0L, state.durationMs)
                p.seekTo(target)
                val scratchPitch = (1.0f + (deltaDegrees / 28f)).coerceIn(0.45f, 1.85f)
                p.playbackParameters = PlaybackParameters(scratchPitch, scratchPitch)
            }
        } else {
            // On live radio streams, jog wheel bends pitch/speed for live vinyl-nudge remixing
            val bend = (1.0f + (deltaDegrees / 30f)).coerceIn(0.6f, 1.45f)
            p.playbackParameters = PlaybackParameters(bend, bend)
        }
    }

    fun onJogScratchEnd() {
        _uiState.update { it.copy(djIsScratching = false) }
        applyCurrentPlaybackRate()
    }

    fun setDjBrake(braking: Boolean) {
        _uiState.update { it.copy(djIsBraking = braking) }
        val p = player ?: return
        if (braking) {
            p.playbackParameters = PlaybackParameters(0.32f, 0.42f)
        } else {
            applyCurrentPlaybackRate()
        }
    }

    fun toggleDjLoop() {
        val p = player ?: return
        val state = _uiState.value
        if (state.currentTrack?.isLiveStream == true) return
        val next = !state.djLoopActive
        if (next) {
            val cur = p.currentPosition.coerceAtLeast(0L)
            loopStartMs = cur
            loopEndMs = (cur + 1800L).coerceAtMost(state.durationMs.takeIf { it > 0L } ?: (cur + 1800L))
        }
        _uiState.update { it.copy(djLoopActive = next) }
    }

    fun triggerDjCue() {
        val p = player ?: return
        val state = _uiState.value
        if (state.currentTrack?.isLiveStream == true) return
        val existingCue = state.djCuePositionMs
        if (existingCue == null) {
            _uiState.update { it.copy(djCuePositionMs = p.currentPosition.coerceAtLeast(0L)) }
        } else {
            p.seekTo(existingCue)
            if (!p.isPlaying) p.play()
        }
    }

    fun resetDjDeck() {
        _uiState.update {
            it.copy(
                djPitchPercent = 0f,
                djLoopActive = false,
                djCuePositionMs = null,
                djIsBraking = false,
                djIsScratching = false
            )
        }
        applyCurrentPlaybackRate()
    }

    private fun applyCurrentPlaybackRate() {
        val p = player ?: return
        val state = _uiState.value
        if (state.djIsBraking) return
        val rate = (1f + state.djPitchPercent / 100f).coerceIn(0.75f, 1.25f)
        p.playbackParameters = PlaybackParameters(rate, rate)
    }

    // ---- Transport Controls ----

    fun playOrPause() {
        val p = player ?: return
        val state = _uiState.value
        if (state.playlist.isEmpty()) {
            loadRadioStreams(autoSelect = true)
            return
        }
        if (p.isPlaying) {
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_IDLE || p.mediaItemCount == 0) {
                syncPlaylistToPlayer(startIndex = state.currentTrackIndex.coerceAtLeast(0), autoPlay = true)
            } else {
                p.play()
            }
        }
    }

    fun play() {
        val p = player ?: return
        val state = _uiState.value
        if (state.playlist.isEmpty()) return
        if (p.playbackState == Player.STATE_IDLE || p.mediaItemCount != state.playlist.size) {
            syncPlaylistToPlayer(startIndex = state.currentTrackIndex.coerceAtLeast(0), autoPlay = true)
        } else {
            p.play()
        }
    }

    fun pause() {
        val p = player ?: return
        if (p.isPlaying) p.pause()
    }

    fun stop() {
        val p = player ?: return
        p.pause()
        p.seekTo(0L)
        _uiState.update { it.copy(isPlaying = false, isPaused = false, positionMs = 0L, djLoopActive = false) }
    }

    fun nextTrack() {
        val p = player ?: return
        if (p.mediaItemCount == 0) return
        if (p.hasNextMediaItem()) {
            p.seekToNextMediaItem()
            p.play()
        } else if (_uiState.value.playlist.isNotEmpty()) {
            p.seekTo(0, 0L)
            p.play()
        }
    }

    fun previousTrack() {
        val p = player ?: return
        if (p.mediaItemCount == 0) return
        if (p.currentPosition > 3500L && _uiState.value.currentTrack?.isLiveStream != true) {
            p.seekTo(0L)
        } else if (p.hasPreviousMediaItem()) {
            p.seekToPreviousMediaItem()
            p.play()
        } else {
            p.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val p = player ?: return
        p.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun selectTrack(index: Int, autoPlay: Boolean = true) {
        val list = _uiState.value.playlist
        if (index !in list.indices) return
        val p = player
        if (p == null || p.mediaItemCount != list.size) {
            syncPlaylistToPlayer(startIndex = index, autoPlay = autoPlay)
        } else {
            p.seekTo(index, 0L)
            if (autoPlay) p.play()
        }
        _uiState.update { it.copy(currentTrackIndex = index, liveNowPlaying = null, djLoopActive = false, djCuePositionMs = null) }
    }

    fun selectMiddleModule(mode: MiddleModuleMode) {
        _uiState.update { it.copy(middleModuleMode = mode, middleDeckExpanded = true) }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        lastKnobWriteMs = System.currentTimeMillis()
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val targetIdx = (clamped * max).roundToInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0)
        } catch (_: Exception) {
        }
        _uiState.update { it.copy(volume = clamped) }
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        player?.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        player?.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _uiState.update { it.copy(repeatMode = next) }
    }

    // ---- Equalizer Controls ----

    fun toggleEqEnabled() {
        val next = !_uiState.value.eqEnabled
        eqController.setEnabled(next)
        _uiState.update { it.copy(eqEnabled = next) }
        persistEqState()
    }

    fun toggleLoudness() {
        val next = !_uiState.value.loudnessEnabled
        eqController.setLoudnessEnabled(next)
        _uiState.update { it.copy(loudnessEnabled = next) }
        persistEqState()
    }

    fun setPreamp(db: Float) {
        val clamped = db.coerceIn(WinampEqConfig.MIN_DB, WinampEqConfig.MAX_DB)
        eqController.setPreamp(clamped)
        _uiState.update { it.copy(preampDb = clamped, activePresetName = "Custom") }
        persistEqState()
    }

    fun setBandGain(index: Int, db: Float) {
        if (index !in 0 until 10) return
        val clamped = db.coerceIn(WinampEqConfig.MIN_DB, WinampEqConfig.MAX_DB)
        eqController.setBandGain(index, clamped)
        _uiState.update { state ->
            val updated = state.bandGainsDb.toMutableList().apply { this[index] = clamped }
            state.copy(bandGainsDb = updated, activePresetName = "Custom")
        }
        persistEqState()
    }

    fun applyPreset(preset: EqPreset) {
        eqController.setAllBands(preset.preampDb, preset.bandsDb)
        _uiState.update {
            it.copy(
                preampDb = preset.preampDb,
                bandGainsDb = preset.bandsDb,
                activePresetName = preset.name
            )
        }
        persistEqState()
    }

    fun resetEqFlat() {
        applyPreset(WinampEqConfig.BUILTIN_PRESETS.first { it.name == "Flat" })
    }

    fun saveCustomPreset(rawName: String) {
        val clean = rawName.trim().take(24)
        if (clean.isBlank()) return
        val state = _uiState.value
        val newPreset = EqPreset(
            name = clean,
            preampDb = state.preampDb,
            bandsDb = state.bandGainsDb,
            isCustom = true
        )
        val updated = state.customPresets.filterNot { it.name.equals(clean, ignoreCase = true) } + newPreset
        presetRepo.saveCustomPresets(updated)
        _uiState.update {
            it.copy(
                customPresets = updated,
                activePresetName = clean
            )
        }
        persistEqState()
    }

    private fun persistEqState() {
        val s = _uiState.value
        presetRepo.saveCurrentState(
            eqEnabled = s.eqEnabled,
            loudnessEnabled = s.loudnessEnabled,
            preampDb = s.preampDb,
            bandGainsDb = s.bandGainsDb,
            activePresetName = s.activePresetName
        )
    }

    // ---- Playlist & Deduplicated Device Scan Picker ----

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun loadRadioStreams(autoSelect: Boolean = false) {
        val streams = FreeRadioStreams.getStreams()
        val current = _uiState.value.playlist
        val nonStreams = current.filterNot { it.isLiveStream }
        val merged = streams + nonStreams
        val newIndex = if (autoSelect || _uiState.value.currentTrackIndex < 0) 0 else _uiState.value.currentTrackIndex.coerceIn(0, (merged.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                playlist = merged,
                currentTrackIndex = newIndex,
                durationMs = if (merged.getOrNull(newIndex)?.isLiveStream == true) 0L else (merged.getOrNull(newIndex)?.durationMs ?: it.durationMs)
            )
        }
        syncPlaylistToPlayer(startIndex = newIndex, autoPlay = player?.isPlaying == true)
    }

    fun loadDemoTracks(autoSelect: Boolean = false) {
        viewModelScope.launch {
            val demos = withContext(Dispatchers.IO) {
                DemoTrackGenerator.ensureDemoTracks(getApplication())
            }
            val current = _uiState.value.playlist
            val merged = current.filterNot { it.isBuiltInDemo } + demos
            val newIndex = if (autoSelect && _uiState.value.currentTrackIndex < 0) 0 else _uiState.value.currentTrackIndex.coerceIn(0, (merged.size - 1).coerceAtLeast(0))
            _uiState.update {
                it.copy(
                    playlist = merged,
                    currentTrackIndex = newIndex,
                    durationMs = if (merged.getOrNull(newIndex)?.isLiveStream == true) 0L else (merged.getOrNull(newIndex)?.durationMs ?: it.durationMs)
                )
            }
            if ((player?.mediaItemCount ?: 0) == 0 && merged.isNotEmpty()) {
                syncPlaylistToPlayer(startIndex = newIndex, autoPlay = false)
            }
        }
    }

    fun openDeviceScanPicker() {
        viewModelScope.launch {
            val scanned = withContext(Dispatchers.IO) {
                MusicLibraryScanner.scanDeviceAudio(getApplication())
            }
            _uiState.update {
                it.copy(
                    scannedCandidates = scanned,
                    showScanPicker = true
                )
            }
        }
    }

    fun dismissScanPicker() {
        _uiState.update { it.copy(showScanPicker = false) }
    }

    fun addSelectedTracks(selected: List<Track>) {
        if (selected.isEmpty()) {
            dismissScanPicker()
            return
        }
        val existing = _uiState.value.playlist
        val existingKeys = existing.map {
            MusicLibraryScanner.normalizeKey(it.title, it.artist, it.durationMs)
        }.toSet()
        val existingUris = existing.map { it.uri }.toSet()

        val uniqueNew = selected.filter { tr ->
            tr.uri !in existingUris &&
                MusicLibraryScanner.normalizeKey(tr.title, tr.artist, tr.durationMs) !in existingKeys
        }

        val combined = existing + uniqueNew
        val idx = if (_uiState.value.currentTrackIndex < 0 && combined.isNotEmpty()) 0 else _uiState.value.currentTrackIndex
        _uiState.update {
            it.copy(
                playlist = combined,
                currentTrackIndex = idx,
                showScanPicker = false
            )
        }
        if (uniqueNew.isNotEmpty()) {
            syncPlaylistToPlayer(startIndex = idx.coerceAtLeast(0), autoPlay = player?.isPlaying == true)
        }
    }

    fun importAudioUris(uris: List<Uri>, autoPlayFirstImported: Boolean = true) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    try {
                        app.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {}
                    MusicLibraryScanner.inspectUri(app, uri)
                }
            }
            val existing = _uiState.value.playlist
            val existingKeys = existing.map { MusicLibraryScanner.normalizeKey(it.title, it.artist, it.durationMs) }.toSet()
            val deduped = imported.filter { MusicLibraryScanner.normalizeKey(it.title, it.artist, it.durationMs) !in existingKeys }
            if (deduped.isEmpty()) return@launch

            val startIdx = existing.size
            val updated = existing + deduped
            val targetIdx = if (autoPlayFirstImported) startIdx else _uiState.value.currentTrackIndex.coerceAtLeast(0)
            _uiState.update {
                it.copy(
                    playlist = updated,
                    currentTrackIndex = targetIdx
                )
            }
            syncPlaylistToPlayer(startIndex = targetIdx, autoPlay = autoPlayFirstImported)
        }
    }

    fun removeTrack(index: Int) {
        val current = _uiState.value.playlist
        if (index !in current.indices) return
        val updated = current.toMutableList().apply { removeAt(index) }
        val wasPlaying = player?.isPlaying == true
        val newIndex = when {
            updated.isEmpty() -> -1
            index < _uiState.value.currentTrackIndex -> _uiState.value.currentTrackIndex - 1
            index == _uiState.value.currentTrackIndex -> index.coerceAtMost(updated.lastIndex)
            else -> _uiState.value.currentTrackIndex
        }
        _uiState.update { it.copy(playlist = updated, currentTrackIndex = newIndex) }
        if (updated.isEmpty()) {
            player?.stop()
            player?.clearMediaItems()
        } else {
            syncPlaylistToPlayer(startIndex = newIndex.coerceAtLeast(0), autoPlay = wasPlaying)
        }
    }

    private fun syncPlaylistToPlayer(startIndex: Int, autoPlay: Boolean) {
        val p = player ?: return
        val list = _uiState.value.playlist
        if (list.isEmpty()) return
        val items = list.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .build()
                )
                .build()
        }
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        p.setMediaItems(items, safeIdx, 0L)
        p.prepare()
        applyCurrentPlaybackRate()
        if (autoPlay) {
            p.play()
        }
    }

    override fun onCleared() {
        super.onCleared()
        player?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        player = null
        controllerFuture = null
    }
}
