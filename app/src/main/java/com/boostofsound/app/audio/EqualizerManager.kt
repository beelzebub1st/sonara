package com.boostofsound.app.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.boostofsound.app.data.BuiltInPresets
import com.boostofsound.app.data.EqPreset

data class BandInfo(
    val index: Int,
    val centerHz: Int,
    val minLevelMb: Short,
    val maxLevelMb: Short,
    val currentLevelMb: Short
)

/**
 * Tone only. On API 28+ tone runs inside the boost DynamicsProcessing pre-EQ,
 * so the chain stays a single effect. Legacy Equalizer/BassBoost/Virtualizer
 * are used only with the classic engine.
 */
class EqualizerManager(private val boostManager: BoostManager) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var usingDynamics = false

    @Volatile private var enabled = false
    @Volatile private var currentPreset: EqPreset = BuiltInPresets.byId("flat")
    @Volatile private var customBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f)
    @Volatile private var bassStrength = 0
    @Volatile private var virtualizerStrength = 0
    @Volatile var lastError: String? = null
        private set

    val bandCount: Int get() = equalizer?.numberOfBands?.toInt() ?: TONE_CENTERS_HZ.size

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (enabled) {
            applyCurrent()
        } else {
            if (usingDynamics) boostManager.setTone(null)
            usingDynamics = false
            try {
                equalizer?.enabled = false
                bassBoost?.enabled = false
                virtualizer?.enabled = false
            } catch (_: Exception) {
            }
        }
    }

    fun ensureSession0() {
        if (!enabled) return
        if (usingDynamics || equalizer != null || bassBoost != null || virtualizer != null) return
        applyCurrent()
    }

    private fun ensureNativeEffects() {
        if (equalizer != null || bassBoost != null || virtualizer != null) return
        try {
            equalizer = try {
                Equalizer(0, 0)
            } catch (e: Exception) {
                Log.w(TAG, "Equalizer unsupported", e)
                null
            }
            bassBoost = try {
                BassBoost(0, 0)
            } catch (_: Exception) {
                null
            }
            virtualizer = try {
                Virtualizer(0, 0)
            } catch (_: Exception) {
                null
            }
            lastError = if (equalizer == null && bassBoost == null && virtualizer == null) {
                "EQ unavailable on this output"
            } else {
                null
            }
        } catch (e: Exception) {
            lastError = e.message
            Log.w(TAG, "attach EQ failed", e)
        }
    }

    fun attachSession(sessionId: Int) {
        if (!enabled) return
        if (sessionId == 0) ensureSession0()
    }

    fun detachSession(sessionId: Int) = Unit

    fun applyPreset(preset: EqPreset) {
        currentPreset = preset
        if (preset.id != "custom") {
            bassStrength = preset.bassBoost
            virtualizerStrength = preset.virtualizer
        }
        if (enabled) applyCurrent()
    }

    fun applyCustomBands(bandsDb: List<Float>, bass: Int, virt: Int) {
        customBandsDb = bandsDb
        bassStrength = bass
        virtualizerStrength = virt
        currentPreset = BuiltInPresets.byId("custom")
        if (enabled) applyCurrent()
    }

    fun getBandInfos(): List<BandInfo> {
        if (usingDynamics) {
            val gains = remapBands(currentGains(), TONE_CENTERS_HZ.size)
            return TONE_CENTERS_HZ.mapIndexed { i, hz ->
                BandInfo(i, hz, -1000, 1000, (gains[i] * 100).toInt().toShort())
            }
        }
        val eq = equalizer ?: return emptyList()
        val range = eq.bandLevelRange
        return (0 until eq.numberOfBands).map { i ->
            val band = i.toShort()
            BandInfo(
                index = i,
                centerHz = eq.getCenterFreq(band) / 1000,
                minLevelMb = range[0],
                maxLevelMb = range[1],
                currentLevelMb = eq.getBandLevel(band)
            )
        }
    }

    private fun currentGains(): List<Float> =
        if (currentPreset.id == "custom") customBandsDb else currentPreset.bandGainsDb.toList()

    /** Preset curve plus bass strength folded into the two lowest bands. */
    private fun toneCurve(): List<Float> {
        val bands = remapBands(currentGains(), TONE_CENTERS_HZ.size).map { it.coerceIn(-10f, 10f) }
        val bass = bassStrength.coerceIn(0, 1000) / 1000f
        return bands.mapIndexed { i, g ->
            when (i) {
                0 -> g + bass * 6f
                1 -> g + bass * 2f
                else -> g
            }
        }
    }

    private fun applyCurrent() {
        if (!enabled) return
        if (boostManager.supportsToneEq && boostManager.setTone(toneCurve())) {
            if (!usingDynamics) releaseNativeEffects()
            usingDynamics = true
            lastError = null
            return
        }
        usingDynamics = false
        ensureNativeEffects()
        equalizer?.let { eq ->
            try {
                val n = eq.numberOfBands.toInt()
                val mapped = remapBands(currentGains(), n)
                val range = eq.bandLevelRange
                for (i in 0 until n) {
                    // Musical ceiling ±10 dB — tone, not loudness
                    val shaped = mapped[i].coerceIn(-10f, 10f)
                    val mb = (shaped * 100).toInt().toShort().coerceIn(range[0], range[1])
                    eq.setBandLevel(i.toShort(), mb)
                }
                eq.enabled = enabled
            } catch (e: Exception) {
                lastError = e.message
            }
        }
        bassBoost?.let { bass ->
            try {
                bass.setStrength(bassStrength.toShort().coerceIn(0, 1000))
                bass.enabled = enabled && bassStrength > 0
            } catch (_: Exception) {
            }
        }
        virtualizer?.let { virt ->
            try {
                virt.setStrength(virtualizerStrength.toShort().coerceIn(0, 1000))
                virt.enabled = enabled && virtualizerStrength > 0
            } catch (_: Exception) {
            }
        }
    }

    private fun remapBands(source: List<Float>, targetCount: Int): List<Float> {
        if (source.isEmpty()) return List(targetCount) { 0f }
        if (targetCount == source.size) return source
        if (targetCount == 1) return listOf(source.average().toFloat())
        return List(targetCount) { i ->
            val pos = i.toFloat() / (targetCount - 1) * (source.size - 1)
            val lo = pos.toInt().coerceIn(0, source.lastIndex)
            val hi = (lo + 1).coerceAtMost(source.lastIndex)
            val t = pos - lo
            source[lo] * (1 - t) + source[hi] * t
        }
    }

    private fun releaseNativeEffects() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        try {
            virtualizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    fun releaseAll() {
        if (usingDynamics) boostManager.setTone(null)
        usingDynamics = false
        releaseNativeEffects()
    }

    companion object {
        private const val TAG = "EqualizerManager"
        val TONE_CENTERS_HZ = listOf(60, 230, 910, 3600, 14000)
    }
}
