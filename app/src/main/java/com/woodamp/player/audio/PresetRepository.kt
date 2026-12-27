package com.woodamp.player.audio

import android.content.Context
import com.woodamp.player.model.EqPreset
import com.woodamp.player.model.WinampEqConfig
import org.json.JSONArray
import org.json.JSONObject

class PresetRepository(context: Context) {

    private val prefs = context.getSharedPreferences("woodamp_eq_prefs", Context.MODE_PRIVATE)

    fun loadEqEnabled(): Boolean = prefs.getBoolean(KEY_EQ_ENABLED, true)
    fun loadLoudnessEnabled(): Boolean = prefs.getBoolean(KEY_LOUDNESS, true)
    fun loadPreampDb(): Float = prefs.getFloat(KEY_PREAMP, 1.5f)
    fun loadActivePresetName(): String =
        prefs.getString(KEY_ACTIVE_PRESET, WinampEqConfig.BUILTIN_PRESETS.first().name)
            ?: WinampEqConfig.BUILTIN_PRESETS.first().name

    fun loadBandGains(): List<Float> {
        val raw = prefs.getString(KEY_BANDS, null) ?: return WinampEqConfig.BUILTIN_PRESETS.first().bandsDb
        val parts = raw.split(",").mapNotNull { it.toFloatOrNull() }
        return if (parts.size == 10) parts else WinampEqConfig.BUILTIN_PRESETS.first().bandsDb
    }

    fun saveCurrentState(
        eqEnabled: Boolean,
        loudnessEnabled: Boolean,
        preampDb: Float,
        bandGainsDb: List<Float>,
        activePresetName: String
    ) {
        prefs.edit()
            .putBoolean(KEY_EQ_ENABLED, eqEnabled)
            .putBoolean(KEY_LOUDNESS, loudnessEnabled)
            .putFloat(KEY_PREAMP, preampDb)
            .putString(KEY_BANDS, bandGainsDb.joinToString(","))
            .putString(KEY_ACTIVE_PRESET, activePresetName)
            .apply()
    }

    fun loadCustomPresets(): List<EqPreset> {
        val raw = prefs.getString(KEY_CUSTOM_PRESETS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val bandsArr = obj.getJSONArray("bands")
                    val bands = List(10) { idx ->
                        bandsArr.optDouble(idx, 0.0).toFloat()
                    }
                    add(
                        EqPreset(
                            name = obj.getString("name"),
                            preampDb = obj.optDouble("preamp", 0.0).toFloat(),
                            bandsDb = bands,
                            isCustom = true
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomPresets(presets: List<EqPreset>) {
        val arr = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject().apply {
                put("name", preset.name)
                put("preamp", preset.preampDb.toDouble())
                put("bands", JSONArray(preset.bandsDb.map { it.toDouble() }))
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_LOUDNESS = "loudness_enabled"
        private const val KEY_PREAMP = "preamp_db"
        private const val KEY_BANDS = "band_gains_db"
        private const val KEY_ACTIVE_PRESET = "active_preset"
        private const val KEY_CUSTOM_PRESETS = "custom_presets_json"
    }
}
