package com.ataglance.widget.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class DatePattern(val pattern: String) {
    FULL("EEEE, MMMM d"),
    MEDIUM("EEEE, MMM d"),
    SHORT("EEE, MMM d")
}

object WidgetTextFormat {

    fun date(
        epochMillis: Long,
        pattern: DatePattern,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = DateTimeFormatter.ofPattern(pattern.pattern, locale)
        .format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    fun clock(epochMillis: Long, zone: ZoneId, locale: Locale): String =
        DateTimeFormatter.ofPattern("h:mm a", locale)
            .format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    fun clock24(epochMillis: Long, zone: ZoneId, locale: Locale): String =
        DateTimeFormatter.ofPattern("HH:mm", locale)
            .format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    fun formatBedtime(minutes: Int, locale: Locale = Locale.getDefault()): String {
        val normalized = Math.floorMod(minutes, 1440)
        val hour24 = normalized / 60
        val minute = normalized % 60
        val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
        val suffix = if (hour24 < 12) "AM" else "PM"
        return String.format(locale, "%d:%02d %s", hour12, minute, suffix)
    }

    fun relativeTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp <= 0L) return "Not updated yet"
        val minutes = ((now - timestamp).coerceAtLeast(0L)) / 60_000L
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "$minutes min ago"
            minutes < 1440 -> "${minutes / 60} hr ago"
            else -> "${minutes / 1440} d ago"
        }
    }
}

object EventTextFormat {

    fun title(event: CalendarEvent, sensitiveContent: Boolean): String =
        if (sensitiveContent) event.title else "Busy"

    fun detailTime(
        event: CalendarEvent,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        if (event.allDay) return "All day"

        val start = Instant.ofEpochMilli(event.begin).atZone(zone)
        val end = Instant.ofEpochMilli(event.end).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        val dayPrefix = when {
            event.begin <= now -> ""
            start.toLocalDate() == today -> ""
            start.toLocalDate() == today.plusDays(1) -> "Tomorrow, "
            else -> DateTimeFormatter.ofPattern("EEE, ", locale).format(start)
        }
        return dayPrefix + timeRange(start, end, event.begin <= now, locale)
    }

    fun inline(
        event: CalendarEvent,
        now: Long,
        sensitiveContent: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        // Put the time label first, then the title, like the event rows.
        val label = when {
            event.allDay -> "All day"
            event.begin <= now -> "Now"
            else -> {
                val start = Instant.ofEpochMilli(event.begin).atZone(zone)
                val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                val dayPrefix = when (start.toLocalDate()) {
                    today -> ""
                    today.plusDays(1) -> "Tomorrow "
                    else -> DateTimeFormatter.ofPattern("EEE ", locale).format(start)
                }
                dayPrefix + WidgetTextFormat.clock(event.begin, zone, locale)
            }
        }
        return "$label ${title(event, sensitiveContent)}"
    }

    /**
     * Compact-mode event line: one event after another, separated by a
     * bullet. The caller adds the leading bullet after the time.
     */
    fun inlineLine(
        events: List<CalendarEvent>,
        now: Long,
        sensitiveContent: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = events.joinToString(" \u2022 ") { inline(it, now, sensitiveContent, zone, locale) }

    fun leaveBy(
        event: CalendarEvent,
        now: Long,
        bufferMinutes: Int,
        sensitiveContent: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String? {
        if (event.allDay || event.begin <= now) return null
        val leaveAt = event.begin - bufferMinutes.coerceAtLeast(0) * 60_000L
        if (leaveAt - now > 12 * 60 * 60 * 1000L) return null

        val label = title(event, sensitiveContent)
        return if (leaveAt <= now) {
            "Leave now for $label"
        } else {
            "Leave by ${WidgetTextFormat.clock(leaveAt, zone, locale)} for $label"
        }
    }

    fun bedtime(
        enabled: Boolean,
        bedtimeMinutes: Int,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String? {
        if (!enabled) return null
        val local = Instant.ofEpochMilli(now).atZone(zone)
        val nowMinutes = local.hour * 60 + local.minute
        val bedtime = Math.floorMod(bedtimeMinutes, 1440)
        val untilBedtime = Math.floorMod(bedtime - nowMinutes, 1440)
        val evening = local.hour >= 17 || local.hour < 3
        if (!evening || untilBedtime > 6 * 60) return null
        return "Bedtime at ${WidgetTextFormat.formatBedtime(bedtime, locale)}"
    }

    private fun timeRange(
        start: java.time.ZonedDateTime,
        end: java.time.ZonedDateTime,
        ongoing: Boolean,
        locale: Locale
    ): String {
        val full = DateTimeFormatter.ofPattern("h:mm a", locale)
        val hourOnly = DateTimeFormatter.ofPattern("h:mm", locale)
        val laterDay = DateTimeFormatter.ofPattern("EEE h:mm a", locale).format(end)
        val sameDay = start.toLocalDate() == end.toLocalDate()

        if (ongoing) {
            return if (sameDay) "Now – ${full.format(end)}" else "Now – $laterDay"
        }
        return if (sameDay) {
            val startText = if (start.hour / 12 == end.hour / 12) hourOnly.format(start) else full.format(start)
            "$startText – ${full.format(end)}"
        } else {
            "${full.format(start)} – $laterDay"
        }
    }
}
