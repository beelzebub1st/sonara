package com.boostofsound.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.boostofsound.app.BoostOfSoundApp
import com.boostofsound.app.MainActivity
import com.boostofsound.app.R
import com.boostofsound.app.audio.CallGuard
import com.boostofsound.app.audio.GainMapper
import com.boostofsound.app.data.BuiltInPresets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Holds the single session-0 boost effect (DynamicsProcessing or LoudnessEnhancer).
 * CallGuard zeros boost during phone/VoIP so speakerphone stays clean.
 */
class BoostForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var prefsJob: Job? = null
    private val handler = Handler(Looper.getMainLooper())
    private var boostActive = false
    private var callGuard: CallGuard? = null
    private var lastEqEnabled = false
    private var lastPresetId = "flat"
    private var lastCustomBands: List<Float> = emptyList()
    private var lastBass = 0
    private var lastVirt = 0

    private val debouncedRefresh = Runnable {
        val app = BoostOfSoundApp.instance
        if (boostActive && !app.boostManager.isSuspendedForCall) {
            app.boostManager.refresh()
        }
    }

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            if (!boostActive) return
            handler.removeCallbacks(debouncedRefresh)
            handler.postDelayed(debouncedRefresh, 400L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        am.registerAudioPlaybackCallback(playbackCallback, handler)

        callGuard = CallGuard(this) { inCall ->
            val app = BoostOfSoundApp.instance
            app.boostManager.setSuspendedForCall(inCall)
            if (inCall) {
                // Tone EQ on the global mix also dirties speakerphone
                app.equalizerManager.setEnabled(false)
            } else {
                restoreEqAfterCall()
            }
            val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.notify(
                NOTIFICATION_ID,
                buildNotification(app.boostManager.currentPercent, app.boostManager.statusLabel())
            )
        }.also { it.start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISABLE -> {
                scope.launch {
                    BoostOfSoundApp.instance.preferencesRepository.setBoostEnabled(false)
                    stopSelfSafely()
                }
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                stopSelfSafely()
                return START_NOT_STICKY
            }
        }

        val app = BoostOfSoundApp.instance
        // Sync call state immediately in case we started mid-call
        app.boostManager.setSuspendedForCall(callGuard?.isInCallNow() == true)
        startAsForeground(buildNotification(app.boostManager.currentPercent, "Ready"))

        prefsJob?.cancel()
        prefsJob = scope.launch {
            app.preferencesRepository.preferences.collect { p ->
                app.boostManager.setClassicEngine(p.classicEngine)
                applyState(
                    p.boostEnabled,
                    p.boostPercent,
                    p.eqEnabled,
                    p.presetId,
                    p.customBandsDb,
                    p.bassBoost,
                    p.virtualizer
                )
                val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(p.boostPercent, app.boostManager.statusLabel()))
            }
        }
        return START_STICKY
    }

    private fun applyState(
        boostEnabled: Boolean,
        boostPercent: Int,
        eqEnabled: Boolean,
        presetId: String,
        customBands: List<Float>,
        bass: Int,
        virt: Int
    ) {
        val app = BoostOfSoundApp.instance
        boostActive = boostEnabled && boostPercent > 100
        lastEqEnabled = eqEnabled
        lastPresetId = presetId
        lastCustomBands = customBands
        lastBass = bass
        lastVirt = virt
        val inCall = callGuard?.isInCallNow() == true || app.boostManager.isSuspendedForCall

        if (boostEnabled || eqEnabled) {
            app.audioSessionTracker.start()
        }

        app.boostManager.setBoostPercent(boostPercent)
        app.boostManager.setEnabled(boostEnabled)
        if (inCall) {
            app.boostManager.setSuspendedForCall(true)
        }

        if (eqEnabled && !inCall) {
            applyEq(presetId, customBands, bass, virt)
        } else {
            app.equalizerManager.setEnabled(false)
            app.equalizerManager.releaseAll()
        }

        if (!boostEnabled && !eqEnabled) {
            app.audioSessionTracker.stop()
            app.boostManager.releaseAll()
            app.equalizerManager.releaseAll()
        }
    }

    private fun restoreEqAfterCall() {
        if (!lastEqEnabled) return
        applyEq(lastPresetId, lastCustomBands, lastBass, lastVirt)
    }

    private fun applyEq(presetId: String, customBands: List<Float>, bass: Int, virt: Int) {
        val app = BoostOfSoundApp.instance
        app.equalizerManager.ensureSession0()
        app.equalizerManager.setEnabled(true)
        if (presetId == "custom") {
            app.equalizerManager.applyCustomBands(customBands, bass, virt)
        } else {
            app.equalizerManager.applyPreset(BuiltInPresets.byId(presetId))
        }
    }

    private fun startAsForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(percent: Int, status: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val disableIntent = PendingIntent.getService(
            this, 1,
            Intent(this, BoostForegroundService::class.java).setAction(ACTION_DISABLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val app = BoostOfSoundApp.instance
        val text = when {
            app.boostManager.isSuspendedForCall -> "Paused for call · speaker safe"
            percent > 100 -> "Boost $percent% · ${GainMapper.formatDb(percent)} · ${app.boostManager.engineLabel()}"
            else -> status
        }
        return NotificationCompat.Builder(this, BoostOfSoundApp.CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, getString(R.string.notification_disable), disableIntent)
            .addAction(0, getString(R.string.notification_open), openIntent)
            .build()
    }

    private fun stopSelfSafely() {
        boostActive = false
        handler.removeCallbacks(debouncedRefresh)
        callGuard?.stop()
        callGuard = null
        val app = BoostOfSoundApp.instance
        app.audioSessionTracker.stop()
        app.boostManager.setSuspendedForCall(false)
        app.boostManager.setEnabled(false)
        app.boostManager.releaseAll()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        boostActive = false
        handler.removeCallbacks(debouncedRefresh)
        callGuard?.stop()
        callGuard = null
        try {
            val am = getSystemService(AUDIO_SERVICE) as AudioManager
            am.unregisterAudioPlaybackCallback(playbackCallback)
        } catch (_: Exception) {
        }
        prefsJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 42
        const val ACTION_DISABLE = "com.boostofsound.app.DISABLE"
        const val ACTION_STOP = "com.boostofsound.app.STOP"
        const val ACTION_START = "com.boostofsound.app.START"

        fun start(context: Context) {
            val intent = Intent(context, BoostForegroundService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, BoostForegroundService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
