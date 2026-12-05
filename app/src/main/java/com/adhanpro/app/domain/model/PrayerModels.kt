package com.adhanpro.app.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

enum class PrayerName(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val isObligatory: Boolean = true
) {
    FAJR("fajr", "الفجر", "Fajr", true),
    SUNRISE("sunrise", "الشروق", "Sunrise", false),
    DHUHR("dhuhr", "الظهر", "Dhuhr", true),
    ASR("asr", "العصر", "Asr", true),
    MAGHRIB("maghrib", "المغرب", "Maghrib", true),
    ISHA("isha", "العشاء", "Isha", true);

    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

enum class PrayerStatus {
    PASSED,
    NOW,
    UPCOMING
}

data class PrayerTimeItem(
    val name: PrayerName,
    val dateTime: LocalDateTime,
    val status: PrayerStatus,
    val isNext: Boolean,
    val adhanEnabled: Boolean
)

data class DailyPrayerTimes(
    val fajr: LocalDateTime,
    val sunrise: LocalDateTime,
    val dhuhr: LocalDateTime,
    val asr: LocalDateTime,
    val maghrib: LocalDateTime,
    val isha: LocalDateTime
) {
    fun asOrderedList(): List<Pair<PrayerName, LocalDateTime>> = listOf(
        PrayerName.FAJR to fajr,
        PrayerName.SUNRISE to sunrise,
        PrayerName.DHUHR to dhuhr,
        PrayerName.ASR to asr,
        PrayerName.MAGHRIB to maghrib,
        PrayerName.ISHA to isha
    )
}

enum class CalculationMethod(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    ALGERIA(
        id = "algeria",
        nameAr = "وزارة الشؤون الدينية الجزائرية",
        nameEn = "Algerian Ministry of Religious Affairs",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    MWL(
        id = "mwl",
        nameAr = "رابطة العالم الإسلامي",
        nameEn = "Muslim World League (MWL)",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    UMM_AL_QURA(
        id = "umm_al_qura",
        nameAr = "أم القرى - مكة المكرمة",
        nameEn = "Umm Al-Qura University, Makkah",
        fajrAngle = 18.5,
        ishaMinutesAfterMaghrib = 90
    ),
    EGYPT(
        id = "egypt",
        nameAr = "الهيئة المصرية العامة للمساحة",
        nameEn = "Egyptian General Authority of Survey",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    KARACHI(
        id = "karachi",
        nameAr = "جامعة العلوم الإسلامية - كراتشي",
        nameEn = "University of Islamic Sciences, Karachi",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    ISNA(
        id = "isna",
        nameAr = "الجمعية الإسلامية لأمريكا الشمالية",
        nameEn = "ISNA (North America)",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    UOIF(
        id = "uoif",
        nameAr = "اتحاد المنظمات الإسلامية في فرنسا",
        nameEn = "UOIF (France)",
        fajrAngle = 12.0,
        ishaAngle = 12.0
    ),
    DIYANET(
        id = "diyanet",
        nameAr = "رئاسة الشؤون الدينية التركية",
        nameEn = "Diyanet İşleri Başkanlığı (Turkey)",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    );

    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

enum class Madhhab(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val shadowFactor: Int
) {
    SHAFI("shafi", "الشافعي / المالكي / الحنبلي (الجمهور)", "Shafi'i / Maliki / Hanbali", 1),
    HANAFI("hanafi", "الحنفي", "Hanafi", 2);

    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Serializable
data class CityLocation(
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val countryEn: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
) {
    fun localizedDisplay(isArabic: Boolean): String {
        return if (isArabic) "$nameAr، $countryAr" else "$nameEn, $countryEn"
    }
}
