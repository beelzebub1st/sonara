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
 * Tone only. Never reduces bands while boosting (that made EQ feel quieter).
 * Uses priority 0 so LoudnessEnhancer (priority 1) keeps controlling loudness.
 */
class EqualizerManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    @Volatile private var enabled = false
    @Volatile private var currentPreset: EqPreset = BuiltInPresets.byId("flat")
    @Volatile private var customBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f)
    @Volatile private var bassStrength = 0
    @Volatile private var virtualizerStrength = 0
    @Volatile var lastError: String? = null
        private set

    val bandCount: Int get() = equalizer?.numberOfBands?.toInt() ?: 5

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (enabled) {
            ensureSession0()
            applyCurrent()
        } else {
            try {
                equalizer?.enabled = false
                bassBoost?.enabled = false
                virtualizer?.enabled = false
            } catch (_: Exception) {
            }
        }
    }

    fun ensureSession0() {
        if (equalizer != null || bassBoost != null) return
        try {
            equalizer = try {
                Equalizer(0, 0).also { it.enabled = enabled }
            } catch (e: Exception) {
                Log.w(TAG, "Equalizer unsupported", e)
                null
            }
            bassBoost = try {
                BassBoost(0, 0).also { it.enabled = enabled && bassStrength > 0 }
            } catch (_: Exception) {
                null
            }
            virtualizer = try {
                Virtualizer(0, 0).also { it.enabled = enabled && virtualizerStrength > 0 }
            } catch (_: Exception) {
                null
            }
            if (equalizer == null && bassBoost == null && virtualizer == null) {
                lastError = "EQ unavailable on this output"
                return
            }
            applyCurrent()
            lastError = null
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
        if (enabled) {
            ensureSession0()
            applyCurrent()
        }
    }

    fun applyCustomBands(bandsDb: List<Float>, bass: Int, virt: Int) {
        customBandsDb = bandsDb
        bassStrength = bass
        virtualizerStrength = virt
        currentPreset = BuiltInPresets.byId("custom")
        if (enabled) {
            ensureSession0()
            applyCurrent()
        }
    }

    fun getBandInfos(): List<BandInfo> {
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

    private fun applyCurrent() {
        val gains = if (currentPreset.id == "custom") {
            customBandsDb
        } else {
            currentPreset.bandGainsDb.toList()
        }
        equalizer?.let { eq ->
            try {
                val n = eq.numberOfBands.toInt()
                val mapped = remapBands(gains, n)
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

    fun releaseAll() {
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

    companion object {
        private const val TAG = "EqualizerManager"
    }
}
