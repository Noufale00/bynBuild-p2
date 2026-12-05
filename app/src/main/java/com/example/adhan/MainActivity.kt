package com.example.adhan

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Date

class MainActivity : AppCompatActivity() {
    private lateinit var citySpinner: Spinner
    private lateinit var content: LinearLayout
    private val prefs by lazy { getSharedPreferences("adhan", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        requestNotificationPermission()
        buildScreen()
        render()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 28, 22, 20); setBackgroundColor(0xFFF4F7F4.toInt()) }
        val title = TextView(this).apply { text = "☪ أذان"; textSize = 30f; setTextColor(0xFF0B493A.toInt()); gravity = android.view.Gravity.CENTER; setPadding(0, 8, 0, 18) }
        root.addView(title)
        citySpinner = Spinner(this)
        citySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, PrayerCalculator.cities.map { it.name })
        val saved = prefs.getInt("city", 0).coerceIn(0, PrayerCalculator.cities.lastIndex)
        citySpinner.setSelection(saved)
        root.addView(citySpinner)
        citySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                prefs.edit().putInt("city", position).apply(); render()
            }
        }
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 18, 0, 0) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val note = TextView(this).apply { text = "طريقة الحساب: رابطة العالم الإسلامي • المذهب: الشافعي\nتأكد من اختيار مدينتك ومنح إذن الإشعارات."; textSize = 12f; setTextColor(0xFF65756D.toInt()); gravity = android.view.Gravity.CENTER; setPadding(4, 14, 4, 4) }
        root.addView(note)
        setContentView(root)
    }

    private fun render() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val city = PrayerCalculator.cities.getOrElse(prefs.getInt("city", 0)) { PrayerCalculator.cities[0] }
        val prayers = PrayerCalculator.today(city)
        val heading = TextView(this).apply { text = "مواقيت الصلاة اليوم"; textSize = 21f; setTextColor(0xFF0B493A.toInt()); gravity = android.view.Gravity.CENTER; setPadding(0, 8, 0, 16) }
        content.addView(heading)
        val next = prayers.firstOrNull { it.time.after(Date()) }
        val nextText = TextView(this).apply { text = next?.let { "الصلاة القادمة: ${it.label} • ${PrayerCalculator.format(it.time)}" } ?: "اكتملت صلوات اليوم"; textSize = 17f; setTextColor(0xFF126B55.toInt()); gravity = android.view.Gravity.CENTER; setPadding(12, 16, 12, 16); setBackgroundColor(0xFFE1EEE7.toInt()) }
        content.addView(nextText)
        prayers.forEach { entry ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(18, 18, 18, 18); gravity = android.view.Gravity.CENTER_VERTICAL; setBackgroundColor(if (entry == next) 0xFFDCEBE2.toInt() else 0xFFFFFFFF.toInt()) }
            val name = TextView(this).apply { text = entry.label; textSize = 18f; setTextColor(0xFF18382E.toInt()) }
            val time = TextView(this).apply { text = PrayerCalculator.format(entry.time); textSize = 18f; setTextColor(0xFF126B55.toInt()); gravity = android.view.Gravity.END }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f)); row.addView(time)
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = 8; content.addView(row, lp)
        }
        scheduleForCity(this, city)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "تنبيهات الصلاة", NotificationManager.IMPORTANCE_HIGH).apply { description = "إشعارات عند دخول وقت الصلاة" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_times"
        fun scheduleAll(context: Context) {
            val index = context.getSharedPreferences("adhan", Context.MODE_PRIVATE).getInt("city", 0).coerceIn(0, PrayerCalculator.cities.lastIndex)
            scheduleForCity(context, PrayerCalculator.cities[index])
        }
        private fun scheduleForCity(context: Context, city: PrayerCalculator.City) {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            PrayerCalculator.today(city).filter { it.prayer != com.batoulapps.adhan.Prayer.SUNRISE && it.time.time > now }.forEach { entry ->
                val intent = Intent(context, PrayerAlarmReceiver::class.java).putExtra("prayer_name", entry.label)
                val id = entry.prayer.ordinal + 100
                val pending = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
                        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.time.time, pending)
                    } else manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.time.time, pending)
                } catch (_: SecurityException) { manager.set(AlarmManager.RTC_WAKEUP, entry.time.time, pending) }
            }
        }
    }
}
