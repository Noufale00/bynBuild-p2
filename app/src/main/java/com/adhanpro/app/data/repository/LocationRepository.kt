package com.adhanpro.app.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.adhanpro.app.domain.model.CityLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume

class LocationRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun loadOfflineCities(): List<CityLocation> {
        return try {
            val raw = context.assets.open("cities.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<CityLocation>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGpsLocation(): Result<CityLocation> = withContext(Dispatchers.IO) {
        try {
            val cts = CancellationTokenSource()
            val location = fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cts.token
            ).await() ?: fusedClient.lastLocation.await()
            ?: return@withContext Result.failure(IllegalStateException("GPS_UNAVAILABLE"))

            val (cityAr, countryAr) = reverseGeocode(location.latitude, location.longitude, Locale("ar"))
            val (cityEn, countryEn) = reverseGeocode(location.latitude, location.longitude, Locale.ENGLISH)

            val resolvedCityAr = cityAr.ifBlank { cityEn.ifBlank { String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude) } }
            val resolvedCityEn = cityEn.ifBlank { cityAr.ifBlank { String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude) } }

            Result.success(
                CityLocation(
                    nameAr = resolvedCityAr,
                    nameEn = resolvedCityEn,
                    countryAr = countryAr,
                    countryEn = countryEn,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timeZoneId = ZoneId.systemDefault().id
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
        locale: Locale
    ): Pair<String, String> {
        if (!Geocoder.isPresent()) return "" to ""
        return try {
            val geocoder = Geocoder(context, locale)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: ""
                        val country = addr?.countryName ?: ""
                        cont.resume(city to country)
                    }
                }
            } else {
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: ""
                val country = addr?.countryName ?: ""
                city to country
            }
        } catch (e: Exception) {
            "" to ""
        }
    }
}
