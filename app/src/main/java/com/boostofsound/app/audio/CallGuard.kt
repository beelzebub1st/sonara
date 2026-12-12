package com.boostofsound.app.audio

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Suspends media boost during phone / VoIP calls so speakerphone does not crackle.
 * Uses AudioManager mode (no READ_PHONE_STATE needed).
 */
class CallGuard(
    context: Context,
    private val onCallStateChanged: (inCall: Boolean) -> Unit
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var started = false
    @Volatile private var lastInCall = false

    private val modeListener = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        AudioManager.OnModeChangedListener { mode ->
            evaluate(mode)
        }
    } else {
        null
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!started) return
            evaluate(audioManager.mode)
            handler.postDelayed(this, 750L)
        }
    }

    fun start() {
        if (started) return
        started = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && modeListener != null) {
            audioManager.addOnModeChangedListener({ it.run() }, modeListener)
        }
        evaluate(audioManager.mode)
        handler.post(pollRunnable)
        Log.i(TAG, "CallGuard started")
    }

    fun stop() {
        if (!started) return
        started = false
        handler.removeCallbacks(pollRunnable)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && modeListener != null) {
            try {
                audioManager.removeOnModeChangedListener(modeListener)
            } catch (_: Exception) {
            }
        }
        if (lastInCall) {
            lastInCall = false
            onCallStateChanged(false)
        }
        Log.i(TAG, "CallGuard stopped")
    }

    fun isInCallNow(): Boolean = isCallMode(audioManager.mode)

    private fun evaluate(mode: Int) {
        val inCall = isCallMode(mode)
        if (inCall != lastInCall) {
            lastInCall = inCall
            Log.i(TAG, "Call state → inCall=$inCall mode=$mode")
            onCallStateChanged(inCall)
        }
    }

    companion object {
        private const val TAG = "CallGuard"

        fun isCallMode(mode: Int): Boolean {
            return mode == AudioManager.MODE_IN_CALL ||
                mode == AudioManager.MODE_IN_COMMUNICATION ||
                mode == AudioManager.MODE_RINGTONE
        }
    }
}
