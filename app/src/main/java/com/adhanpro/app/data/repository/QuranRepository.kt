package com.adhanpro.app.data.repository

import android.content.Context
import com.adhanpro.app.domain.model.Ayah
import com.adhanpro.app.domain.model.QuranDownloadState
import com.adhanpro.app.domain.model.SurahContent
import com.adhanpro.app.domain.model.SurahMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Authentic Quran repository using Tanzil Uthmani edition served by AlQuran Cloud API
 * (https://api.alquran.cloud/v1/quran/quran-uthmani) with local verification (114 surahs, 6236 ayahs)
 * and persistent offline caching in app internal storage.
 */
class QuranRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val fullCacheFile: File
        get() = File(context.filesDir, "quran_uthmani_full_v1.json")

    private fun surahCacheFile(surahNumber: Int): File {
        val dir = File(context.filesDir, "surahs_cache").apply { mkdirs() }
        return File(dir, "surah_$surahNumber.json")
    }

    fun loadSurahMetadata(): List<SurahMetadata> {
        return try {
            val raw = context.assets.open("surahs_metadata.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<SurahMetadata>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getOfflineDownloadState(): QuranDownloadState {
        return if (fullCacheFile.exists() && fullCacheFile.length() > 100_000) {
            QuranDownloadState.Downloaded(114, 6236)
        } else {
            QuranDownloadState.NotDownloaded
        }
    }

    suspend fun getSurahContent(surahNumber: Int): Result<SurahContent> = withContext(Dispatchers.IO) {
        try {
            // 1. Check full offline cache first
            if (fullCacheFile.exists()) {
                val cachedList = json.decodeFromString<List<SurahContent>>(fullCacheFile.readText())
                val found = cachedList.find { it.number == surahNumber }
                if (found != null) return@withContext Result.success(found)
            }

            // 2. Check per-surah cache
            val perSurahFile = surahCacheFile(surahNumber)
            if (perSurahFile.exists()) {
                val cached = json.decodeFromString<SurahContent>(perSurahFile.readText())
                return@withContext Result.success(cached)
            }

            // 3. Fetch authentic Uthmani text from AlQuran Cloud API
            val request = Request.Builder()
                .url("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
            }

            val body = response.body?.string()
                ?: return@withContext Result.failure(IllegalStateException("Empty response"))

            val parsed = json.decodeFromString<ApiSingleSurahResponse>(body)
            if (parsed.code != 200) {
                return@withContext Result.failure(IllegalStateException("API error ${parsed.code}"))
            }

            val content = SurahContent(
                number = parsed.data.number,
                arabicName = parsed.data.name,
                englishName = parsed.data.englishName,
                ayahs = parsed.data.ayahs.map {
                    Ayah(
                        numberInQuran = it.number,
                        numberInSurah = it.numberInSurah,
                        text = it.text,
                        juz = it.juz,
                        page = it.page
                    )
                }
            )

            // Verify ayah count matches metadata
            val expectedCount = loadSurahMetadata().find { it.number == surahNumber }?.ayahCount
            if (expectedCount != null && content.ayahs.size != expectedCount) {
                return@withContext Result.failure(IllegalStateException("Integrity check failed"))
            }

            perSurahFile.writeText(json.encodeToString(content))
            Result.success(content)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadFullQuranOffline(): Result<QuranDownloadState.Downloaded> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.alquran.cloud/v1/quran/quran-uthmani")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
            }

            val body = response.body?.string()
                ?: return@withContext Result.failure(IllegalStateException("Empty response"))

            val parsed = json.decodeFromString<ApiFullQuranResponse>(body)
            val surahs = parsed.data.surahs.map { s ->
                SurahContent(
                    number = s.number,
                    arabicName = s.name,
                    englishName = s.englishName,
                    ayahs = s.ayahs.map { a ->
                        Ayah(
                            numberInQuran = a.number,
                            numberInSurah = a.numberInSurah,
                            text = a.text,
                            juz = a.juz,
                            page = a.page
                        )
                    }
                )
            }

            val totalAyahs = surahs.sumOf { it.ayahs.size }
            if (surahs.size != 114 || totalAyahs != 6236) {
                return@withContext Result.failure(
                    IllegalStateException("Verification failed: ${surahs.size} surahs, $totalAyahs ayahs")
                )
            }

            fullCacheFile.writeText(json.encodeToString(surahs))
            Result.success(QuranDownloadState.Downloaded(114, 6236))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Serializable
    private data class ApiSingleSurahResponse(val code: Int, val data: ApiSurahDto)

    @Serializable
    private data class ApiFullQuranResponse(val code: Int, val data: ApiQuranDataDto)

    @Serializable
    private data class ApiQuranDataDto(val surahs: List<ApiSurahDto>)

    @Serializable
    private data class ApiSurahDto(
        val number: Int,
        val name: String,
        val englishName: String,
        val ayahs: List<ApiAyahDto>
    )

    @Serializable
    private data class ApiAyahDto(
        val number: Int,
        val numberInSurah: Int,
        val text: String,
        val juz: Int,
        val page: Int
    )
}
