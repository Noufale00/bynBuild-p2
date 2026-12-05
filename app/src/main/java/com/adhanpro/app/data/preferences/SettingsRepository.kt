package com.adhanpro.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.adhanpro.app.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "adhan_pro_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CITY_AR = stringPreferencesKey("city_ar")
        val CITY_EN = stringPreferencesKey("city_en")
        val COUNTRY_AR = stringPreferencesKey("country_ar")
        val COUNTRY_EN = stringPreferencesKey("country_en")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val LAST_LOC_UPDATE = longPreferencesKey("last_loc_update")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val MADHHAB = stringPreferencesKey("madhhab")

        val FAJR_ENABLED = booleanPreferencesKey("fajr_enabled")
        val SUNRISE_ENABLED = booleanPreferencesKey("sunrise_enabled")
        val DHUHR_ENABLED = booleanPreferencesKey("dhuhr_enabled")
        val ASR_ENABLED = booleanPreferencesKey("asr_enabled")
        val MAGHRIB_ENABLED = booleanPreferencesKey("maghrib_enabled")
        val ISHA_ENABLED = booleanPreferencesKey("isha_enabled")

        val ADHAN_MODE = stringPreferencesKey("adhan_mode")
        val MUEZZIN_VOICE = stringPreferencesKey("muezzin_voice")
        val CUSTOM_AUDIO_URI = stringPreferencesKey("custom_audio_uri")
        val ADHAN_VOLUME = floatPreferencesKey("adhan_volume")
        val RESPECT_DND = booleanPreferencesKey("respect_dnd")

        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val QURAN_NIGHT_MODE = booleanPreferencesKey("quran_night_mode")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")

        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_PHRASE_IDX = intPreferencesKey("tasbih_phrase_idx")
        val TASBIH_LIFETIME = longPreferencesKey("tasbih_lifetime")
        val TASBIH_HAPTIC = booleanPreferencesKey("tasbih_haptic")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserSettings(
                language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.ARABIC,
                isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
                useGpsLocation = prefs[Keys.USE_GPS] ?: false,
                latitude = prefs[Keys.LATITUDE] ?: 34.8504,
                longitude = prefs[Keys.LONGITUDE] ?: 5.7281,
                cityNameAr = prefs[Keys.CITY_AR] ?: "بسكرة",
                cityNameEn = prefs[Keys.CITY_EN] ?: "Biskra",
                countryAr = prefs[Keys.COUNTRY_AR] ?: "الجزائر",
                countryEn = prefs[Keys.COUNTRY_EN] ?: "Algeria",
                timeZoneId = prefs[Keys.TIMEZONE_ID] ?: "Africa/Algiers",
                lastLocationUpdateMillis = prefs[Keys.LAST_LOC_UPDATE] ?: System.currentTimeMillis(),
                calculationMethod = CalculationMethod.entries.find { it.id == prefs[Keys.CALC_METHOD] }
                    ?: CalculationMethod.ALGERIA,
                madhhab = Madhhab.entries.find { it.id == prefs[Keys.MADHHAB] } ?: Madhhab.SHAFI,
                fajrEnabled = prefs[Keys.FAJR_ENABLED] ?: true,
                sunriseEnabled = prefs[Keys.SUNRISE_ENABLED] ?: false,
                dhuhrEnabled = prefs[Keys.DHUHR_ENABLED] ?: true,
                asrEnabled = prefs[Keys.ASR_ENABLED] ?: true,
                maghribEnabled = prefs[Keys.MAGHRIB_ENABLED] ?: true,
                ishaEnabled = prefs[Keys.ISHA_ENABLED] ?: true,
                adhanMode = AdhanMode.entries.find { it.id == prefs[Keys.ADHAN_MODE] } ?: AdhanMode.FULL,
                muezzinVoice = MuezzinVoice.entries.find { it.id == prefs[Keys.MUEZZIN_VOICE] }
                    ?: MuezzinVoice.GENTLE_CHIME,
                customAudioUri = prefs[Keys.CUSTOM_AUDIO_URI] ?: "",
                adhanVolume = prefs[Keys.ADHAN_VOLUME] ?: 0.85f,
                respectSilentAndDnd = prefs[Keys.RESPECT_DND] ?: true,
                quranFontSizeSp = prefs[Keys.QURAN_FONT_SIZE] ?: 24f,
                quranNightMode = prefs[Keys.QURAN_NIGHT_MODE] ?: true,
                lastReadSurah = prefs[Keys.LAST_READ_SURAH] ?: 1,
                lastReadAyah = prefs[Keys.LAST_READ_AYAH] ?: 1,
                tasbihCount = prefs[Keys.TASBIH_COUNT] ?: 0,
                tasbihTarget = prefs[Keys.TASBIH_TARGET] ?: 33,
                tasbihPhraseIndex = prefs[Keys.TASBIH_PHRASE_IDX] ?: 0,
                tasbihLifetimeTotal = prefs[Keys.TASBIH_LIFETIME] ?: 0L,
                tasbihHapticEnabled = prefs[Keys.TASBIH_HAPTIC] ?: true
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun setLocation(
        useGps: Boolean,
        latitude: Double,
        longitude: Double,
        cityAr: String,
        cityEn: String,
        countryAr: String,
        countryEn: String,
        timeZoneId: String
    ) {
        context.dataStore.edit {
            it[Keys.USE_GPS] = useGps
            it[Keys.LATITUDE] = latitude
            it[Keys.LONGITUDE] = longitude
            it[Keys.CITY_AR] = cityAr
            it[Keys.CITY_EN] = cityEn
            it[Keys.COUNTRY_AR] = countryAr
            it[Keys.COUNTRY_EN] = countryEn
            it[Keys.TIMEZONE_ID] = timeZoneId
            it[Keys.LAST_LOC_UPDATE] = System.currentTimeMillis()
        }
    }

    suspend fun setUseGps(useGps: Boolean) {
        context.dataStore.edit { it[Keys.USE_GPS] = useGps }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.dataStore.edit { it[Keys.CALC_METHOD] = method.id }
    }

    suspend fun setMadhhab(madhhab: Madhhab) {
        context.dataStore.edit { it[Keys.MADHHAB] = madhhab.id }
    }

    suspend fun setPrayerEnabled(prayerName: PrayerName, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            when (prayerName) {
                PrayerName.FAJR -> prefs[Keys.FAJR_ENABLED] = enabled
                PrayerName.SUNRISE -> prefs[Keys.SUNRISE_ENABLED] = enabled
                PrayerName.DHUHR -> prefs[Keys.DHUHR_ENABLED] = enabled
                PrayerName.ASR -> prefs[Keys.ASR_ENABLED] = enabled
                PrayerName.MAGHRIB -> prefs[Keys.MAGHRIB_ENABLED] = enabled
                PrayerName.ISHA -> prefs[Keys.ISHA_ENABLED] = enabled
            }
        }
    }

    suspend fun setAdhanMode(mode: AdhanMode) {
        context.dataStore.edit { it[Keys.ADHAN_MODE] = mode.id }
    }

    suspend fun setMuezzinVoice(voice: MuezzinVoice) {
        context.dataStore.edit { it[Keys.MUEZZIN_VOICE] = voice.id }
    }

    suspend fun setCustomAudioUri(uri: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_AUDIO_URI] = uri
            if (uri.isNotBlank()) it[Keys.MUEZZIN_VOICE] = MuezzinVoice.CUSTOM_AUDIO.id
        }
    }

    suspend fun setAdhanVolume(volume: Float) {
        context.dataStore.edit { it[Keys.ADHAN_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setRespectSilentAndDnd(respect: Boolean) {
        context.dataStore.edit { it[Keys.RESPECT_DND] = respect }
    }

    suspend fun setQuranFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.QURAN_FONT_SIZE] = sizeSp.coerceIn(16f, 40f) }
    }

    suspend fun setQuranNightMode(nightMode: Boolean) {
        context.dataStore.edit { it[Keys.QURAN_NIGHT_MODE] = nightMode }
    }

    suspend fun setLastReadPosition(surah: Int, ayah: Int) {
        context.dataStore.edit {
            it[Keys.LAST_READ_SURAH] = surah
            it[Keys.LAST_READ_AYAH] = ayah
        }
    }

    suspend fun incrementTasbih() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TASBIH_COUNT] ?: 0
            val target = prefs[Keys.TASBIH_TARGET] ?: 33
            val next = if (target > 0 && current + 1 >= target) 0 else current + 1
            prefs[Keys.TASBIH_COUNT] = next
            prefs[Keys.TASBIH_LIFETIME] = (prefs[Keys.TASBIH_LIFETIME] ?: 0L) + 1L
        }
    }

    suspend fun resetTasbihCount() {
        context.dataStore.edit { it[Keys.TASBIH_COUNT] = 0 }
    }

    suspend fun setTasbihTarget(target: Int) {
        context.dataStore.edit { it[Keys.TASBIH_TARGET] = target }
    }

    suspend fun setTasbihPhraseIndex(index: Int) {
        context.dataStore.edit { it[Keys.TASBIH_PHRASE_IDX] = index }
    }

    suspend fun setTasbihHaptic(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TASBIH_HAPTIC] = enabled }
    }
}
