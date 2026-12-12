package com.boostofsound.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.boostofsound.app.BoostOfSoundApp
import com.boostofsound.app.service.BoostForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = BoostOfSoundApp.instance.preferencesRepository.preferences.first()
                if (prefs.startOnBoot && (prefs.boostEnabled || prefs.eqEnabled)) {
                    BoostForegroundService.start(context.applicationContext)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
