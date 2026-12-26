package com.ataglance.widget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.SettingsStore
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object WidgetUpdateScheduler {

    const val ACTION_MINUTE_TICK = "com.ataglance.widget.action.MINUTE_TICK"

    private const val REQUEST_MINUTE_TICK = 4101
    private const val UNIQUE_PERIODIC_WEATHER = "at_a_glance_weather_periodic"
    private const val UNIQUE_NOW_WEATHER = "at_a_glance_weather_now"
    private const val UNIQUE_PERIODIC_FITNESS = "at_a_glance_fitness_periodic"
    private const val UNIQUE_NOW_FITNESS = "at_a_glance_fitness_now"
    private const val UNIQUE_PERIODIC_EXTRAS = "at_a_glance_extras_periodic"
    private const val UNIQUE_NOW_EXTRAS = "at_a_glance_extras_now"
    private const val EXTRAS_PERIODIC_MINUTES = 15L
    private const val EXTRAS_REFRESH_INTERVAL_MS = 2L * 60L * 1000L
    private const val PERIODIC_MINUTES = 30L
    private const val MIN_REFRESH_INTERVAL_MS = 15L * 60L * 1000L
    private const val FITNESS_PERIODIC_MINUTES = 15L
    private const val STEPS_REFRESH_INTERVAL_MS = 2L * 60L * 1000L

    /**
     * The launcher cannot update every minute by itself, so schedule the next
     * minute boundary. RTC (not RTC_WAKEUP) avoids waking a sleeping device.
     */
    fun scheduleNextMinute(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val nextMinute = now - (now % 60_000L) + 60_000L + 300L
        alarmManager.setWindow(AlarmManager.RTC, nextMinute, 10_000L, minuteTickIntent(context))
    }

    fun cancelMinuteTick(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = minuteTickIntent(context)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun schedulePeriodicWeather(context: Context) {
        val work = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(PERIODIC_MINUTES, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WEATHER,
            ExistingPeriodicWorkPolicy.UPDATE,
            work
        )
    }

    fun refreshWeatherIfStale(context: Context, force: Boolean = false) {
        val store = SettingsStore(context)
        val settings = store.load()
        if (!settings.isOn(Feature.WEATHER)) return

        val weather = store.loadWeather()
        val now = System.currentTimeMillis()
        if (!force) {
            val lastActivity = maxOf(weather.updatedAt, weather.lastAttemptAt)
            if (now - lastActivity < MIN_REFRESH_INTERVAL_MS) return
        }

        val request = OneTimeWorkRequestBuilder<WeatherRefreshWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_NOW_WEATHER,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelWeatherWork(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_WEATHER)
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NOW_WEATHER)
    }

    // Step count does not need the network, so the fitness worker has no
    // network constraint. The minute tick only queues a read when the cache
    // is a couple of minutes old, so steps stay close to live.
    fun schedulePeriodicFitness(context: Context) {
        val work = PeriodicWorkRequestBuilder<FitnessRefreshWorker>(
            FITNESS_PERIODIC_MINUTES,
            TimeUnit.MINUTES
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_FITNESS,
            ExistingPeriodicWorkPolicy.UPDATE,
            work
        )
    }

    fun refreshFitnessIfStale(context: Context, force: Boolean = false) {
        val store = SettingsStore(context)
        val settings = store.load()
        if (!settings.isOn(Feature.FITNESS)) return

        val cached = store.loadSteps()
        val now = System.currentTimeMillis()
        val today = FitnessRepository.startOfDay(now, ZoneId.systemDefault())
        if (!force) {
            // A new day always needs a read, because yesterday's steps reset.
            if (cached.dayStart == today) {
                val lastActivity = maxOf(cached.updatedAt, cached.lastAttemptAt)
                if (now - lastActivity < STEPS_REFRESH_INTERVAL_MS) return
            }
        }

        val request = OneTimeWorkRequestBuilder<FitnessRefreshWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_NOW_FITNESS,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelFitnessWork(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_FITNESS)
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NOW_FITNESS)
    }

    // Connected Bluetooth devices and the commute route time share one
    // refresh worker. The minute tick only queues it when the last try is old.
    fun schedulePeriodicExtras(context: Context) {
        val work = PeriodicWorkRequestBuilder<ExtrasRefreshWorker>(
            EXTRAS_PERIODIC_MINUTES,
            TimeUnit.MINUTES
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_EXTRAS,
            ExistingPeriodicWorkPolicy.UPDATE,
            work
        )
    }

    fun refreshExtrasIfStale(context: Context, force: Boolean = false) {
        val store = SettingsStore(context)
        val settings = store.load()
        val needed = settings.isOn(Feature.CONNECTED_DEVICES) ||
            settings.isOn(Feature.COMMUTE) || settings.isOn(Feature.HOME_WORK)
        if (!needed) return
        if (!force && System.currentTimeMillis() - store.loadExtrasLastAttempt() < EXTRAS_REFRESH_INTERVAL_MS) {
            return
        }
        val request = OneTimeWorkRequestBuilder<ExtrasRefreshWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_NOW_EXTRAS,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelExtrasWork(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_EXTRAS)
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NOW_EXTRAS)
    }

    private fun minuteTickIntent(context: Context): PendingIntent {
        val intent = Intent(context, AtAGlanceWidgetProvider::class.java).setAction(ACTION_MINUTE_TICK)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_MINUTE_TICK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
