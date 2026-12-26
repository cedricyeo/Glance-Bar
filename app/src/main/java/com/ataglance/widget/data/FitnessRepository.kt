package com.ataglance.widget.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * Reads today's step count from Health Connect.
 *
 * Health Connect is the on-device health store shared by Google Health
 * Connect, Samsung Health (syncs steps to Health Connect since 6.22.5), and
 * other fitness apps. Strava has no public daily-step API, so the Strava
 * choice also reads Health Connect and counts any steps a sync app copies
 * there.
 */
object FitnessRepository {

    /** The single Health Connect permission this app needs. */
    fun readStepsPermission(): String = HealthPermission.getReadPermission(StepsRecord::class)

    fun isHealthConnectAvailable(context: Context): Boolean =
        runCatching {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)

    suspend fun hasPermission(context: Context): Boolean = runCatching {
        val client = HealthConnectClient.getOrCreate(context)
        client.permissionController.getGrantedPermissions()
            .contains(HealthPermission.getReadPermission(StepsRecord::class))
    }.getOrDefault(false)

    /** Sum of the step records between local midnight and [now]. */
    suspend fun readTodaySteps(context: Context, now: Long): Int? = runCatching {
        val zone = ZoneId.systemDefault()
        val client = HealthConnectClient.getOrCreate(context)
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(
                    Instant.ofEpochMilli(startOfDay(now, zone)),
                    Instant.ofEpochMilli(now)
                )
            )
        )
        response.records.sumOf { it.count }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }.getOrNull()

    /**
     * Reads today's steps when Fitness is on and permission is granted, then
     * saves the result for the widget. Returns true when new steps were saved.
     */
    suspend fun refresh(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val store = SettingsStore(context)
        val settings = store.load()
        if (!settings.isOn(Feature.FITNESS)) return false
        store.markStepsAttempt(now)
        if (!isHealthConnectAvailable(context)) return false
        if (!hasPermission(context)) return false
        val steps = readTodaySteps(context, now) ?: return false
        store.saveSteps(
            CachedSteps(
                steps = steps,
                dayStart = startOfDay(now, ZoneId.systemDefault()),
                source = settings.fitnessSource.key,
                updatedAt = now,
                lastAttemptAt = now
            )
        )
        return true
    }

    /** Takes back this app's Health Connect access. The only scope is steps. */
    suspend fun revokePermission(context: Context) {
        runCatching {
            HealthConnectClient.getOrCreate(context).permissionController.revokeAllPermissions()
        }
    }

    /** Today's cached steps, or null when the cache is from an earlier day. */
    fun cachedSteps(
        store: SettingsStore,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Int? {
        val cached = store.loadSteps()
        return cached.steps?.takeIf { cached.dayStart == startOfDay(now, zone) }
    }

    /** Row text for the widget. Steps reset at local midnight. */
    fun widgetText(cached: CachedSteps, now: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        when {
            cached.steps != null && cached.dayStart == startOfDay(now, zone) -> stepsLabel(cached.steps)
            cached.steps != null -> "Updating steps…"
            else -> "Connect fitness in settings"
        }

    fun stepsLabel(steps: Int): String = "${formatSteps(steps)} steps today"

    fun formatSteps(steps: Int): String = String.format(Locale.US, "%,d", steps.coerceAtLeast(0))

    /** Local midnight for the day that contains [now]. */
    fun startOfDay(now: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()
}
