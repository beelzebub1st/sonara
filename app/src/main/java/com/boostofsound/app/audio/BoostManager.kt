package com.boostofsound.app.audio

import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.math.abs

/**
 * Single clean LoudnessEnhancer on session 0.
 * Suspends to 0 mB during calls (speakerphone) so voice is not distorted.
 */
class BoostManager {
    private var enhancer: LoudnessEnhancer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var targetPercent = 100
    @Volatile private var enabled = false
    @Volatile private var suspendedForCall = false
    @Volatile private var appliedMb = 0
    @Volatile var lastError: String? = null
        private set

    val isSession0Active: Boolean get() = enhancer != null
    val isEnabled: Boolean get() = enabled
    val isSuspendedForCall: Boolean get() = suspendedForCall
    val currentPercent: Int get() = targetPercent
    val activeSessionCount: Int get() = if (enhancer != null) 1 else 0

    private val rampRunnable = object : Runnable {
        override fun run() {
            val le = enhancer ?: return
            if (!enabled || suspendedForCall) return
            val want = desiredMillibels()
            val delta = want - appliedMb
            if (abs(delta) <= 150) {
                commitGain(le, want)
                return
            }
            val step = when {
                abs(delta) > 2000 -> if (delta > 0) 500 else -500
                abs(delta) > 800 -> if (delta > 0) 300 else -300
                else -> if (delta > 0) 150 else -150
            }
            commitGain(le, appliedMb + step)
            mainHandler.postDelayed(this, 12L)
        }
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        mainHandler.removeCallbacks(rampRunnable)
        if (enabled) {
            ensureSession0()
            applyGain(smooth = false)
        } else {
            forceZero()
            releaseAll()
        }
    }

    fun setBoostPercent(percent: Int) {
        targetPercent = GainMapper.clampPercent(percent)
        if (enabled) applyGain(smooth = true)
    }

    /** Instantly mute boost during calls; restore after. */
    fun setSuspendedForCall(suspended: Boolean) {
        if (suspendedForCall == suspended) return
        suspendedForCall = suspended
        mainHandler.removeCallbacks(rampRunnable)
        if (suspended) {
            forceZero()
            Log.i(TAG, "Boost suspended for call")
        } else if (enabled) {
            ensureSession0()
            applyGain(smooth = true)
            Log.i(TAG, "Boost resumed after call")
        }
    }

    fun attachSession(sessionId: Int) {
        if (!enabled) return
        if (sessionId == 0) {
            ensureSession0()
            applyGain(smooth = false)
        }
    }

    fun detachSession(sessionId: Int) = Unit

    fun ensureSession0() {
        if (enhancer != null) return
        try {
            val le = LoudnessEnhancer(0)
            le.enabled = true
            enhancer = le
            appliedMb = 0
            lastError = null
            Log.i(TAG, "LoudnessEnhancer on session 0")
        } catch (e: Exception) {
            lastError = e.message ?: "Boost unavailable on this output"
            Log.w(TAG, "LE attach failed", e)
        }
    }

    fun refresh() {
        if (!enabled || suspendedForCall) return
        ensureSession0()
        applyGain(smooth = false)
    }

    private fun desiredMillibels(): Int {
        if (!enabled || suspendedForCall || targetPercent <= 100) return 0
        return GainMapper.percentToMillibels(targetPercent)
    }

    private fun applyGain(smooth: Boolean) {
        val le = enhancer ?: return
        val want = desiredMillibels()
        if (want == appliedMb) return

        mainHandler.removeCallbacks(rampRunnable)
        if (!smooth || abs(want - appliedMb) <= 300 || want == 0 || suspendedForCall) {
            commitGain(le, want)
        } else {
            mainHandler.post(rampRunnable)
        }
    }

    private fun forceZero() {
        mainHandler.removeCallbacks(rampRunnable)
        enhancer?.let { commitGain(it, 0) } ?: run { appliedMb = 0 }
    }

    private fun commitGain(le: LoudnessEnhancer, mb: Int) {
        try {
            le.setTargetGain(mb)
            // Keep effect object alive during calls but at 0 mB; fully off only when boost disabled
            le.enabled = enabled
            appliedMb = mb
            Log.i(TAG, "LE gain=${mb}mB (${mb / 100.0} dB) @ $targetPercent% callSuspend=$suspendedForCall")
        } catch (e: Exception) {
            lastError = e.message
            Log.w(TAG, "setTargetGain failed", e)
            releaseAll()
            if (enabled && !suspendedForCall) {
                ensureSession0()
                try {
                    enhancer?.setTargetGain(mb)
                    enhancer?.enabled = true
                    appliedMb = mb
                } catch (e2: Exception) {
                    lastError = e2.message
                }
            }
        }
    }

    fun releaseAll() {
        mainHandler.removeCallbacks(rampRunnable)
        try {
            enhancer?.setTargetGain(0)
            enhancer?.enabled = false
            enhancer?.release()
        } catch (_: Exception) {
        }
        enhancer = null
        appliedMb = 0
    }

    fun statusLabel(): String {
        return when {
            !enabled -> "Boost off"
            suspendedForCall -> "Paused for call · speaker safe"
            targetPercent <= 100 -> "Ready · clean path"
            enhancer != null -> "Boost ${GainMapper.formatDb(targetPercent)}"
            else -> "Play music to engage"
        }
    }

    companion object {
        private const val TAG = "BoostManager"
    }
}
