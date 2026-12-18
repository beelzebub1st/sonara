package com.boostofsound.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.boostofsound.app.audio.AudioSessionTracker
import com.boostofsound.app.audio.BoostManager
import com.boostofsound.app.audio.EqualizerManager
import com.boostofsound.app.data.PreferencesRepository

class BoostOfSoundApp : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var boostManager: BoostManager
        private set
    lateinit var equalizerManager: EqualizerManager
        private set
    lateinit var audioSessionTracker: AudioSessionTracker
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferencesRepository = PreferencesRepository(this)
        boostManager = BoostManager()
        equalizerManager = EqualizerManager(boostManager)
        audioSessionTracker = AudioSessionTracker(this, boostManager, equalizerManager)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "boost_status"
        lateinit var instance: BoostOfSoundApp
            private set
    }
}
