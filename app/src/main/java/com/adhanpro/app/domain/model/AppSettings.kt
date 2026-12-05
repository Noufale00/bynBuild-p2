package com.adhanpro.app.domain.model

enum class AppLanguage(val code: String, val labelAr: String, val labelEn: String) {
    ARABIC("ar", "العربية", "Arabic"),
    ENGLISH("en", "الإنجليزية", "English");

    val isArabic: Boolean get() = this == ARABIC
}

enum class AdhanMode(val id: String, val nameAr: String, val nameEn: String) {
    FULL("full", "أذان كامل", "Full Adhan"),
    SHORT_ALERT("short", "تنبيه مختصر", "Short Alert"),
    SILENT_NOTIFICATION("silent", "إشعار صامت فقط", "Silent Notification");

    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

enum class MuezzinVoice(val id: String, val nameAr: String, val nameEn: String) {
    SYSTEM_ALARM("system_alarm", "نغمة التنبيه الافتراضية", "Default System Alarm"),
    GENTLE_CHIME("gentle_chime", "نغمة هادئة مدمجة", "Built-in Gentle Chime"),
    CUSTOM_AUDIO("custom_audio", "ملف صوتي مخصص من الجهاز", "Custom Local Audio File");

    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ARABIC,
    val isDarkTheme: Boolean = true,
    val useGpsLocation: Boolean = false,
    val latitude: Double = 34.8504,
    val longitude: Double = 5.7281,
    val cityNameAr: String = "بسكرة",
    val cityNameEn: String = "Biskra",
    val countryAr: String = "الجزائر",
    val countryEn: String = "Algeria",
    val timeZoneId: String = "Africa/Algiers",
    val lastLocationUpdateMillis: Long = System.currentTimeMillis(),
    val calculationMethod: CalculationMethod = CalculationMethod.ALGERIA,
    val madhhab: Madhhab = Madhhab.SHAFI,
    val fajrEnabled: Boolean = true,
    val sunriseEnabled: Boolean = false,
    val dhuhrEnabled: Boolean = true,
    val asrEnabled: Boolean = true,
    val maghribEnabled: Boolean = true,
    val ishaEnabled: Boolean = true,
    val adhanMode: AdhanMode = AdhanMode.FULL,
    val muezzinVoice: MuezzinVoice = MuezzinVoice.GENTLE_CHIME,
    val customAudioUri: String = "",
    val adhanVolume: Float = 0.85f,
    val respectSilentAndDnd: Boolean = true,
    val quranFontSizeSp: Float = 24f,
    val quranNightMode: Boolean = true,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhraseIndex: Int = 0,
    val tasbihLifetimeTotal: Long = 0L,
    val tasbihHapticEnabled: Boolean = true
) {
    fun isPrayerEnabled(prayerName: PrayerName): Boolean = when (prayerName) {
        PrayerName.FAJR -> fajrEnabled
        PrayerName.SUNRISE -> sunriseEnabled
        PrayerName.DHUHR -> dhuhrEnabled
        PrayerName.ASR -> asrEnabled
        PrayerName.MAGHRIB -> maghribEnabled
        PrayerName.ISHA -> ishaEnabled
    }

    fun localizedCityName(): String {
        return if (language.isArabic) {
            if (countryAr.isNotBlank()) "$cityNameAr، $countryAr" else cityNameAr
        } else {
            if (countryEn.isNotBlank()) "$cityNameEn, $countryEn" else cityNameEn
        }
    }
}
