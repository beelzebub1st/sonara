package com.boostofsound.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.boostofsound.app.BoostOfSoundApp
import com.boostofsound.app.audio.GainMapper
import com.boostofsound.app.data.AppPreferences
import com.boostofsound.app.data.BuiltInPresets
import com.boostofsound.app.data.EqPreset
import com.boostofsound.app.service.BoostAccessibilityService
import com.boostofsound.app.service.BoostForegroundService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiState(
    val prefs: AppPreferences = AppPreferences(),
    val liveBoostPercent: Int = 100,
    val statusLabel: String = "Idle",
    val engineLabel: String = "",
    val outputLabel: String = "Speaker",
    val accessibilityEnabled: Boolean = false,
    val bandLabels: List<String> = emptyList(),
    val bandLevelsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val error: String? = null
)

class BoostViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BoostOfSoundApp
    private val repo = app.preferencesRepository
    private val refreshTick = MutableStateFlow(0)
    private val liveBoostPercent = MutableStateFlow(100)
    private var persistBoostJob: Job? = null

    val uiState: StateFlow<UiState> = combine(
        repo.preferences,
        refreshTick,
        liveBoostPercent
    ) { prefs, _, live ->
        val bands = if (prefs.presetId == "custom") {
            prefs.customBandsDb
        } else {
            BuiltInPresets.byId(prefs.presetId).bandGainsDb.toList()
        }
        UiState(
            prefs = prefs.copy(boostPercent = live),
            liveBoostPercent = live,
            statusLabel = app.boostManager.statusLabel(),
            engineLabel = app.boostManager.engineLabel(),
            outputLabel = detectOutput(application),
            accessibilityEnabled = BoostAccessibilityService.isEnabled(application),
            bandLabels = app.equalizerManager.getBandInfos().map { formatHz(it.centerHz) }
                .ifEmpty { listOf("60", "230", "910", "3.6k", "14k") },
            bandLevelsDb = bands,
            error = app.boostManager.lastError ?: app.equalizerManager.lastError
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    init {
        viewModelScope.launch {
            repo.preferences.collect { liveBoostPercent.value = it.boostPercent }
        }
    }

    fun refresh() {
        refreshTick.value = refreshTick.value + 1
    }

    fun setBoostEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setBoostEnabled(enabled)
            val pct = uiState.value.prefs.boostPercent
            app.boostManager.setBoostPercent(pct)
            app.boostManager.setEnabled(enabled)
            if (enabled) {
                ensureService()
            }
            refresh()
        }
    }

    /**
     * Continuous dial: apply gain immediately, debounce disk writes,
     * never restart the foreground service on every pixel of drag.
     */
    fun setBoostPercent(percent: Int) {
        val clamped = GainMapper.clampPercent(percent)
        liveBoostPercent.value = clamped
        app.boostManager.setBoostPercent(clamped)

        if (clamped > 100 && !app.boostManager.isEnabled) {
            app.boostManager.setEnabled(true)
            ensureService()
            viewModelScope.launch { repo.setBoostEnabled(true) }
        }

        persistBoostJob?.cancel()
        persistBoostJob = viewModelScope.launch {
            delay(100)
            repo.setBoostPercent(clamped)
            refresh()
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setEqEnabled(enabled)
            if (enabled) {
                app.equalizerManager.ensureSession0()
                app.equalizerManager.setEnabled(true)
                ensureService()
            } else {
                app.equalizerManager.setEnabled(false)
                // Fully release tone so only the boost effect stays in the chain
                app.equalizerManager.releaseAll()
            }
            refresh()
        }
    }

    fun selectPreset(preset: EqPreset) {
        viewModelScope.launch {
            repo.setPresetId(preset.id)
            if (preset.id != "custom") {
                repo.setBassBoost(preset.bassBoost)
                repo.setVirtualizer(preset.virtualizer)
            }
            repo.setEqEnabled(true)
            app.equalizerManager.ensureSession0()
            app.equalizerManager.setEnabled(true)
            app.equalizerManager.applyPreset(preset)
            ensureService()
            refresh()
        }
    }

    fun setCustomBand(index: Int, db: Float) {
        viewModelScope.launch {
            val current = uiState.value.prefs.customBandsDb.toMutableList()
            while (current.size < 5) current.add(0f)
            if (index in 0 until current.size) {
                current[index] = db.coerceIn(-10f, 10f)
                repo.setCustomBands(current)
                repo.setPresetId("custom")
                val prefs = uiState.value.prefs
                if (!prefs.eqEnabled) {
                    repo.setEqEnabled(true)
                    app.equalizerManager.setEnabled(true)
                }
                app.equalizerManager.ensureSession0()
                app.equalizerManager.applyCustomBands(current, prefs.bassBoost, prefs.virtualizer)
                refresh()
            }
        }
    }

    fun setBass(value: Int) {
        viewModelScope.launch {
            repo.setBassBoost(value)
            repo.setPresetId("custom")
            val bands = uiState.value.bandLevelsDb
            if (!uiState.value.prefs.eqEnabled) {
                repo.setEqEnabled(true)
                app.equalizerManager.setEnabled(true)
            }
            app.equalizerManager.ensureSession0()
            app.equalizerManager.applyCustomBands(bands, value, uiState.value.prefs.virtualizer)
            refresh()
        }
    }

    fun setVirtualizer(value: Int) {
        viewModelScope.launch {
            repo.setVirtualizer(value)
            repo.setPresetId("custom")
            val bands = uiState.value.bandLevelsDb
            if (!uiState.value.prefs.eqEnabled) {
                repo.setEqEnabled(true)
                app.equalizerManager.setEnabled(true)
            }
            app.equalizerManager.ensureSession0()
            app.equalizerManager.applyCustomBands(bands, uiState.value.prefs.bassBoost, value)
            refresh()
        }
    }

    fun setStartOnBoot(enabled: Boolean) {
        viewModelScope.launch { repo.setStartOnBoot(enabled) }
    }

    fun setMaxBoost(percent: Int) {
        viewModelScope.launch { repo.setMaxBoost(percent) }
    }

    fun setClassicEngine(enabled: Boolean) {
        viewModelScope.launch {
            repo.setClassicEngine(enabled)
            app.boostManager.setClassicEngine(enabled)
            refresh()
        }
    }

    fun acceptSafety() {
        viewModelScope.launch { repo.setSafetyAccepted(true) }
    }

    fun openAccessibilitySettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openBatterySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun ensureService() {
        BoostForegroundService.start(getApplication())
    }

    private fun detectOutput(context: Context): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            when {
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                } -> "Bluetooth"
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                } -> "Headphones"
                else -> "Speaker"
            }
        } else {
            @Suppress("DEPRECATION")
            when {
                am.isBluetoothA2dpOn -> "Bluetooth"
                am.isWiredHeadsetOn -> "Headphones"
                else -> "Speaker"
            }
        }
    }

    private fun formatHz(hz: Int): String {
        return if (hz >= 1000) {
            val k = hz / 1000f
            if (k == k.toInt().toFloat()) "${k.toInt()}k" else "%.1fk".format(k)
        } else {
            "$hz"
        }
    }
}
