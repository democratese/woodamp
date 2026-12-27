package com.woodamp.player.audio

import android.content.Context
import android.net.Uri
import com.woodamp.player.model.Track
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates three short, rich 80s-style stereo WAV demo tracks in cacheDir so users can
 * immediately test playback, VU meters, spectrum analyzer, and the 10-band EQ right after install.
 */
object DemoTrackGenerator {

    private const val SAMPLE_RATE = 44100

    fun ensureDemoTracks(context: Context): List<Track> {
        val demoDir = File(context.cacheDir, "woodamp_demos").apply { mkdirs() }

        val specs = listOf(
            DemoSpec(
                fileName = "midnight_walnut.wav",
                title = "Midnight Walnut (80s Synth)",
                artist = "WoodAmp Hi-Fi Lab",
                durationSec = 16,
                mode = 0
            ),
            DemoSpec(
                fileName = "chrome_pulse.wav",
                title = "Chrome Pulse (Sub-Bass Test)",
                artist = "WoodAmp Hi-Fi Lab",
                durationSec = 14,
                mode = 1
            ),
            DemoSpec(
                fileName = "analog_horizon.wav",
                title = "Analog Horizon (Full Spectrum)",
                artist = "WoodAmp Hi-Fi Lab",
                durationSec = 16,
                mode = 2
            )
        )

        return specs.mapIndexed { idx, spec ->
            val file = File(demoDir, spec.fileName)
            if (!file.exists() || file.length() < 44_100) {
                writeStereoWav(file, spec.durationSec, spec.mode)
            }
            Track(
                id = "demo_$idx",
                uri = Uri.fromFile(file),
                title = spec.title,
                artist = spec.artist,
                album = "80s Demo Tape",
                durationMs = spec.durationSec * 1000L,
                bitrateKbps = 1411,
                sampleRateKhz = 44,
                isBuiltInDemo = true
            )
        }
    }

    private data class DemoSpec(
        val fileName: String,
        val title: String,
        val artist: String,
        val durationSec: Int,
        val mode: Int
    )

    private fun writeStereoWav(file: File, durationSec: Int, mode: Int) {
        val totalSamples = SAMPLE_RATE * durationSec
        val numChannels = 2
        val bitsPerSample = 16
        val byteRate = SAMPLE_RATE * numChannels * bitsPerSample / 8
        val dataSize = totalSamples * numChannels * bitsPerSample / 8

        FileOutputStream(file).use { out ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + dataSize)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16)
                putShort(1) // PCM
                putShort(numChannels.toShort())
                putInt(SAMPLE_RATE)
                putInt(byteRate)
                putShort((numChannels * bitsPerSample / 8).toShort())
                putShort(bitsPerSample.toShort())
                put("data".toByteArray())
                putInt(dataSize)
            }
            out.write(header.array())

            val chunkFrames = 4096
            val pcmBuffer = ByteBuffer.allocate(chunkFrames * 4).order(ByteOrder.LITTLE_ENDIAN)

            val chords = when (mode) {
                0 -> arrayOf(
                    doubleArrayOf(110.0, 220.0, 261.63, 329.63, 440.0), // Am
                    doubleArrayOf(87.31, 174.61, 220.0, 261.63, 349.23), // F
                    doubleArrayOf(130.81, 261.63, 329.63, 392.0, 523.25), // C
                    doubleArrayOf(98.0, 196.0, 246.94, 293.66, 392.0) // G
                )
                1 -> arrayOf(
                    doubleArrayOf(55.0, 110.0, 164.81, 329.63, 659.25),
                    doubleArrayOf(65.41, 130.81, 196.0, 392.0, 783.99),
                    doubleArrayOf(73.42, 146.83, 220.0, 440.0, 880.0),
                    doubleArrayOf(61.74, 123.47, 185.0, 369.99, 739.99)
                )
                else -> arrayOf(
                    doubleArrayOf(82.41, 164.81, 246.94, 493.88, 987.77),
                    doubleArrayOf(98.0, 196.0, 293.66, 587.33, 1174.66),
                    doubleArrayOf(110.0, 220.0, 329.63, 659.25, 1318.51),
                    doubleArrayOf(123.47, 246.94, 369.99, 739.99, 1479.98)
                )
            }

            var frame = 0
            while (frame < totalSamples) {
                pcmBuffer.clear()
                val batch = minOf(chunkFrames, totalSamples - frame)
                for (i in 0 until batch) {
                    val sampleIdx = frame + i
                    val t = sampleIdx.toDouble() / SAMPLE_RATE
                    val chordIdx = ((t / 2.0).toInt()) % chords.size
                    val chord = chords[chordIdx]

                    // 80s analog arpeggio & warm pad + punchy sub-bass
                    val beatPos = (t * 4.0) % 1.0
                    val kickEnv = if (beatPos < 0.18) (1.0 - beatPos / 0.18) else 0.0
                    val kickFreq = 52.0 + 70.0 * kickEnv * kickEnv
                    val bass = sin(2.0 * PI * chord[0] * t) * 0.34 +
                        sin(2.0 * PI * kickFreq * t) * kickEnv * 0.28

                    val arpIdx = ((t * 8.0).toInt()) % chord.size
                    val arpEnv = 1.0 - ((t * 8.0) % 1.0) * 0.65
                    val arp = (
                        sin(2.0 * PI * chord[arpIdx] * t) +
                            0.35 * sin(2.0 * PI * chord[arpIdx] * 2.0 * t) +
                            0.18 * sin(2.0 * PI * chord[arpIdx] * 3.0 * t)
                        ) * 0.18 * arpEnv

                    // Warm detuned stereo pad (high-frequency shimmer for EQ testing)
                    val shimmerL = sin(2.0 * PI * (chord[3] * 1.003) * t) * 0.14 +
                        sin(2.0 * PI * (chord[4] * 2.002) * t) * 0.07
                    val shimmerR = sin(2.0 * PI * (chord[3] * 0.997) * t) * 0.14 +
                        sin(2.0 * PI * (chord[4] * 1.998) * t) * 0.07

                    // Gentle fade in/out at track boundaries
                    val fade = when {
                        t < 0.25 -> t / 0.25
                        t > durationSec - 0.5 -> (durationSec - t) / 0.5
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)

                    val left = ((bass + arp + shimmerL) * fade).coerceIn(-0.95, 0.95)
                    val right = ((bass + arp * 0.92 + shimmerR) * fade).coerceIn(-0.95, 0.95)

                    pcmBuffer.putShort((left * Short.MAX_VALUE).toInt().toShort())
                    pcmBuffer.putShort((right * Short.MAX_VALUE).toInt().toShort())
                }
                out.write(pcmBuffer.array(), 0, batch * 4)
                frame += batch
            }
        }
    }
}
