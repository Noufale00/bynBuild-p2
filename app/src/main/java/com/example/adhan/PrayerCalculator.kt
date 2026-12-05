package com.example.adhan

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Prayer
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PrayerCalculator {
    // Default location: Telerghma, Mila, Algeria. Change it from the city selector in the app.
    data class City(val name: String, val latitude: Double, val longitude: Double)
    val cities = listOf(
        City("تلاغمة - ميلة", 36.1167, 6.3667),
        City("الجزائر العاصمة", 36.7538, 3.0588),
        City("قسنطينة", 36.3650, 6.6147),
        City("ميلة", 36.4500, 6.2644),
        City("سطيف", 36.1900, 5.4100),
        City("وهران", 35.6971, -0.6308),
        City("عنابة", 36.9000, 7.7667),
        City("باتنة", 35.5550, 6.1740),
        City("بسكرة", 34.8500, 5.7330),
        City("تيزي وزو", 36.7169, 4.0497)
    )

    data class Entry(val prayer: Prayer, val label: String, val time: Date)

    fun today(city: City): List<Entry> {
        val now = Date()
        val calendar = java.util.Calendar.getInstance()
        val components = DateComponents(calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH) + 1, calendar.get(java.util.Calendar.DAY_OF_MONTH))
        val params = CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        params.madhab = com.batoulapps.adhan.Madhab.SHAFI
        val times = PrayerTimes(Coordinates(city.latitude, city.longitude), components, params)
        return listOf(
            Entry(Prayer.FAJR, "الفجر", times.fajr),
            Entry(Prayer.SUNRISE, "الشروق", times.sunrise),
            Entry(Prayer.DHUHR, "الظهر", times.dhuhr),
            Entry(Prayer.ASR, "العصر", times.asr),
            Entry(Prayer.MAGHRIB, "المغرب", times.maghrib),
            Entry(Prayer.ISHA, "العشاء", times.isha)
        )
    }

    fun format(date: Date): String = SimpleDateFormat("hh:mm a", Locale("ar", "DZ")).format(date)
}
