package com.boostofsound.app.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.audiofx.AudioEffect
import android.os.Build
import android.util.Log

/**
 * Keeps session-0 loudness alive for YouTube Music.
 * Does NOT create Equalizer here — attaching EQ + LoudnessEnhancer together
 * on session 0 was a major crackle source on Samsung.
 */
class AudioSessionTracker(
    private val context: Context,
    private val boostManager: BoostManager,
    private val equalizerManager: EqualizerManager
) {
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1)
            if (sessionId < 0) return
            when (intent.action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                    Log.i(TAG, "OPEN session=$sessionId")
                    // Boost stays on session 0 only — never stack per-session LE
                    boostManager.attachSession(0)
                    // Skip EQ during calls (speakerphone crackle)
                    if (!boostManager.isSuspendedForCall) {
                        equalizerManager.attachSession(sessionId)
                    }
                }
                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                    Log.i(TAG, "CLOSE session=$sessionId")
                    equalizerManager.detachSession(sessionId)
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        registered = true
        // Only loudness — never auto-create EQ
        boostManager.ensureSession0()
        Log.i(TAG, "AudioSessionTracker started (boost-only seed)")
    }

    fun stop() {
        if (!registered) return
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
        registered = false
    }

    companion object {
        private const val TAG = "AudioSessionTracker"
    }
}
