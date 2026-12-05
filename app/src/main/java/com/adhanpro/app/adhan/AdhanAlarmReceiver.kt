package com.adhanpro.app.adhan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.adhanpro.app.MainActivity
import com.adhanpro.app.R
import com.adhanpro.app.data.preferences.SettingsRepository
import com.adhanpro.app.domain.model.AdhanMode
import com.adhanpro.app.domain.model.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerKey = intent.getStringExtra(AdhanAlarmScheduler.EXTRA_PRAYER_KEY) ?: return
        val prayer = PrayerName.entries.find { it.key == prayerKey } ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SettingsRepository(context)
                val settings = repo.settingsFlow.first()

                if (!settings.isPrayerEnabled(prayer)) {
                    AdhanAlarmScheduler.scheduleAllUpcoming(context, settings)
                    return@launch
                }

                val shouldMute = shouldRespectSilenceOrDnd(context, settings.respectSilentAndDnd)
                if (shouldMute || settings.adhanMode == AdhanMode.SILENT_NOTIFICATION) {
                    postSilentPrayerNotification(context, prayer, settings.language.isArabic, settings.localizedCityName())
                } else {
                    val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                        action = AdhanPlaybackService.ACTION_START_ADHAN
                        putExtra(AdhanAlarmScheduler.EXTRA_PRAYER_KEY, prayer.key)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }

                // Schedule next day's prayer alarms
                AdhanAlarmScheduler.scheduleAllUpcoming(context, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun shouldRespectSilenceOrDnd(context: Context, respectSetting: Boolean): Boolean {
        if (!respectSetting) return false
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val isSilentOrVibrate = audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isDnd = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        return isSilentOrVibrate || isDnd
    }

    private fun postSilentPrayerNotification(
        context: Context,
        prayer: PrayerName,
        isArabic: Boolean,
        city: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = AdhanPlaybackService.CHANNEL_ID
        val channel = NotificationChannel(
            channelId,
            context.getString(R.string.adhan_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(channel)

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prayerLabel = prayer.localizedName(isArabic)
        val title = if (isArabic) "حان الآن موعد $prayerLabel" else "Time for $prayerLabel"
        val body = if (isArabic) "حان وقت صلاة $prayerLabel في $city" else "It is now time for $prayerLabel in $city"

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .build()

        nm.notify(2000 + prayer.ordinal, notification)
    }
}
