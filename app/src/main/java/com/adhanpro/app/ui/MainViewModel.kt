package com.adhanpro.app.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adhanpro.app.adhan.AdhanAlarmScheduler
import com.adhanpro.app.adhan.AdhanPlaybackService
import com.adhanpro.app.data.preferences.SettingsRepository
import com.adhanpro.app.data.repository.AdhkarRepository
import com.adhanpro.app.data.repository.LocationRepository
import com.adhanpro.app.data.repository.QuranRepository
import com.adhanpro.app.domain.model.*
import com.adhanpro.app.domain.prayer.HijriDateHelper
import com.adhanpro.app.domain.prayer.PrayerTimeCalculator
import com.adhanpro.app.domain.prayer.QiblaCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HomeUiState(
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val prayerItems: List<PrayerTimeItem> = emptyList(),
    val nextPrayer: PrayerTimeItem? = null,
    val countdownText: String = "00:00:00",
    val lastUpdatedText: String = "",
    val isRefreshingLocation: Boolean = false,
    val locationError: String? = null
)

data class QuranReaderUiState(
    val isLoading: Boolean = false,
    val surahContent: SurahContent? = null,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val locationRepo = LocationRepository(application)
    private val quranRepo = QuranRepository(application)
    private val adhkarRepo = AdhkarRepository(application)

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    private val _ticker = MutableStateFlow(System.currentTimeMillis())
    private val _isRefreshingLocation = MutableStateFlow(false)
    private val _locationError = MutableStateFlow<String?>(null)

    val homeState: StateFlow<HomeUiState> = combine(
        settings,
        _ticker,
        _isRefreshingLocation,
        _locationError
    ) { s, nowMillis, refreshing, locErr ->
        buildHomeState(s, nowMillis, refreshing, locErr)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    val offlineCities: List<CityLocation> = locationRepo.loadOfflineCities()
    val allSurahs: List<SurahMetadata> = quranRepo.loadSurahMetadata()
    val adhkarCategories: List<AdhkarCategory> = adhkarRepo.loadAdhkarCategories()

    private val _quranDownloadState = MutableStateFlow<QuranDownloadState>(quranRepo.getOfflineDownloadState())
    val quranDownloadState: StateFlow<QuranDownloadState> = _quranDownloadState.asStateFlow()

    private val _quranReaderState = MutableStateFlow(QuranReaderUiState())
    val quranReaderState: StateFlow<QuranReaderUiState> = _quranReaderState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                _ticker.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
        viewModelScope.launch {
            settings.collectLatest { current ->
                AdhanAlarmScheduler.scheduleAllUpcoming(getApplication(), current)
            }
        }
    }

    private fun buildHomeState(
        s: UserSettings,
        nowMillis: Long,
        refreshing: Boolean,
        locErr: String?
    ): HomeUiState {
        val zoneId = runCatching { ZoneId.of(s.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val today = now.toLocalDate()
        val isArabic = s.language.isArabic

        val todayTimes = PrayerTimeCalculator.calculate(
            today, s.latitude, s.longitude, zoneId, s.calculationMethod, s.madhhab
        )
        val ordered = todayTimes.asOrderedList()

        // Find next upcoming prayer today
        var nextIndex = ordered.indexOfFirst { it.second.isAfter(now) }
        val nextPrayerDateTime: LocalDateTime
        val nextPrayerName: PrayerName

        if (nextIndex >= 0) {
            nextPrayerName = ordered[nextIndex].first
            nextPrayerDateTime = ordered[nextIndex].second
        } else {
            val tomorrowTimes = PrayerTimeCalculator.calculate(
                today.plusDays(1), s.latitude, s.longitude, zoneId, s.calculationMethod, s.madhhab
            )
            nextPrayerName = PrayerName.FAJR
            nextPrayerDateTime = tomorrowTimes.fajr
        }

        val items = ordered.mapIndexed { idx, (name, dt) ->
            val diffSeconds = Duration.between(dt, now).seconds
            val status = when {
                diffSeconds in 0..120 -> PrayerStatus.NOW
                dt.isBefore(now) -> PrayerStatus.PASSED
                else -> PrayerStatus.UPCOMING
            }
            PrayerTimeItem(
                name = name,
                dateTime = dt,
                status = status,
                isNext = (idx == nextIndex),
                adhanEnabled = s.isPrayerEnabled(name)
            )
        }

        val nextItem = items.find { it.isNext } ?: PrayerTimeItem(
            name = nextPrayerName,
            dateTime = nextPrayerDateTime,
            status = PrayerStatus.UPCOMING,
            isNext = true,
            adhanEnabled = s.isPrayerEnabled(nextPrayerName)
        )

        val remainingSec = Duration.between(now, nextPrayerDateTime).seconds.coerceAtLeast(0L)
        val hrs = remainingSec / 3600
        val mins = (remainingSec % 3600) / 60
        val secs = remainingSec % 60
        val countdown = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)

        val updateTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(s.lastLocationUpdateMillis),
            zoneId
        ).format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

        return HomeUiState(
            hijriDate = HijriDateHelper.formatHijriDate(today, isArabic),
            gregorianDate = HijriDateHelper.formatGregorianDate(today, isArabic),
            prayerItems = items,
            nextPrayer = nextItem,
            countdownText = countdown,
            lastUpdatedText = updateTime,
            isRefreshingLocation = refreshing,
            locationError = locErr
        )
    }

    fun getQiblaBearing(): Double {
        val s = settings.value
        return QiblaCalculator.calculateQiblaBearing(s.latitude, s.longitude)
    }

    fun getDistanceToMakkahKm(): Double {
        val s = settings.value
        return QiblaCalculator.calculateDistanceKm(s.latitude, s.longitude)
    }

    fun refreshGpsLocation() {
        viewModelScope.launch {
            _isRefreshingLocation.value = true
            _locationError.value = null
            val res = locationRepo.fetchCurrentGpsLocation()
            res.onSuccess { city ->
                settingsRepo.setLocation(
                    useGps = true,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    cityAr = city.nameAr,
                    cityEn = city.nameEn,
                    countryAr = city.countryAr,
                    countryEn = city.countryEn,
                    timeZoneId = city.timeZoneId
                )
            }.onFailure { err ->
                _locationError.value = err.message ?: "GPS Error"
            }
            _isRefreshingLocation.value = false
        }
    }

    fun selectManualCity(city: CityLocation) {
        viewModelScope.launch {
            _locationError.value = null
            settingsRepo.setLocation(
                useGps = false,
                latitude = city.latitude,
                longitude = city.longitude,
                cityAr = city.nameAr,
                cityEn = city.nameEn,
                countryAr = city.countryAr,
                countryEn = city.countryEn,
                timeZoneId = city.timeZoneId
            )
        }
    }

    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepo.setLanguage(lang) }
    fun setDarkTheme(dark: Boolean) = viewModelScope.launch { settingsRepo.setDarkTheme(dark) }
    fun setCalculationMethod(method: CalculationMethod) = viewModelScope.launch { settingsRepo.setCalculationMethod(method) }
    fun setMadhhab(madhhab: Madhhab) = viewModelScope.launch { settingsRepo.setMadhhab(madhhab) }
    fun togglePrayerEnabled(prayer: PrayerName, enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setPrayerEnabled(prayer, enabled)
    }
    fun setAdhanMode(mode: AdhanMode) = viewModelScope.launch { settingsRepo.setAdhanMode(mode) }
    fun setMuezzinVoice(voice: MuezzinVoice) = viewModelScope.launch { settingsRepo.setMuezzinVoice(voice) }
    fun setCustomAudioUri(uri: String) = viewModelScope.launch { settingsRepo.setCustomAudioUri(uri) }
    fun setAdhanVolume(vol: Float) = viewModelScope.launch { settingsRepo.setAdhanVolume(vol) }
    fun setRespectSilentAndDnd(respect: Boolean) = viewModelScope.launch { settingsRepo.setRespectSilentAndDnd(respect) }

    fun setQuranFontSize(size: Float) = viewModelScope.launch { settingsRepo.setQuranFontSize(size) }
    fun setQuranNightMode(night: Boolean) = viewModelScope.launch { settingsRepo.setQuranNightMode(night) }
    fun saveLastReadPosition(surah: Int, ayah: Int) = viewModelScope.launch {
        settingsRepo.setLastReadPosition(surah, ayah)
    }

    fun loadSurah(surahNumber: Int) {
        viewModelScope.launch {
            _quranReaderState.value = QuranReaderUiState(isLoading = true)
            val result = quranRepo.getSurahContent(surahNumber)
            result.onSuccess { content ->
                _quranReaderState.value = QuranReaderUiState(isLoading = false, surahContent = content)
                settingsRepo.setLastReadPosition(surahNumber, 1)
            }.onFailure { e ->
                _quranReaderState.value = QuranReaderUiState(isLoading = false, error = e.message)
            }
        }
    }

    fun downloadFullQuran() {
        viewModelScope.launch {
            _quranDownloadState.value = QuranDownloadState.Downloading("Downloading 114 Surahs...")
            val result = quranRepo.downloadFullQuranOffline()
            result.onSuccess { state ->
                _quranDownloadState.value = state
            }.onFailure { e ->
                _quranDownloadState.value = QuranDownloadState.Error(e.message ?: "Download failed")
            }
        }
    }

    fun incrementTasbih() = viewModelScope.launch { settingsRepo.incrementTasbih() }
    fun resetTasbih() = viewModelScope.launch { settingsRepo.resetTasbihCount() }
    fun setTasbihTarget(target: Int) = viewModelScope.launch { settingsRepo.setTasbihTarget(target) }
    fun setTasbihPhraseIndex(index: Int) = viewModelScope.launch { settingsRepo.setTasbihPhraseIndex(index) }
    fun setTasbihHaptic(enabled: Boolean) = viewModelScope.launch { settingsRepo.setTasbihHaptic(enabled) }

    fun testAdhanPlayback() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_START_ADHAN
            putExtra(AdhanAlarmScheduler.EXTRA_PRAYER_KEY, PrayerName.FAJR.key)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
    }

    fun stopAdhanPlayback() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_STOP_ADHAN
        }
        ctx.startService(intent)
    }
}
