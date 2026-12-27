package com.woodamp.player.model

import android.net.Uri

data class Track(
    val id: String,
    val uri: Uri,
    val title: String,
    val artist: String = "Unknown Artist",
    val album: String = "Local Audio",
    val durationMs: Long = 0L,
    val bitrateKbps: Int = 320,
    val sampleRateKhz: Int = 44,
    val formatLabel: String = "MP3",
    val folderName: String = "Device",
    val isBuiltInDemo: Boolean = false,
    val isLiveStream: Boolean = false
) {
    val displayTitle: String
        get() = if (artist.isNotBlank() && artist != "Unknown Artist" && artist != "Local Audio") "$artist - $title" else title
}

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class VisualizerMode(val label: String) {
    BARS("BARS"),
    OSCILLOSCOPE("SCOPE"),
    SPECTROSCOPE("SPECTRO"),
    ANALOG_VU("VU DIAL")
}

enum class MiddleModuleMode(val label: String) {
    EQUALIZER("EQ"),
    TURNTABLE("DJ DECK")
}

data class EqPreset(
    val name: String,
    val preampDb: Float,
    val bandsDb: List<Float>,
    val isCustom: Boolean = false
)

object WinampEqConfig {
    // Classic Winamp 10-band graphic EQ frequencies (Hz)
    val BAND_FREQUENCIES_HZ = listOf(
        60f, 170f, 310f, 600f, 1000f, 3000f, 6000f, 12000f, 14000f, 16000f
    )

    val BAND_LABELS = listOf(
        "60", "170", "310", "600", "1K", "3K", "6K", "12K", "14K", "16K"
    )

    const val MIN_DB = -12f
    const val MAX_DB = 12f

    val BUILTIN_PRESETS = listOf(
        EqPreset("80s Hi-Fi", 1.5f, listOf(4.0f, 3.0f, 1.5f, 0.0f, -0.5f, 0.5f, 2.0f, 3.5f, 4.0f, 3.0f)),
        EqPreset("Flat", 0.0f, List(10) { 0f }),
        EqPreset("Rock", 0.5f, listOf(5.0f, 3.5f, -1.5f, -3.0f, -1.0f, 2.5f, 5.0f, 6.0f, 6.0f, 5.5f)),
        EqPreset("Pop", 0.0f, listOf(-1.5f, 2.5f, 4.5f, 4.5f, 3.0f, -1.0f, -1.5f, -1.5f, -1.0f, -1.0f)),
        EqPreset("Jazz", 0.0f, listOf(3.5f, 2.5f, 1.0f, 2.0f, -1.5f, -1.5f, 0.0f, 1.5f, 3.0f, 3.5f)),
        EqPreset("Classical", 0.0f, listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, -3.5f, -3.5f, -3.5f, -5.0f)),
        EqPreset("Bass Boost", 2.0f, listOf(8.5f, 7.0f, 5.0f, 2.5f, 0.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)),
        EqPreset("Club", 0.0f, listOf(0.0f, 0.0f, 3.0f, 4.0f, 4.0f, 4.0f, 2.5f, 0.0f, 0.0f, 0.0f)),
        EqPreset("Techno", 1.0f, listOf(5.5f, 4.0f, 0.0f, -3.0f, -2.5f, 0.0f, 5.0f, 6.0f, 6.0f, 5.5f)),
        EqPreset("Vocal", 0.5f, listOf(-3.0f, -2.5f, -1.0f, 2.5f, 5.5f, 5.5f, 3.0f, 0.5f, -1.5f, -2.5f)),
        EqPreset("Full Bass & Treble", 1.0f, listOf(6.0f, 4.5f, 0.0f, -4.0f, -2.5f, 1.0f, 4.5f, 6.5f, 7.5f, 7.5f))
    )
}

data class PlayerUiState(
    val playlist: List<Track> = emptyList(),
    val currentTrackIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 0.85f,
    val balance: Float = 0.0f, // -1f (L) to +1f (R)
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val eqEnabled: Boolean = true,
    val loudnessEnabled: Boolean = true,
    val preampDb: Float = 1.5f,
    val bandGainsDb: List<Float> = WinampEqConfig.BUILTIN_PRESETS.first().bandsDb,
    val activePresetName: String = WinampEqConfig.BUILTIN_PRESETS.first().name,
    val customPresets: List<EqPreset> = emptyList(),
    val eqEngineLabel: String = "10-BAND DSP",
    val visualizerMode: VisualizerMode = VisualizerMode.BARS,
    val middleModuleMode: MiddleModuleMode = MiddleModuleMode.EQUALIZER,
    // Turntable / Remix Deck state
    val djPitchPercent: Float = 0f, // -25% to +25%
    val djPlatterAngleDeg: Float = 0f,
    val djIsScratching: Boolean = false,
    val djIsBraking: Boolean = false,
    val djLoopActive: Boolean = false,
    val djCuePositionMs: Long? = null,
    // Visualizer buffers
    val spectrumBars: List<Float> = List(16) { 0f },
    val peakBars: List<Float> = List(16) { 0f },
    val waveformSamples: List<Float> = List(48) { 0f },
    val vuLeft: Float = 0f,
    val vuRight: Float = 0f,
    val middleDeckExpanded: Boolean = true,
    val playlistDeckExpanded: Boolean = true,
    val searchQuery: String = "",
    val liveNowPlaying: String? = null,
    // Scan picker modal state
    val showScanPicker: Boolean = false,
    val scannedCandidates: List<Track> = emptyList()
) {
    val currentTrack: Track?
        get() = playlist.getOrNull(currentTrackIndex)

    val allPresets: List<EqPreset>
        get() = WinampEqConfig.BUILTIN_PRESETS + customPresets
}
