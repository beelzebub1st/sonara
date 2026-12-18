package com.boostofsound.app.audio

import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Exactly one loudness effect on session 0:
 * DynamicsProcessing (API 28+) or LoudnessEnhancer as fallback — never both.
 * Suspends during calls (speakerphone) so voice is not processed.
 */
class BoostManager {
    enum class Engine { NONE, DYNAMICS, LOUDNESS }

    private var dynamics: DynamicsEngine? = null
    private var enhancer: LoudnessEnhancer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var targetPercent = 100
    @Volatile private var enabled = false
    @Volatile private var suspendedForCall = false
    @Volatile private var appliedDb = 0f
    @Volatile private var preferClassic = false
    @Volatile private var dynamicsFailed = false
    @Volatile private var toneBands: List<Float>? = null
    @Volatile var lastError: String? = null
        private set

    val engine: Engine
        get() = when {
            dynamics != null -> Engine.DYNAMICS
            enhancer != null -> Engine.LOUDNESS
            else -> Engine.NONE
        }
    val isSession0Active: Boolean get() = engine != Engine.NONE
    val isEnabled: Boolean get() = enabled
    val isSuspendedForCall: Boolean get() = suspendedForCall
    val currentPercent: Int get() = targetPercent
    val activeSessionCount: Int get() = if (isSession0Active) 1 else 0

    /** True when tone can live inside the boost effect instead of a second Equalizer. */
    val supportsToneEq: Boolean get() = canUseDynamics()

    private val rampRunnable = object : Runnable {
        override fun run() {
            if (!isSession0Active || !enabled || suspendedForCall) return
            val want = desiredDb()
            val delta = want - appliedDb
            if (abs(delta) <= 0.2f) {
                commitGain(want)
                return
            }
            val step = when {
                abs(delta) > 6f -> 0.6f
                abs(delta) > 2f -> 0.35f
                else -> 0.2f
            }
            commitGain(appliedDb + if (delta > 0) step else -step)
            mainHandler.postDelayed(this, 12L)
        }
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        mainHandler.removeCallbacks(rampRunnable)
        if (enabled) {
            ensureSession0()
            applyGain(smooth = true)
        } else {
            forceZero()
            if (toneBands == null) releaseAll()
        }
    }

    fun setBoostPercent(percent: Int) {
        targetPercent = GainMapper.clampPercent(percent)
        if (enabled) applyGain(smooth = true)
    }

    /** Force LoudnessEnhancer even where DynamicsProcessing is available. */
    fun setClassicEngine(classic: Boolean) {
        if (preferClassic == classic) return
        preferClassic = classic
        if (classic) toneBands = null
        if (isSession0Active) {
            releaseAll()
            ensureSession0()
            applyGain(smooth = true)
        }
        Log.i(TAG, "Classic engine=$classic")
    }

    /**
     * Tone gains for the DynamicsProcessing pre-EQ; null = flat.
     * Returns false when the caller must fall back to a separate Equalizer.
     */
    fun setTone(bandsDb: List<Float>?): Boolean {
        if (bandsDb == null) {
            toneBands = null
            dynamics?.let { runSafely { it.setTone(null) } }
            if (!enabled) releaseAll()
            return true
        }
        if (!canUseDynamics()) return false
        toneBands = bandsDb
        ensureSession0()
        val dp = dynamics ?: run {
            toneBands = null
            return false
        }
        runSafely {
            dp.setTone(bandsDb)
            dp.enabled = !suspendedForCall
        }
        return true
    }

    /** Instantly mute boost during calls; restore after. */
    fun setSuspendedForCall(suspended: Boolean) {
        if (suspendedForCall == suspended) return
        suspendedForCall = suspended
        mainHandler.removeCallbacks(rampRunnable)
        if (suspended) {
            forceZero()
            dynamics?.let { runSafely { it.enabled = false } }
            Log.i(TAG, "Boost suspended for call")
        } else if (enabled || toneBands != null) {
            ensureSession0()
            dynamics?.let { runSafely { it.enabled = true } }
            applyGain(smooth = true)
            Log.i(TAG, "Boost resumed after call")
        }
    }

