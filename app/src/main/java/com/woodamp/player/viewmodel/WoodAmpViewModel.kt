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
import com.woodamp.player.model.PlayerUiState
import com.woodamp.player.model.RepeatMode
import com.woodamp.player.model.Track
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
import kotlin.math.abs
import kotlin.math.sin

class WoodAmpViewModel(application: Application) : AndroidViewModel(application) {

    private val presetRepo = PresetRepository(application)
    private val eqController = AudioEngineBridge.equalizerController

    private val _uiState = MutableStateFlow(
        PlayerUiState(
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

        // Pre-load verified free rock radio streams + built-in demo tracks
        loadRadioStreams(autoSelect = true, silent = true)
        loadDemoTracks(autoSelect = false)

        connectToPlaybackService()
        startMeterAndPositionLoop()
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
                    controller.volume = _uiState.value.volume
                    controller.repeatMode = when (_uiState.value.repeatMode) {
                        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
                        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
                    }
                    controller.shuffleModeEnabled = _uiState.value.shuffleEnabled

                    // If service is already playing in background, sync UI to it; else load our playlist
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
                    // Service connection failed
                }
            },
            ContextCompat.getMainExecutor(app)
        )
    }

    fun attachVisualizerIfPermitted() {
        AudioEngineBridge.attachVisualizerIfPermitted()
    }

    private fun startMeterAndPositionLoop() {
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
                val isLive = _uiState.value.currentTrack?.isLiveStream == true
                val dur = if (isLive) 0L else (p?.duration?.takeIf { it > 0 } ?: _uiState.value.currentTrack?.durationMs ?: 0L)

                val state = _uiState.value
                val targetBars = if (playing) {
                    val live = AudioEngineBridge.liveFftSpectrum
                    if (live != null) {
                        live.toList()
                    } else {
                        computeReactiveSpectrum(
                            tick = tick,
                            volume = state.volume,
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

                val avgEnergy = smoothed.average().toFloat()
                val leftBal = (1f - state.balance.coerceAtLeast(0f)).coerceIn(0.15f, 1f)
                val rightBal = (1f + state.balance.coerceAtMost(0f)).coerceIn(0.15f, 1f)
                val jitterL = if (playing) (sin(tick * 0.37) * 0.06).toFloat() else 0f
                val jitterR = if (playing) (sin(tick * 0.43 + 1.1) * 0.06).toFloat() else 0f

                _uiState.update {
                    it.copy(
                        isPlaying = playing,
                        positionMs = pos,
                        durationMs = dur,
                        spectrumBars = smoothed,
                        peakBars = peakLevels.toList(),
                        vuLeft = if (playing) ((avgEnergy * 1.25f + jitterL) * leftBal).coerceIn(0f, 1f) else (it.vuLeft * 0.7f),
                        vuRight = if (playing) ((avgEnergy * 1.25f + jitterR) * rightBal).coerceIn(0f, 1f) else (it.vuRight * 0.7f)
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
        _uiState.update { it.copy(isPlaying = false, isPaused = false, positionMs = 0L) }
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
        _uiState.update { it.copy(currentTrackIndex = index, liveNowPlaying = null) }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        player?.volume = clamped
        _uiState.update { it.copy(volume = clamped) }
    }

    fun setBalance(bal: Float) {
        val clamped = bal.coerceIn(-1f, 1f)
        val snapped = if (abs(clamped) < 0.05f) 0f else clamped
        eqController.setBalance(snapped)
        _uiState.update { it.copy(balance = snapped) }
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
                activePresetName = clean,
                statusBanner = "Saved EQ preset \"$clean\""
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

    // ---- Deck Visibility & Playlist Management ----

    fun toggleEqDeckExpanded() {
        _uiState.update { it.copy(eqDeckExpanded = !it.eqDeckExpanded) }
    }

    fun togglePlaylistDeckExpanded() {
        _uiState.update { it.copy(playlistDeckExpanded = !it.playlistDeckExpanded) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun loadRadioStreams(autoSelect: Boolean = false, silent: Boolean = false) {
        val streams = FreeRadioStreams.getStreams()
        val current = _uiState.value.playlist
        val nonStreams = current.filterNot { it.isLiveStream }
        val merged = streams + nonStreams
        val newIndex = if (autoSelect || _uiState.value.currentTrackIndex < 0) 0 else _uiState.value.currentTrackIndex.coerceIn(0, (merged.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                playlist = merged,
                currentTrackIndex = newIndex,
                durationMs = if (merged.getOrNull(newIndex)?.isLiveStream == true) 0L else (merged.getOrNull(newIndex)?.durationMs ?: it.durationMs),
                statusBanner = if (silent) null else "Loaded ${streams.size} free rock radio stations"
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
                    durationMs = if (merged.getOrNull(newIndex)?.isLiveStream == true) 0L else (merged.getOrNull(newIndex)?.durationMs ?: it.durationMs),
                    statusBanner = if (autoSelect) null else "Loaded 3 Hi-Fi Demo WAV tracks"
                )
            }
            if ((player?.mediaItemCount ?: 0) == 0 && merged.isNotEmpty()) {
                syncPlaylistToPlayer(startIndex = newIndex, autoPlay = false)
            }
        }
    }

    fun scanDeviceMusic(silentIfEmpty: Boolean = false) {
        viewModelScope.launch {
            val scanned = withContext(Dispatchers.IO) {
                MusicLibraryScanner.scanDeviceAudio(getApplication())
            }
            if (scanned.isEmpty()) {
                if (!silentIfEmpty) {
                    _uiState.update {
                        it.copy(statusBanner = "No local MP3/WAV files found. Tap + FILES to browse storage.")
                    }
                }
                return@launch
            }
            val existingUris = _uiState.value.playlist.map { it.uri }.toSet()
            val fresh = scanned.filterNot { it.uri in existingUris }
            val combined = _uiState.value.playlist + fresh
            val idx = _uiState.value.currentTrackIndex.let { if (it < 0) 0 else it }
            _uiState.update {
                it.copy(
                    playlist = combined,
                    currentTrackIndex = idx,
                    statusBanner = if (fresh.isNotEmpty()) "Found ${fresh.size} device MP3/WAV tracks" else "Device library up to date (${scanned.size} files)"
                )
            }
            if (fresh.isNotEmpty()) {
                syncPlaylistToPlayer(startIndex = idx, autoPlay = player?.isPlaying == true)
            }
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
            val startIdx = _uiState.value.playlist.size
            val updated = _uiState.value.playlist + imported
            val targetIdx = if (autoPlayFirstImported) startIdx else _uiState.value.currentTrackIndex.coerceAtLeast(0)
            _uiState.update {
                it.copy(
                    playlist = updated,
                    currentTrackIndex = targetIdx,
                    statusBanner = "Added ${imported.size} audio file(s)"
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
        // Intentionally do NOT release the foreground WoodAmpPlaybackService so audio continues in the background!
    }
}
