package com.snoozecontrol.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.snoozecontrol.api.KtorWeatherApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

data class WeatherInfo(
    val temperatureCelsius: Int,
    val conditionText: String,
    val isSuccess: Boolean = true,
)

object WeatherRepository {

    const val CACHE_TTL_MILLIS = 60 * 60 * 1000L // 1 hour TTL
    private const val RECENT_LOCATION_MAX_AGE_MS = 15 * 60 * 1000L
    private const val LOCATION_SHIFT_THRESHOLD_DEGREES = 0.1 // ~11 km

    private const val PREFS_NAME = "weather_cache_prefs"
    private const val KEY_TEMP = "cached_temp"
    private const val KEY_CONDITION = "cached_condition"
    private const val KEY_TIMESTAMP = "cached_timestamp"
    private const val KEY_IS_DEFAULT_LOC = "cached_is_default_loc"
    private const val KEY_WEATHER_LAT = "cached_weather_lat"
    private const val KEY_WEATHER_LON = "cached_weather_lon"
    private const val KEY_LAST_LAT = "last_real_lat"
    private const val KEY_LAST_LON = "last_real_lon"

    private data class CachedWeatherData(
        val weatherInfo: WeatherInfo,
        val timestamp: Long,
        val latitude: Double?,
        val longitude: Double?,
        val isDefaultLocation: Boolean = false
    )

    private data class Coordinates(
        val latitude: Double,
        val longitude: Double
    )

    @Volatile
    private var memoryCache: CachedWeatherData? = null

    private fun getCachedWeather(context: Context): CachedWeatherData? {
        memoryCache?.let { cached ->
            if (cached.isDefaultLocation) {
                memoryCache = null
            } else {
                return cached
            }
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_TIMESTAMP)) return null

        val isDefaultLoc = prefs.getBoolean(KEY_IS_DEFAULT_LOC, true)
        if (isDefaultLoc) {
            // Purge any legacy fallback-location cache so fake default temperatures (e.g. NYC 3°C) never linger
            prefs.edit {
                remove(KEY_TEMP)
                remove(KEY_CONDITION)
                remove(KEY_TIMESTAMP)
                remove(KEY_IS_DEFAULT_LOC)
                remove(KEY_WEATHER_LAT)
                remove(KEY_WEATHER_LON)
            }
            return null
        }

        val timestamp = prefs.getLong(KEY_TIMESTAMP, 0L)
        val temp = prefs.getInt(KEY_TEMP, 0)
        val condition = prefs.getString(KEY_CONDITION, null) ?: return null
        val lat = if (prefs.contains(KEY_WEATHER_LAT)) {
            java.lang.Double.longBitsToDouble(prefs.getLong(KEY_WEATHER_LAT, 0L))
        } else {
            null
        }
        val lon = if (prefs.contains(KEY_WEATHER_LON)) {
            java.lang.Double.longBitsToDouble(prefs.getLong(KEY_WEATHER_LON, 0L))
        } else {
            null
        }

