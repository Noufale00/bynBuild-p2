package com.adhanpro.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.adhanpro.app.domain.model.PrayerName
import com.adhanpro.app.domain.model.UserSettings
import com.adhanpro.app.domain.prayer.PrayerTimeCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object AdhanAlarmScheduler {

    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val ACTION_ADHAN_ALARM = "com.adhanpro.app.ACTION_ADHAN_ALARM"

    fun scheduleAllUpcoming(context: Context, settings: UserSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val zoneId = runCatching { ZoneId.of(settings.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val now = LocalDateTime.now(zoneId)

        val today = LocalDate.now(zoneId)
        val tomorrow = today.plusDays(1)

        val todayTimes = PrayerTimeCalculator.calculate(
            today, settings.latitude, settings.longitude, zoneId,
            settings.calculationMethod, settings.madhhab
        )
        val tomorrowTimes = PrayerTimeCalculator.calculate(
            tomorrow, settings.latitude, settings.longitude, zoneId,
            settings.calculationMethod, settings.madhhab
        )

        val todayMap = todayTimes.asOrderedList().toMap()
        val tomorrowMap = tomorrowTimes.asOrderedList().toMap()

        PrayerName.entries.forEach { prayer ->
            val requestCode = 1000 + prayer.ordinal
            val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                action = ACTION_ADHAN_ALARM
                putExtra(EXTRA_PRAYER_KEY, prayer.key)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (!settings.isPrayerEnabled(prayer)) {
                alarmManager.cancel(pendingIntent)
                return@forEach
            }

            val todayTime = todayMap[prayer]
            val targetTime = if (todayTime != null && todayTime.isAfter(now)) {
                todayTime
            } else {
                tomorrowMap[prayer]
            } ?: return@forEach

            val triggerMillis = targetTime.atZone(zoneId).toInstant().toEpochMilli()

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }
}
