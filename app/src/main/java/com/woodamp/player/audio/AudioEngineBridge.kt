package com.woodamp.player.audio

import android.media.audiofx.Visualizer
import kotlin.math.hypot
import kotlin.math.log10

/**
 * Process-scoped bridge sharing the active EqualizerController and Visualizer
 * between the foreground WoodAmpPlaybackService (which owns ExoPlayer) and the UI ViewModel.
 */
object AudioEngineBridge {

    val equalizerController = EqualizerController()

    @Volatile
    var currentAudioSessionId: Int = 0
        private set

    @Volatile
    var liveFftSpectrum: FloatArray? = null
        private set

    @Volatile
    var liveWaveform: FloatArray? = null
        private set

    private var visualizer: Visualizer? = null

    fun onAudioSessionId(sessionId: Int) {
        if (sessionId <= 0) return
        currentAudioSessionId = sessionId
        equalizerController.attachToSession(sessionId)
        attachVisualizerIfPermitted(sessionId)
    }

    fun attachVisualizerIfPermitted(sessionId: Int = currentAudioSessionId) {
        if (sessionId <= 0) return
        try {
            visualizer?.release()
            val viz = Visualizer(sessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[0].coerceAtLeast(128)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform != null && waveform.size >= 48) {
                                val out = FloatArray(48)
                                val step = waveform.size / 48
                                for (i in 0 until 48) {
                                    val unsigned = waveform[i * step].toInt() and 0xFF
                                    out[i] = ((unsigned - 128f) / 128f).coerceIn(-1f, 1f)
                                }
                                liveWaveform = out
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft != null && fft.size >= 34) {
                                val bars = FloatArray(16)
                                for (i in 0 until 16) {
                                    val re = fft[2 + i * 2].toFloat()
                                    val im = fft[3 + i * 2].toFloat()
                                    val mag = hypot(re, im)
                                    val db = if (mag > 0.5f) (20f * log10(mag)) else 0f
                                    bars[i] = ((db - 4f) / 38f).coerceIn(0.03f, 1f)
                                }
                                liveFftSpectrum = bars
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    true,
                    true
                )
                enabled = true
            }
            visualizer = viz
        } catch (_: Exception) {
            visualizer = null
            liveFftSpectrum = null
            liveWaveform = null
        }
    }

    fun releaseVisualizer() {
        try {
            visualizer?.release()
        } catch (_: Exception) {}
        visualizer = null
        liveFftSpectrum = null
    }
}
