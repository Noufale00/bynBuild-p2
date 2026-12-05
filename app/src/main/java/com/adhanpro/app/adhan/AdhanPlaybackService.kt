package com.adhanpro.app.adhan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.adhanpro.app.MainActivity
import com.adhanpro.app.R
import com.adhanpro.app.data.preferences.SettingsRepository
import com.adhanpro.app.domain.model.AdhanMode
import com.adhanpro.app.domain.model.MuezzinVoice
import com.adhanpro.app.domain.model.PrayerName
import com.adhanpro.app.domain.model.UserSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AdhanPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "adhan_pro_alerts_channel"
        const val NOTIFICATION_ID = 7001
        const val ACTION_START_ADHAN = "com.adhanpro.app.START_ADHAN"
        const val ACTION_STOP_ADHAN = "com.adhanpro.app.STOP_ADHAN"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var chimeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ADHAN) {
            stopPlaybackAndSelf()
            return START_NOT_STICKY
        }

        val prayerKey = intent?.getStringExtra(AdhanAlarmScheduler.EXTRA_PRAYER_KEY) ?: PrayerName.FAJR.key
        val prayer = PrayerName.entries.find { it.key == prayerKey } ?: PrayerName.FAJR

        createNotificationChannel()
        // Immediately promote to foreground to satisfy Android 8+ requirements
        startForeground(NOTIFICATION_ID, buildNotification(prayer, isArabic = true, city = ""))

        serviceScope.launch {
            val settings = SettingsRepository(applicationContext).settingsFlow.first()
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(
                NOTIFICATION_ID,
                buildNotification(prayer, settings.language.isArabic, settings.localizedCityName())
            )
            playAdhanAudio(settings)
        }

        return START_NOT_STICKY
    }

    private fun playAdhanAudio(settings: UserSettings) {
        stopAudioOnly()
        val volume = settings.adhanVolume.coerceIn(0f, 1f)
        val isShort = settings.adhanMode == AdhanMode.SHORT_ALERT

        when (settings.muezzinVoice) {
            MuezzinVoice.CUSTOM_AUDIO -> {
                val uriStr = settings.customAudioUri
                if (uriStr.isNotBlank()) {
                    val started = tryPlayMediaPlayer(Uri.parse(uriStr), volume, isShort)
                    if (started) return
                }
                playGentleChime(volume, isShort)
            }
            MuezzinVoice.SYSTEM_ALARM -> {
                val uri = if (isShort) {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                if (uri != null && tryPlayMediaPlayer(uri, volume, isShort)) return
                playGentleChime(volume, isShort)
            }
            MuezzinVoice.GENTLE_CHIME -> {
                playGentleChime(volume, isShort)
            }
        }
    }

    private fun tryPlayMediaPlayer(uri: Uri, volume: Float, isShort: Boolean): Boolean {
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(applicationContext, uri)
                setVolume(volume, volume)
                setOnCompletionListener { stopPlaybackAndSelf() }
                setOnErrorListener { _, _, _ ->
                    stopPlaybackAndSelf()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            if (isShort) {
                serviceScope.launch {
                    delay(8_000)
                    stopPlaybackAndSelf()
                }
            } else {
                // Auto-stop safety cap after 3.5 minutes
                serviceScope.launch {
                    delay(210_000)
                    stopPlaybackAndSelf()
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun playGentleChime(volume: Float, isShort: Boolean) {
        chimeJob = serviceScope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 22050
                val notes = if (isShort) {
                    listOf(523.25, 659.25, 783.99) // C5, E5, G5
                } else {
                    listOf(440.0, 523.25, 659.25, 587.33, 523.25, 659.25, 783.99, 659.25)
                }
                val noteDurationSec = 0.65
                val samplesPerNote = (sampleRate * noteDurationSec).toInt()
                val totalSamples = samplesPerNote * notes.size
                val pcm = ShortArray(totalSamples)

                for (nIdx in notes.indices) {
                    val freq = notes[nIdx]
                    val offset = nIdx * samplesPerNote
                    for (i in 0 until samplesPerNote) {
                        val t = i.toDouble() / sampleRate
                        val envelope = exp(-3.5 * t) * (1.0 - exp(-80.0 * t))
                        val sample = (sin(2.0 * PI * freq * t) + 0.3 * sin(4.0 * PI * freq * t)) *
                            envelope * volume * 0.55
                        pcm[offset + i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                delay((notes.size * noteDurationSec * 1000).toLong() + 500L)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore cancellation
            } finally {
                withContext(Dispatchers.Main) {
                    stopPlaybackAndSelf()
                }
            }
        }
    }

    private fun buildNotification(prayer: PrayerName, isArabic: Boolean, city: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AdhanPlaybackService::class.java).apply { action = ACTION_STOP_ADHAN },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prayerLabel = prayer.localizedName(isArabic)
        val title = if (isArabic) "حان الآن موعد $prayerLabel" else "Time for $prayerLabel"
        val body = if (city.isNotBlank()) {
            if (isArabic) "حان وقت صلاة $prayerLabel في $city" else "It is now time for $prayerLabel in $city"
        } else {
            if (isArabic) "تنبيه الأذان" else "Adhan Alert"
        }
        val stopLabel = if (isArabic) "إيقاف الأذان" else "Stop Adhan"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openIntent)
            .addAction(0, stopLabel, stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.adhan_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.adhan_channel_desc)
            setSound(null, null) // Sound is handled by AdhanPlaybackService directly
        }
        nm.createNotificationChannel(channel)
    }

    private fun stopAudioOnly() {
        chimeJob?.cancel()
        chimeJob = null
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    private fun stopPlaybackAndSelf() {
        stopAudioOnly()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudioOnly()
        serviceScope.cancel()
        super.onDestroy()
    }
}