    fun attachSession(sessionId: Int) {
        if (!enabled) return
        if (sessionId == 0) {
            ensureSession0()
            applyGain(smooth = true)
        }
    }

    fun detachSession(sessionId: Int) = Unit

    fun ensureSession0() {
        if (isSession0Active) return
        if (!enabled && toneBands == null) return
        appliedDb = 0f
        if (canUseDynamics() && createDynamics()) return
        try {
            val le = LoudnessEnhancer(0)
            le.setTargetGain(0)
            le.enabled = true
            enhancer = le
            lastError = null
            Log.i(TAG, "LoudnessEnhancer on session 0 (fallback)")
        } catch (e: Exception) {
            lastError = e.message ?: "Boost unavailable on this output"
            Log.w(TAG, "LE attach failed", e)
        }
    }

    private fun canUseDynamics(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !preferClassic && !dynamicsFailed

    private fun createDynamics(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return try {
            val dp = DynamicsEngine.create()
            toneBands?.let { dp.setTone(it) }
            dp.enabled = !suspendedForCall
            dynamics = dp
            lastError = null
            Log.i(TAG, "DynamicsProcessing on session 0 (control=${dp.hasControl})")
            true
        } catch (e: Throwable) {
            dynamicsFailed = true
            Log.w(TAG, "DynamicsProcessing unavailable, using LoudnessEnhancer", e)
            false
        }
    }

    fun refresh() {
        if (!enabled || suspendedForCall) return
        ensureSession0()
        applyGain(smooth = false)
    }

    private fun desiredDb(): Float {
        if (!enabled || suspendedForCall || targetPercent <= 100) return 0f
        return GainMapper.percentToDriveDb(targetPercent)
    }

    private fun applyGain(smooth: Boolean) {
        if (!isSession0Active) return
        val want = desiredDb()
        if (want == appliedDb) return

        mainHandler.removeCallbacks(rampRunnable)
        if (!smooth || abs(want - appliedDb) <= 0.5f || suspendedForCall) {
            commitGain(want)
        } else {
            mainHandler.post(rampRunnable)
        }
    }

    private fun forceZero() {
        mainHandler.removeCallbacks(rampRunnable)
        if (isSession0Active) commitGain(0f) else appliedDb = 0f
    }

    private fun commitGain(db: Float) {
        try {
            writeGain(db)
            appliedDb = db
        } catch (e: Exception) {
            lastError = e.message
            Log.w(TAG, "gain update failed", e)
            releaseAll()
            if ((enabled || toneBands != null) && !suspendedForCall) {
                ensureSession0()
                try {
                    writeGain(db)
                    appliedDb = db
                } catch (e2: Exception) {
                    lastError = e2.message
                }
            }
        }
    }

    private fun writeGain(db: Float) {
        dynamics?.let {
            it.setDrive(db)
            return
        }
        enhancer?.let {
            it.setTargetGain((db * 100f).roundToInt())
            // Keep effect object alive during calls but at 0 mB; fully off only when boost disabled
            it.enabled = enabled
        }
    }

    private inline fun runSafely(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            lastError = e.message
            Log.w(TAG, "effect update failed", e)
        }
    }

    fun releaseAll() {
        mainHandler.removeCallbacks(rampRunnable)
        dynamics?.release()
        dynamics = null
        try {
            enhancer?.setTargetGain(0)
            enhancer?.enabled = false
            enhancer?.release()
        } catch (_: Exception) {
        }
        enhancer = null
        appliedDb = 0f
    }

    fun engineLabel(): String = when {
        engine == Engine.DYNAMICS -> "Dynamics engine"
        engine == Engine.LOUDNESS -> "Classic engine"
        canUseDynamics() -> "Dynamics engine (idle)"
        else -> "Classic engine (idle)"
    }

    fun statusLabel(): String {
        return when {
            !enabled -> "Boost off"
            suspendedForCall -> "Paused for call · speaker safe"
            targetPercent <= 100 -> "Ready · clean path"
            isSession0Active -> "Boost ${GainMapper.formatDb(targetPercent)} · ${engineLabel()}"
            else -> "Play music to engage"
        }
    }

    companion object {
        private const val TAG = "BoostManager"
    }
}
