package com.adhanpro.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SurahMetadata(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val ayahCount: Int,
    val revelationType: String,
    val startJuz: Int
)

@Serializable
data class Ayah(
    val numberInQuran: Int,
    val numberInSurah: Int,
    val text: String,
    val juz: Int,
    val page: Int
)

@Serializable
data class SurahContent(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val ayahs: List<Ayah>
)

sealed class QuranDownloadState {
    data object NotDownloaded : QuranDownloadState()
    data class Downloading(val progressMessage: String) : QuranDownloadState()
    data class Downloaded(val surahCount: Int, val ayahCount: Int) : QuranDownloadState()
    data class Error(val message: String) : QuranDownloadState()
}
