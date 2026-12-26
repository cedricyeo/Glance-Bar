package com.ataglance.widget.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class CalendarEvent(
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val location: String?
)

sealed interface CalendarUiState {
    data object Off : CalendarUiState
    data object PermissionRequired : CalendarUiState
    data object Unavailable : CalendarUiState
    data class Ready(val events: List<CalendarEvent>) : CalendarUiState
}

object CalendarRepository {

    private const val LOOKAHEAD_MILLIS = 14L * 24 * 60 * 60 * 1000
    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun readState(
        context: Context,
        enabled: Boolean,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        showAllDay: Boolean = true,
        leadTime: EventLeadTime = EventLeadTime.STATIC,
        showAllEvents: Boolean = true
    ): CalendarUiState {
        if (!enabled) return CalendarUiState.Off
        if (!hasPermission(context)) return CalendarUiState.PermissionRequired
        return try {
            CalendarUiState.Ready(eventsToday(context, now, zone, showAllDay, leadTime, showAllEvents))
        } catch (e: SecurityException) {
            CalendarUiState.PermissionRequired
        } catch (e: Exception) {
            CalendarUiState.Unavailable
        }
    }

    /**
     * Returns today's events for the widget: all-day events first, then timed
     * events in start-time order. Recurring events appear through
     * CalendarContract.Instances.
     */
    fun eventsToday(
        context: Context,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        showAllDay: Boolean = true,
        leadTime: EventLeadTime = EventLeadTime.STATIC,
        showAllEvents: Boolean = true
    ): List<CalendarEvent> {
        // Pad both sides by one day: all-day events are stored as UTC midnights,
        // which can fall outside the local day window.
        val queryStart = (now - DAY_MILLIS).coerceAtLeast(0L)
        val endWindow = now + LOOKAHEAD_MILLIS + DAY_MILLIS
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, queryStart)
        ContentUris.appendId(uriBuilder, endWindow)

        val projection = arrayOf(
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION
        )

        val events = mutableListOf<CalendarEvent>()
        context.contentResolver.query(
            uriBuilder.build(),
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val title = cursor.getString(2)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Untitled event"
                events += CalendarEvent(
                    title = title,
                    begin = cursor.getLong(0),
                    end = cursor.getLong(1),
                    allDay = cursor.getInt(3) != 0,
                    location = cursor.getString(4)
                )
            }
        }
        return pickEvents(events, now, zone, showAllDay, leadTime, showAllEvents)
    }

    /**
     * Picks the events to show at [now].
     *
     * Events that ended at or before [now] are dropped, so at local 00:00 the
     * previous day's schedule is gone and the new day's schedule is shown.
     * All-day events for today come first when [showAllDay] is true. Timed
     * events for today follow in start-time order. A timed event that spans
     * midnight stays while it is still running. When [leadTime] has a limit,
     * a timed event only shows once it starts within that time before [now].
     * When [showAllEvents] is false, only the first event of that list stays.
     */
    fun pickEvents(
        events: List<CalendarEvent>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        showAllDay: Boolean = true,
        leadTime: EventLeadTime = EventLeadTime.STATIC,
        showAllEvents: Boolean = true
    ): List<CalendarEvent> {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val localized = events.map { localizeAllDay(it, zone) }.filter { it.end > now }
        val order = compareBy<CalendarEvent>({ it.begin }, { it.title })

        val allDay = if (!showAllDay) {
            emptyList()
        } else {
            localized
                .filter { it.allDay && it.begin <= now }
                .sortedWith(order)
        }

        val leadMillis = leadTime.minutes?.let { it * 60_000L }
        val timed = localized
            .filter { !it.allDay }
            .filter { event ->
                event.begin <= now ||
                    Instant.ofEpochMilli(event.begin).atZone(zone).toLocalDate() == today
            }
            .filter { event ->
                leadMillis == null || event.begin <= now || event.begin - now <= leadMillis
            }
            .sortedWith(order)

        val picked = allDay + timed
        return if (showAllEvents) picked else picked.take(1)
    }

    /**
     * Android stores all-day events as UTC midnights. Their span means the
     * same dates in local time, so the end is local midnight after the last
     * day. Without this, an all-day event stays on screen after local 00:00.
     */
    fun localizeAllDay(event: CalendarEvent, zone: ZoneId): CalendarEvent {
        if (!event.allDay) return event
        val startDate = Instant.ofEpochMilli(event.begin).atZone(ZoneOffset.UTC).toLocalDate()
        val rawEndDate = Instant.ofEpochMilli(event.end).atZone(ZoneOffset.UTC).toLocalDate()
        val endDate = if (rawEndDate > startDate) rawEndDate else startDate.plusDays(1)
        return event.copy(
            begin = startOfDay(startDate, zone),
            end = startOfDay(endDate, zone)
        )
    }

    private fun startOfDay(date: LocalDate, zone: ZoneId): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()
}
