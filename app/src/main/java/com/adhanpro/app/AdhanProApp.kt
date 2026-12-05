package com.adhanpro.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.adhanpro.app.adhan.AdhanPlaybackService

class AdhanProApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            AdhanPlaybackService.CHANNEL_ID,
            getString(R.string.adhan_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.adhan_channel_desc)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }
}
