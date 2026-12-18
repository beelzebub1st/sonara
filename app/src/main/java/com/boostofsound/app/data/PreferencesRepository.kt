package com.boostofsound.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.boostofsound.app.audio.GainMapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("boost_prefs")

data class AppPreferences(
    val boostEnabled: Boolean = false,
    val boostPercent: Int = 100,
    val maxBoostPercent: Int = 200,
    val eqEnabled: Boolean = false, // off by default — cleanest for YouTube Music
    val presetId: String = "flat",
    val customBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val startOnBoot: Boolean = false,
    val safetyAccepted: Boolean = false,
    val batteryPromptShown: Boolean = false,
    val classicEngine: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val BOOST_ENABLED = booleanPreferencesKey("boost_enabled")
        val BOOST_PERCENT = intPreferencesKey("boost_percent")
        val MAX_BOOST = intPreferencesKey("max_boost")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val CUSTOM_BANDS = stringPreferencesKey("custom_bands")
        val BASS = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val SAFETY = booleanPreferencesKey("safety_accepted")
        val BATTERY_PROMPT = booleanPreferencesKey("battery_prompt_shown")
        val CLASSIC_ENGINE = booleanPreferencesKey("classic_engine")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            boostEnabled = prefs[Keys.BOOST_ENABLED] ?: false,
            boostPercent = GainMapper.clampPercent(prefs[Keys.BOOST_PERCENT] ?: 100),
            maxBoostPercent = prefs[Keys.MAX_BOOST] ?: 200,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            presetId = prefs[Keys.PRESET_ID] ?: "flat",
            customBandsDb = parseBands(prefs[Keys.CUSTOM_BANDS]),
            bassBoost = prefs[Keys.BASS] ?: 0,
            virtualizer = prefs[Keys.VIRTUALIZER] ?: 0,
            startOnBoot = prefs[Keys.START_ON_BOOT] ?: false,
            safetyAccepted = prefs[Keys.SAFETY] ?: false,
            batteryPromptShown = prefs[Keys.BATTERY_PROMPT] ?: false,
            classicEngine = prefs[Keys.CLASSIC_ENGINE] ?: false
        )
    }

    suspend fun setBoostEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BOOST_ENABLED] = enabled }
    }

    suspend fun setBoostPercent(percent: Int) {
        context.dataStore.edit { it[Keys.BOOST_PERCENT] = GainMapper.clampPercent(percent) }
    }

    suspend fun setMaxBoost(percent: Int) {
        context.dataStore.edit { it[Keys.MAX_BOOST] = GainMapper.clampPercent(percent) }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setPresetId(id: String) {
        context.dataStore.edit { it[Keys.PRESET_ID] = id }
    }

    suspend fun setCustomBands(bands: List<Float>) {
        context.dataStore.edit { it[Keys.CUSTOM_BANDS] = bands.joinToString(",") }
    }

    suspend fun setBassBoost(value: Int) {
        context.dataStore.edit { it[Keys.BASS] = value.coerceIn(0, 1000) }
    }

    suspend fun setVirtualizer(value: Int) {
        context.dataStore.edit { it[Keys.VIRTUALIZER] = value.coerceIn(0, 1000) }
    }

    suspend fun setStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { it[Keys.START_ON_BOOT] = enabled }
    }

    suspend fun setSafetyAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.SAFETY] = accepted }
    }

    suspend fun setBatteryPromptShown(shown: Boolean) {
        context.dataStore.edit { it[Keys.BATTERY_PROMPT] = shown }
    }

    suspend fun setClassicEngine(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CLASSIC_ENGINE] = enabled }
    }

    private fun parseBands(raw: String?): List<Float> {
        if (raw.isNullOrBlank()) return listOf(0f, 0f, 0f, 0f, 0f)
        return raw.split(",").mapNotNull { it.toFloatOrNull() }.let {
            if (it.size >= 5) it.take(5) else listOf(0f, 0f, 0f, 0f, 0f)
        }
    }
}
