package com.ataglance.widget.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class GeocodeResult(
    val name: String,
    val region: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    val label: String
        get() = listOfNotNull(
            name,
            region?.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) },
            country?.takeIf { it.isNotBlank() }
        ).joinToString(", ")
}

data class WeatherFetchResult(
    val temperature: Int?,
    val weatherCode: Int?,
    val isDay: Boolean,
    val alert: String?,
    val fetchedAt: Long
)

/**
 * Weather from Open-Meteo (no API key).
 * United States alerts from the National Weather Service. Other regions return no alerts.
 */
object WeatherApi {

    private const val USER_AGENT = "AtAGlanceWidget/1.0 (Android)"
    private const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
    private const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
    private const val ALERTS_URL = "https://api.weather.gov/alerts/active"

    suspend fun fetch(
        latitude: Double,
        longitude: Double,
        unit: TemperatureUnit,
        includeAlerts: Boolean
    ): WeatherFetchResult = withContext(Dispatchers.IO) {
        val url = "$FORECAST_URL?latitude=$latitude&longitude=$longitude" +
            "&current=temperature_2m,weather_code,is_day" +
            "&temperature_unit=${unit.apiValue}&timezone=auto"
        val root = getJson(url, USER_AGENT)
        val current = root.optJSONObject("current") ?: error("Missing current weather")

        val temperature = current.optDouble("temperature_2m", Double.NaN)
            .takeUnless { it.isNaN() }
            ?.let { Math.round(it).toInt() }
        val weatherCode = current.optInt("weather_code", -1).takeIf { it >= 0 }
        val isDay = current.optInt("is_day", 1) == 1
        val alert = if (includeAlerts) {
            runCatching { fetchUsAlert(latitude, longitude) }.getOrNull()
        } else {
            null
        }

        WeatherFetchResult(
            temperature = temperature,
            weatherCode = weatherCode,
            isDay = isDay,
            alert = alert,
            fetchedAt = System.currentTimeMillis()
        )
    }

    suspend fun geocode(query: String): GeocodeResult? = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@withContext null

        val url = "$GEOCODING_URL?name=${URLEncoder.encode(cleaned, "UTF-8")}" +
            "&count=1&language=en&format=json"
        val root = getJson(url, USER_AGENT)
        val first = root.optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
        val name = first.optString("name", "").trim()
        val latitude = first.optDouble("latitude", Double.NaN)
        val longitude = first.optDouble("longitude", Double.NaN)
        if (name.isEmpty() || latitude.isNaN() || longitude.isNaN()) return@withContext null

        GeocodeResult(
            name = name,
            region = first.optString("admin1", "").takeIf { it.isNotBlank() },
            country = first.optString("country", "").takeIf { it.isNotBlank() },
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun fetchUsAlert(latitude: Double, longitude: Double): String? {
        val point = String.format(Locale.US, "%.4f,%.4f", latitude, longitude)
        val root = getJson("$ALERTS_URL?point=$point", "$USER_AGENT (alerts)")
        val features = root.optJSONArray("features") ?: return null
        if (features.length() == 0) return null

        var bestEvent: String? = null
        var bestRank = -1
        for (i in 0 until minOf(features.length(), 10)) {
            val props = features.optJSONObject(i)?.optJSONObject("properties") ?: continue
            val event = props.optString("event", "").trim()
            if (event.isEmpty()) continue
            val rank = when (props.optString("severity", "").lowercase(Locale.US)) {
                "extreme" -> 4
                "severe" -> 3
                "moderate" -> 2
                "minor" -> 1
                else -> 0
            }
            if (rank > bestRank) {
                bestRank = rank
                bestEvent = event.take(64)
            }
        }
        return bestEvent
    }

    private fun getJson(url: String, userAgent: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", userAgent)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code for $url")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
