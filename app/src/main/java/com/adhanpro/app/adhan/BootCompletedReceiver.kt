package com.adhanpro.app.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adhanpro.app.data.preferences.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = SettingsRepository(context).settingsFlow.first()
                    AdhanAlarmScheduler.scheduleAllUpcoming(context, settings)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
