package com.boostofsound.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.boostofsound.app.BoostOfSoundApp
import com.boostofsound.app.audio.GainMapper
import com.boostofsound.app.ui.overlay.VolumeHudOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BoostAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var hud: VolumeHudOverlay? = null
    private var repeating = false
    private var lastKeyCode = 0
    private var repeatDelayMs = 80L

    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (!repeating) return
            handleVolumeKey(lastKeyCode, fromRepeat = true)
            repeatDelayMs = (repeatDelayMs * 0.9).toLong().coerceAtLeast(40L)
            handler.postDelayed(this, repeatDelayMs)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        hud = VolumeHudOverlay(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return super.onKeyEvent(event)
        }

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) {
                    lastKeyCode = keyCode
                    repeating = true
                    repeatDelayMs = 80L
                    handleVolumeKey(keyCode, fromRepeat = false)
                    handler.removeCallbacks(repeatRunnable)
                    handler.postDelayed(repeatRunnable, 400L)
                }
                return true
            }
            KeyEvent.ACTION_UP -> {
                repeating = false
                handler.removeCallbacks(repeatRunnable)
                return true
            }
        }
        return true
    }

    private fun handleVolumeKey(keyCode: Int, fromRepeat: Boolean) {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val app = BoostOfSoundApp.instance

        scope.launch {
            val prefs = app.preferencesRepository.preferences.first()
            var boost = prefs.boostPercent
            val maxBoost = prefs.maxBoostPercent.coerceIn(100, 200)

            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                if (current < max) {
                    // Clear boost when leaving max via up from below (stay normal)
                    if (boost > 100) {
                        boost = 100
                        app.preferencesRepository.setBoostPercent(100)
                    }
                    am.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        0
                    )
                } else {
                    // At max media volume — step boost
                    if (!prefs.boostEnabled) {
                        app.preferencesRepository.setBoostEnabled(true)
                        BoostForegroundService.start(applicationContext)
                    }
                    val next = GainMapper.nudge(boost, +5).coerceAtMost(maxBoost)
                    if (next != boost) {
                        boost = next
                        app.preferencesRepository.setBoostPercent(next)
                        tickHaptic()
                    }
                }
            } else {
                // Volume down
                if (boost > 100) {
                    val prev = GainMapper.nudge(boost, -5)
                    boost = prev
                    app.preferencesRepository.setBoostPercent(prev)
                    tickHaptic()
                } else {
                    am.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        0
                    )
                }
            }

            val newVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val mediaPct = if (max == 0) 0 else (newVol * 100) / max
            hud?.show(mediaPct, boost)
        }
    }

    private fun tickHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VibratorManager::class.java)
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(20)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        repeating = false
        handler.removeCallbacks(repeatRunnable)
        hud?.hide()
        hud = null
        scope.cancel()
        instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: BoostAccessibilityService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val expected = "${context.packageName}/${BoostAccessibilityService::class.java.canonicalName}"
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }
}
