package com.ataglance.widget.widget

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.SettingsStore
import com.ataglance.widget.data.WeatherApi

class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        val settings = store.load()
        if (!settings.isOn(Feature.WEATHER)) return Result.success()

        store.markWeatherAttempt(System.currentTimeMillis())
        return try {
            val result = WeatherApi.fetch(
                latitude = settings.latitude,
                longitude = settings.longitude,
                unit = settings.weatherUnit,
                includeAlerts = settings.isOn(Feature.ALERTS)
            )
            store.saveWeather(result)
            WidgetRenderer.updateAllWidgets(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Weather refresh failed; cached weather is kept", e)
            // Keep cached weather. The periodic worker will try again.
            Result.success()
        }
    }

    companion object {
        private const val TAG = "AtAGlanceWeather"
    }
}
