package com.woodamp.player.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import android.util.Log
import com.woodamp.player.model.WinampEqConfig
import kotlin.math.roundToInt

/**
 * Hardware/DSP 10-band Winamp Equalizer controller.
 *
 * Uses Android's DynamicsProcessing API (API 28+) for a true 10-band graphic EQ + Preamp,
 * and falls back gracefully to android.media.audiofx.Equalizer (5-band mapped) if needed.
 * Also drives an 80s-style hardware "LOUDNESS" BassBoost stage.
 */
class EqualizerController {

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var legacyEqualizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private var attachedSessionId: Int = 0
    private var enabled: Boolean = true
    private var loudnessEnabled: Boolean = true
    private var preampDb: Float = 1.5f
    private var balance: Float = 0f
    private var bandGainsDb: FloatArray = WinampEqConfig.BUILTIN_PRESETS.first().bandsDb.toFloatArray()

    var engineLabel: String = "10-BAND DSP"
        private set

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId

        var attached10Band = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2, // Stereo
                    true, // preEqInUse
                    WinampEqConfig.BAND_FREQUENCIES_HZ.size,
                    false, // mbcInUse
                    0,
                    false, // postEqInUse
                    0,
                    true // limiterInUse to protect against clipping at +12dB preamp/bands
                ).build()

                val dp = DynamicsProcessing(0, audioSessionId, config)
                val preEq = DynamicsProcessing.Eq(true, true, WinampEqConfig.BAND_FREQUENCIES_HZ.size)
                WinampEqConfig.BAND_FREQUENCIES_HZ.forEachIndexed { index, freq ->
                    val band = DynamicsProcessing.EqBand(true, freq, bandGainsDb[index])
                    preEq.setBand(index, band)
                }
                dp.setPreEqAllChannelsTo(preEq)
                dp.setInputGainAllChannelsTo(preampDb)

                val limiter = DynamicsProcessing.Limiter(
                    true,
                    true,
                    0,
                    1.0f,
                    60.0f,
                    4.0f,
                    -0.5f,
                    0.0f
                )
                dp.setLimiterAllChannelsTo(limiter)
                dp.enabled = enabled

                dynamicsProcessing = dp
                engineLabel = "10-BAND DSP"
                attached10Band = true
            } catch (e: Exception) {
                Log.w(TAG, "DynamicsProcessing unavailable, falling back to legacy Equalizer", e)
            }
        }

        if (!attached10Band) {
            try {
                val eq = Equalizer(0, audioSessionId)
                eq.enabled = enabled
                legacyEqualizer = eq
                engineLabel = "${eq.numberOfBands}-BAND HW"
                applyLegacyBands()
            } catch (e: Exception) {
                Log.w(TAG, "Legacy Equalizer unavailable on this device", e)
                engineLabel = "SOFT EQ"
            }
        }

        try {
            val bb = BassBoost(0, audioSessionId)
            if (bb.strengthSupported) {
                bb.setStrength(if (loudnessEnabled) 450.toShort() else 0.toShort())
            }
            bb.enabled = enabled && loudnessEnabled
            bassBoost = bb
        } catch (e: Exception) {
            Log.w(TAG, "BassBoost unavailable on this device", e)
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        try {
            dynamicsProcessing?.enabled = isEnabled
            legacyEqualizer?.enabled = isEnabled
            bassBoost?.enabled = isEnabled && loudnessEnabled
        } catch (e: Exception) {
            Log.w(TAG, "Failed to toggle EQ enabled state", e)
        }
    }

    fun setLoudnessEnabled(isLoudness: Boolean) {
        loudnessEnabled = isLoudness
        try {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(if (isLoudness) 450.toShort() else 0.toShort())
                }
                bb.enabled = enabled && isLoudness
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update loudness BassBoost", e)
        }
    }

    fun setPreamp(db: Float) {
        preampDb = db.coerceIn(WinampEqConfig.MIN_DB, WinampEqConfig.MAX_DB)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing != null) {
            applyChannelInputGains()
        } else {
            applyLegacyBands()
        }
    }

    fun setBalance(newBalance: Float) {
        balance = newBalance.coerceIn(-1f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing != null) {
            applyChannelInputGains()
        }
    }

    private fun applyChannelInputGains() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val dp = dynamicsProcessing ?: return
        try {
            // Attenuate opposite channel smoothly up to -24 dB when panned L or R
            val leftAtten = if (balance > 0f) -24f * balance else 0f
            val rightAtten = if (balance < 0f) -24f * (-balance) else 0f
            dp.setInputGainbyChannel(0, preampDb + leftAtten)
            dp.setInputGainbyChannel(1, preampDb + rightAtten)
        } catch (e: Exception) {
            try {
                dp.setInputGainAllChannelsTo(preampDb)
            } catch (_: Exception) {}
        }
    }

    fun setBandGain(bandIndex: Int, db: Float) {
        if (bandIndex !in bandGainsDb.indices) return
        val clamped = db.coerceIn(WinampEqConfig.MIN_DB, WinampEqConfig.MAX_DB)
        bandGainsDb[bandIndex] = clamped

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing != null) {
            try {
                val freq = WinampEqConfig.BAND_FREQUENCIES_HZ[bandIndex]
                val band = DynamicsProcessing.EqBand(true, freq, clamped)
                dynamicsProcessing?.setPreEqBandAllChannelsTo(bandIndex, band)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to update band $bandIndex", e)
            }
        } else {
            applyLegacyBands()
        }
    }

    fun setAllBands(preamp: Float, gains: List<Float>) {
        preampDb = preamp.coerceIn(WinampEqConfig.MIN_DB, WinampEqConfig.MAX_DB)
        for (i in bandGainsDb.indices) {
            bandGainsDb[i] = (gains.getOrNull(i) ?: 0f).coerceIn(WinampEqConfig.MIN_DB, WinampEqConfig.MAX_DB)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing != null) {
            try {
                val dp = dynamicsProcessing ?: return
                val preEq = DynamicsProcessing.Eq(true, true, bandGainsDb.size)
                WinampEqConfig.BAND_FREQUENCIES_HZ.forEachIndexed { index, freq ->
                    preEq.setBand(index, DynamicsProcessing.EqBand(true, freq, bandGainsDb[index]))
                }
                dp.setPreEqAllChannelsTo(preEq)
                dp.setInputGainAllChannelsTo(preampDb)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to batch-apply EQ bands", e)
            }
        } else {
            applyLegacyBands()
        }
    }

    private fun applyLegacyBands() {
        val eq = legacyEqualizer ?: return
        try {
            val count = eq.numberOfBands.toInt()
            if (count <= 0) return
            val range = eq.bandLevelRange
            val minMb = range[0].toFloat()
            val maxMb = range[1].toFloat()

            for (i in 0 until count) {
                // Map 10-band Winamp indices proportionally onto the legacy hardware bands
                val startIdx = (i * bandGainsDb.size) / count
                val endIdx = (((i + 1) * bandGainsDb.size) / count).coerceAtLeast(startIdx + 1)
                var sum = 0f
                for (j in startIdx until endIdx.coerceAtMost(bandGainsDb.size)) {
                    sum += bandGainsDb[j]
                }
                val avgDb = (sum / (endIdx - startIdx)) + (preampDb * 0.5f)
                val millibels = (avgDb * 100f).coerceIn(minMb, maxMb).roundToInt().toShort()
                eq.setBandLevel(i.toShort(), millibels)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply legacy EQ bands", e)
        }
    }

    fun release() {
        try {
            dynamicsProcessing?.release()
        } catch (_: Exception) {}
        try {
            legacyEqualizer?.release()
        } catch (_: Exception) {}
        try {
            bassBoost?.release()
        } catch (_: Exception) {}
        dynamicsProcessing = null
        legacyEqualizer = null
        bassBoost = null
        attachedSessionId = 0
    }

    companion object {
        private const val TAG = "EqualizerController"
    }
}
