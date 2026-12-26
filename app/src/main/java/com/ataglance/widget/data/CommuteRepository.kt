package com.ataglance.widget.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * Drive time from the current location to work (before noon) or home (from
 * noon). The route comes from the public OSRM demo server; no API key.
 */
object CommuteRepository {

    private const val USER_AGENT = "AtAGlanceWidget/1.0 (Android)"
    private const val ROUTE_URL = "https://router.project-osrm.org/route/v1/driving"

    fun homeWorkText(minutes: Int, toWork: Boolean): String =
        if (toWork) "Home to work · $minutes min" else "Work to home · $minutes min"

    fun commuteText(minutes: Int): String = "Commute · $minutes min by car"

    suspend fun refresh(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val store = SettingsStore(context)
        val settings = store.load()
        if (!settings.isOn(Feature.COMMUTE) && !settings.isOn(Feature.HOME_WORK)) return false
        if (settings.homeLabel.isBlank() || settings.workLabel.isBlank()) return false
        val location = LocationHelper.lastKnownLocation(context) ?: return false
        val hour = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
        val toWork = hour < 12
        val targetLat = if (toWork) settings.workLatitude else settings.homeLatitude
        val targetLon = if (toWork) settings.workLongitude else settings.homeLongitude
        val minutes = routeMinutes(location.latitude, location.longitude, targetLat, targetLon)
            ?: return false
        val changed = store.loadCommuteMinutes() != minutes || store.loadCommuteToWork() != toWork
        store.saveCommute(minutes, toWork, now)
        return changed
    }

    suspend fun routeMinutes(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val coords = String.format(
                Locale.US,
                "%.5f,%.5f;%.5f,%.5f",
                fromLon, fromLat, toLon, toLat
            )
            val url = "$ROUTE_URL/$coords?overview=false"
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) error("HTTP $code")
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(body)
                val seconds = root.optJSONArray("routes")
                    ?.optJSONObject(0)
                    ?.optDouble("duration", Double.NaN)
                    ?: Double.NaN
                if (seconds.isNaN()) null else Math.round(seconds / 60.0).toInt().coerceAtLeast(1)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