        val cached = CachedWeatherData(
            weatherInfo = WeatherInfo(
                temperatureCelsius = temp,
                conditionText = condition,
                isSuccess = true
            ),
            timestamp = timestamp,
            latitude = lat,
            longitude = lon,
            isDefaultLocation = false
        )
        memoryCache = cached
        return cached
    }

    private fun saveCachedWeather(
        context: Context,
        weatherInfo: WeatherInfo,
        timestamp: Long,
        latitude: Double,
        longitude: Double
    ) {
        val cached = CachedWeatherData(
            weatherInfo = weatherInfo,
            timestamp = timestamp,
            latitude = latitude,
            longitude = longitude,
            isDefaultLocation = false
        )
        memoryCache = cached

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putInt(KEY_TEMP, weatherInfo.temperatureCelsius)
            putString(KEY_CONDITION, weatherInfo.conditionText)
            putLong(KEY_TIMESTAMP, timestamp)
            putBoolean(KEY_IS_DEFAULT_LOC, false)
            putLong(KEY_WEATHER_LAT, java.lang.Double.doubleToRawLongBits(latitude))
            putLong(KEY_WEATHER_LON, java.lang.Double.doubleToRawLongBits(longitude))
        }
    }

    private fun saveLastRealCoordinates(context: Context, location: Location) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putLong(KEY_LAST_LAT, java.lang.Double.doubleToRawLongBits(location.latitude))
            putLong(KEY_LAST_LON, java.lang.Double.doubleToRawLongBits(location.longitude))
        }
    }

    private fun getSavedRealCoordinates(context: Context): Coordinates? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LAST_LAT) || !prefs.contains(KEY_LAST_LON)) return null
        val lat = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LAST_LAT, 0L))
        val lon = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LAST_LON, 0L))
        if (lat == 0.0 && lon == 0.0) return null
        return Coordinates(lat, lon)
    }

    fun clearCache(context: Context) {
        memoryCache = null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { clear() }
    }

    private fun hasFineOrCoarseLocationPermission(context: Context): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    private suspend fun <T> Task<T>.awaitOrNull(): T? =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result ->
                if (continuation.isActive) {
                    continuation.resume(result)
                }
            }.addOnFailureListener {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }.addOnCanceledListener {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
        }

    @SuppressLint("MissingPermission")
    private fun getSystemLastKnownLocation(context: Context): Location? {
        return try {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers
                .mapNotNull { provider ->
                    runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { it.time }
        } catch (t: Throwable) {
            Log.w("WeatherService", "Unable to query LocationManager last known location", t)
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestDeviceLocation(context: Context): Location? {
        if (!hasFineOrCoarseLocationPermission(context)) {
            Log.w("WeatherService", "Location permission is not granted.")
            return null
        }

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        val now = System.currentTimeMillis()

        // 1. Check OS last known locations immediately (instant, works in background too)
        val fusedLast = withTimeoutOrNull(1500L) {
            runCatching { fusedLocationClient.lastLocation.awaitOrNull() }.getOrNull()
        }
        val systemLast = getSystemLastKnownLocation(context)
        val bestCachedFix = listOfNotNull(fusedLast, systemLast).maxByOrNull { it.time }

        if (bestCachedFix != null && (now - bestCachedFix.time) <= RECENT_LOCATION_MAX_AGE_MS) {
            return bestCachedFix
        }

        // 2. Request a fresh balanced fix (foreground/active GPS or network)
        val cancellationTokenSource = CancellationTokenSource()
        val liveFix = withTimeoutOrNull(7000L) {
            try {
                suspendCancellableCoroutine<Location?> { continuation ->
                    continuation.invokeOnCancellation {
                        cancellationTokenSource.cancel()
                    }
                    fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        cancellationTokenSource.token
                    ).addOnSuccessListener { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }.addOnFailureListener { exception ->
                        Log.w("WeatherService", "getCurrentLocation failed", exception)
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w("WeatherService", "Exception requesting current location", t)
                null
            }
        }

        return liveFix ?: bestCachedFix
    }

    @SuppressLint("MissingPermission")
    private suspend fun getQuickLastKnownCoordinates(context: Context): Coordinates? {
        if (!hasFineOrCoarseLocationPermission(context)) return null
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        val fusedLast = withTimeoutOrNull(800L) {
            runCatching { fusedLocationClient.lastLocation.awaitOrNull() }.getOrNull()
        }
        val systemLast = getSystemLastKnownLocation(context)
        val best = listOfNotNull(fusedLast, systemLast).maxByOrNull { it.time } ?: return null
        saveLastRealCoordinates(context, best)
        return Coordinates(best.latitude, best.longitude)
    }

    private suspend fun resolveCoordinates(context: Context): Coordinates? {
        val liveOrLastLocation = getBestDeviceLocation(context)
        if (liveOrLastLocation != null) {
            saveLastRealCoordinates(context, liveOrLastLocation)
            return Coordinates(liveOrLastLocation.latitude, liveOrLastLocation.longitude)
        }

        // Background widget refreshes cannot always start active location tracking without
        // ACCESS_BACKGROUND_LOCATION, so reuse the last real device coordinates if available.
        return if (hasFineOrCoarseLocationPermission(context)) {
            getSavedRealCoordinates(context)
        } else {
            null
        }
    }

    suspend fun fetchCurrentWeather(
        context: Context,
        forceRefresh: Boolean = false
    ): WeatherInfo = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val hasLocationPermission = hasFineOrCoarseLocationPermission(context)
        val cachedData = getCachedWeather(context)

        if (!forceRefresh && cachedData != null) {
            val isCacheFresh = (now - cachedData.timestamp) < CACHE_TTL_MILLIS
            if (isCacheFresh) {
                val quickCoords = getQuickLastKnownCoordinates(context)
                val locationShifted = if (
                    quickCoords != null &&
                    cachedData.latitude != null &&
                    cachedData.longitude != null
                ) {
                    abs(quickCoords.latitude - cachedData.latitude) > LOCATION_SHIFT_THRESHOLD_DEGREES ||
                            abs(quickCoords.longitude - cachedData.longitude) > LOCATION_SHIFT_THRESHOLD_DEGREES
                } else {
                    false
                }

                if (!locationShifted) {
                    return@withContext cachedData.weatherInfo
                }
            }
        }

        val resolvedCoords = resolveCoordinates(context)

        if (resolvedCoords != null) {
            try {
                val dto = KtorWeatherApiClient.fetchWeather(
                    resolvedCoords.latitude,
                    resolvedCoords.longitude
                )
                if (dto?.current != null) {
                    val temp = dto.current.temperature2m.roundToInt()
                    val condition = mapWeatherCodeToText(dto.current.weatherCode)
                    val freshInfo = WeatherInfo(
                        temperatureCelsius = temp,
                        conditionText = condition,
                        isSuccess = true
                    )
                    saveCachedWeather(
                        context = context,
                        weatherInfo = freshInfo,
                        timestamp = now,
                        latitude = resolvedCoords.latitude,
                        longitude = resolvedCoords.longitude
                    )
                    return@withContext freshInfo
                }
            } catch (t: Throwable) {
                Log.e("WeatherService", "Weather API fetch failed", t)
            }
        } else {
            Log.w("WeatherService", "No device location available; skipping weather API call.")
        }

        // Return stale real-location weather only if we actually have a real cached location
        if (cachedData != null && !cachedData.isDefaultLocation) {
            return@withContext cachedData.weatherInfo
        }

        WeatherInfo(
            temperatureCelsius = 0,
            conditionText = if (!hasLocationPermission) "Enable location" else "Location unavailable",
            isSuccess = false
        )
    }

    internal fun mapWeatherCodeToText(code: Int): String {
        return when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55, 56, 57 -> "Drizzle"
            61, 63, 65, 66, 67 -> "Rainy"
            71, 73, 75, 77 -> "Snowy"
            80, 81, 82 -> "Showers"
            85, 86 -> "Snow Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Clear"
        }
    }
}
