package com.ataglance.widget

import com.ataglance.widget.data.CalendarEvent
import com.ataglance.widget.data.CalendarRepository
import com.ataglance.widget.data.DatePattern
import com.ataglance.widget.data.EventLeadTime
import com.ataglance.widget.data.CachedSteps
import com.ataglance.widget.data.EventTextFormat
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.TimerText
import com.ataglance.widget.data.WeatherCodes
import com.ataglance.widget.data.WeatherIcon
import com.ataglance.widget.data.WidgetMode
import com.ataglance.widget.data.WidgetTextFormat
import com.ataglance.widget.widget.WidgetLayouts
import com.ataglance.widget.widget.WidgetWidthClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.util.Locale

class WidgetLogicTest {

    private val zone = ZoneId.of("UTC")
    private val locale = Locale.US
    private val now = at(2026, 10, 14, 9, 30)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        java.time.ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)
            .toInstant().toEpochMilli()

    private fun event(
        title: String = "Design review",
        startHour: Int = 14,
        startMinute: Int = 0,
        endHour: Int = 15,
        endMinute: Int = 0,
        startDayOffset: Long = 0,
        allDay: Boolean = false
    ): CalendarEvent {
        val begin = at(2026, 10, 14, startHour, startMinute) + startDayOffset * 86_400_000L
        val end = at(2026, 10, 14, endHour, endMinute) + startDayOffset * 86_400_000L
        return CalendarEvent(title, begin, end, allDay, null)
    }

    @Test
    fun dateAndClockUseRequestedPattern() {
        assertEquals("Wednesday, October 14", WidgetTextFormat.date(now, DatePattern.FULL, zone, locale))
        assertEquals("Wednesday, Oct 14", WidgetTextFormat.date(now, DatePattern.MEDIUM, zone, locale))
        assertEquals("Wed, Oct 14", WidgetTextFormat.date(now, DatePattern.SHORT, zone, locale))
        assertEquals("9:30 AM", WidgetTextFormat.clock(now, zone, locale))
    }

    @Test
    fun layoutAdaptsFromTwoByOneToFiveByTwo() {
        val smallest = WidgetLayouts.forSize(156, 88)
        assertTrue(smallest.compact)
        assertEquals(WidgetWidthClass.NARROW, smallest.widthClass)
        assertEquals(DatePattern.SHORT, smallest.datePattern)
        assertEquals(0.68f, smallest.typeScale, 0.01f)
        assertEquals(13.6f, smallest.dateSp, 0.01f)
        assertEquals(12f, smallest.weatherTempSp, 0.01f)
        assertEquals(15, smallest.weatherIconDp)
        assertEquals(10, smallest.horizontalPaddingDp)

        // Some launchers make a 2-cell widget only 130dp wide.
        val twoCellWide = WidgetLayouts.forSize(130, 57)
        assertEquals(WidgetWidthClass.NARROW, twoCellWide.widthClass)
        assertEquals(13.6f, twoCellWide.dateSp, 0.01f)

        val threeByOne = WidgetLayouts.forSize(228, 88)
        assertTrue(threeByOne.compact)
        assertEquals(WidgetWidthClass.MEDIUM, threeByOne.widthClass)
        assertEquals(DatePattern.FULL, threeByOne.datePattern)
        assertEquals(14.6f, threeByOne.dateSp, 0.01f)

        // The 4x2 reference keeps the tuned sizes.
        val fourByTwo = WidgetLayouts.forSize(300, 156)
        assertFalse(fourByTwo.compact)
        assertEquals(WidgetWidthClass.WIDE, fourByTwo.widthClass)
        assertEquals(DatePattern.FULL, fourByTwo.datePattern)
        assertEquals(1.0f, fourByTwo.typeScale, 0.01f)
        assertEquals(20f, fourByTwo.dateSp, 0.01f)
        assertEquals(16f, fourByTwo.weatherTempSp, 0.01f)
        assertEquals(14f, fourByTwo.eventTitleSp, 0.01f)
        assertEquals(20, fourByTwo.weatherIconDp)
        assertEquals(14, fourByTwo.horizontalPaddingDp)

        // 5x2 grows to the maximum scale.
        val fiveByTwo = WidgetLayouts.forSize(450, 200)
        assertFalse(fiveByTwo.compact)
        assertEquals(WidgetWidthClass.WIDE, fiveByTwo.widthClass)
        assertEquals(1.25f, fiveByTwo.typeScale, 0.01f)
        assertEquals(25f, fiveByTwo.dateSp, 0.01f)
        assertEquals(20f, fiveByTwo.weatherTempSp, 0.01f)
        assertEquals(17.5f, fiveByTwo.eventTitleSp, 0.01f)
        assertEquals(25, fiveByTwo.weatherIconDp)
        assertEquals(18, fiveByTwo.horizontalPaddingDp)
    }

    @Test
    fun manualTextSizeScalesTextAndIcons() {
        val normal = WidgetLayouts.forSize(300, 156)
        val smaller = WidgetLayouts.forSize(300, 156, fontSizePercent = 80)
        val larger = WidgetLayouts.forSize(300, 156, fontSizePercent = 140)

        assertEquals(20f, normal.dateSp, 0.01f)
        assertEquals(16f, smaller.dateSp, 0.01f)
        assertEquals(28f, larger.dateSp, 0.01f)
        assertEquals(12.8f, smaller.weatherTempSp, 0.01f)
        assertEquals(22.4f, larger.weatherTempSp, 0.01f)
        assertEquals(19.6f, larger.eventTitleSp, 0.01f)
        assertEquals(28, larger.weatherIconDp)
        assertEquals(16, smaller.weatherIconDp)

        // Notification row icons are fixed, so the text indent never changes.
        assertEquals(15, WidgetLayouts.NOTIFICATION_ICON_DP)
        assertEquals(6, WidgetLayouts.NOTIFICATION_GAP_DP)

        // Padding stays tuned to the widget size.
        assertEquals(normal.horizontalPaddingDp, larger.horizontalPaddingDp)
        assertEquals(normal.verticalPaddingDp, larger.verticalPaddingDp)

        // The setting combines with the widget size scale.
        val smallWidget = WidgetLayouts.forSize(130, 57, fontSizePercent = 120)
        assertEquals(16.3f, smallWidget.dateSp, 0.01f)

        // Out-of-range values are clamped.
        val tooLarge = WidgetLayouts.forSize(300, 156, fontSizePercent = 999)
        assertEquals(larger.dateSp, tooLarge.dateSp, 0.01f)
        val tooSmall = WidgetLayouts.forSize(300, 156, fontSizePercent = 1)
        assertEquals(smaller.dateSp, tooSmall.dateSp, 0.01f)
    }

    @Test
    fun widgetPaddingSettingControlsSideInset() {
        // Default 14 dp keeps the tuned padding for each widget size.
        val normal = WidgetLayouts.forSize(300, 156)
        assertEquals(14, normal.horizontalPaddingDp)
        assertEquals(8, normal.verticalPaddingDp)

        // 0 dp removes the side inset so content can use the full width.
        val edgeToEdge = WidgetLayouts.forSize(300, 156, widgetPaddingDp = 0)
        assertEquals(0, edgeToEdge.horizontalPaddingDp)
        val smallEdgeToEdge = WidgetLayouts.forSize(130, 57, widgetPaddingDp = 0)
        assertEquals(0, smallEdgeToEdge.horizontalPaddingDp)

        // Larger values still follow the widget size scale.
        val wide = WidgetLayouts.forSize(300, 156, widgetPaddingDp = 24)
        assertEquals(24, wide.horizontalPaddingDp)
        val narrow = WidgetLayouts.forSize(130, 57, widgetPaddingDp = 24)
        assertEquals(16, narrow.horizontalPaddingDp)

        // The setting is independent from text size.
        val bigText = WidgetLayouts.forSize(300, 156, fontSizePercent = 140, widgetPaddingDp = 6)
        assertEquals(6, bigText.horizontalPaddingDp)
        assertEquals(normal.verticalPaddingDp, bigText.verticalPaddingDp)

        // Out-of-range values are clamped.
        assertEquals(30, WidgetLayouts.forSize(450, 200, widgetPaddingDp = 999).horizontalPaddingDp)
        assertEquals(0, WidgetLayouts.forSize(300, 156, widgetPaddingDp = -10).horizontalPaddingDp)
    }

    @Test
    fun minimalModeUsesShortDateLikeReference() {
        // Minimal mode keeps the short date at every size, like the photo.
        val minimal = WidgetLayouts.forSize(300, 156, minimal = true)
        assertTrue(minimal.minimal)
        assertEquals(DatePattern.SHORT, minimal.datePattern)
        assertEquals(
            "Fri, Jan 26",
            WidgetTextFormat.date(at(2024, 1, 26, 9, 0), minimal.datePattern, zone, locale)
        )
        assertEquals(DatePattern.SHORT, WidgetLayouts.forSize(228, 88, minimal = true).datePattern)

        // Full mode stays the default and keeps the long date on wider widgets.
        val full = WidgetLayouts.forSize(300, 156)
        assertFalse(full.minimal)
        assertEquals(DatePattern.FULL, full.datePattern)

        // Minimal mode does not change type sizes.
        assertEquals(full.dateSp, minimal.dateSp, 0.01f)
        assertEquals(full.weatherTempSp, minimal.weatherTempSp, 0.01f)

        // The stored mode key falls back to Full.
        assertEquals(WidgetMode.FULL, WidgetMode.fromKey(null))
        assertEquals(WidgetMode.FULL, WidgetMode.fromKey("unknown"))
        assertEquals(WidgetMode.MINIMAL, WidgetMode.fromKey("minimal"))
    }

    @Test
    fun fontGrowsWithWidgetSize() {
        val twoByOne = WidgetLayouts.forSize(130, 57)
        val threeByOne = WidgetLayouts.forSize(228, 88)
        val fourByOne = WidgetLayouts.forSize(300, 88)
        val fiveByOne = WidgetLayouts.forSize(450, 88)
        assertTrue(threeByOne.dateSp > twoByOne.dateSp)
        assertTrue(fourByOne.dateSp > threeByOne.dateSp)
        assertTrue(fiveByOne.dateSp > fourByOne.dateSp)

        val twoByTwo = WidgetLayouts.forSize(130, 150)
        val threeByTwo = WidgetLayouts.forSize(228, 150)
        val fourByTwo = WidgetLayouts.forSize(300, 156)
        val fiveByTwo = WidgetLayouts.forSize(450, 200)
        assertTrue(threeByTwo.dateSp > twoByTwo.dateSp)
        assertTrue(fourByTwo.dateSp > threeByTwo.dateSp)
        assertTrue(fiveByTwo.dateSp > fourByTwo.dateSp)

        // At the same width, more height gives slightly larger type.
        val shorter = WidgetLayouts.forSize(300, 100)
        val taller = WidgetLayouts.forSize(300, 200)
        assertTrue(taller.typeScale > shorter.typeScale)
        assertTrue(taller.dateSp > shorter.dateSp)

        // Every text style scales with the widget, not just the date.
        assertTrue(fiveByTwo.weatherTempSp > fourByTwo.weatherTempSp)
        assertTrue(fiveByTwo.timeSp > fourByTwo.timeSp)
        assertTrue(fiveByTwo.eventTitleSp > fourByTwo.eventTitleSp)
        assertTrue(fiveByTwo.contextSp > fourByTwo.contextSp)
        assertTrue(fiveByTwo.weatherIconDp > fourByTwo.weatherIconDp)
        assertTrue(fourByTwo.timeSp > threeByTwo.timeSp)
    }

    @Test
    fun shortWidgetsShowEventsInlineBesideTime() {
        // A 1-row-high widget can report about 110dp on a launcher. It uses
        // the inline layout so the event text does not shrink below the time.
        assertTrue(WidgetLayouts.forSize(300, 110).compact)
        assertTrue(WidgetLayouts.forSize(450, 115).compact)
        assertTrue(WidgetLayouts.forSize(300, 120, fontSizePercent = 140).compact)
        assertTrue(WidgetLayouts.forSize(156, 88, fontSizePercent = 80).compact)

        // The 4x2 reference and other 2-row sizes keep the stacked event list,
        // also at the largest text size.
        assertFalse(WidgetLayouts.forSize(300, 156).compact)
        assertFalse(WidgetLayouts.forSize(300, 156, fontSizePercent = 140).compact)
        assertFalse(WidgetLayouts.forSize(300, 130).compact)
        assertFalse(WidgetLayouts.forSize(228, 150).compact)
        assertFalse(WidgetLayouts.forSize(450, 200).compact)

        // Larger text makes the height needed for the stacked layout grow.
        assertTrue(WidgetLayouts.forSize(300, 120).eventTitleSp < 15f)
        assertFalse(WidgetLayouts.forSize(300, 120).compact)
        assertTrue(WidgetLayouts.forSize(300, 120, fontSizePercent = 140).compact)
    }

    @Test
    fun weatherCodesMapToMinimalIcons() {
        assertEquals(WeatherIcon.CLEAR_DAY, WeatherCodes.condition(0, isDay = true).icon)
        assertEquals(WeatherIcon.CLEAR_NIGHT, WeatherCodes.condition(0, isDay = false).icon)
        assertEquals(WeatherIcon.PARTLY_CLOUDY_DAY, WeatherCodes.condition(2, isDay = true).icon)
        assertEquals(WeatherIcon.PARTLY_CLOUDY_NIGHT, WeatherCodes.condition(2, isDay = false).icon)
        assertEquals(WeatherIcon.FOG, WeatherCodes.condition(45, isDay = true).icon)
        assertEquals(WeatherIcon.DRIZZLE, WeatherCodes.condition(53, isDay = true).icon)
        assertEquals(WeatherIcon.RAIN, WeatherCodes.condition(63, isDay = true).icon)
        assertEquals(WeatherIcon.SNOW, WeatherCodes.condition(75, isDay = true).icon)
        assertEquals(WeatherIcon.THUNDER, WeatherCodes.condition(95, isDay = true).icon)
        assertEquals(WeatherIcon.UNKNOWN, WeatherCodes.condition(null, isDay = true).icon)
    }

    @Test
    fun eventTimeAndInlineText() {
        val upcoming = event()
        assertEquals("2:00 – 3:00 PM", EventTextFormat.detailTime(upcoming, now, zone, locale))
        assertEquals("2:00 PM Design review", EventTextFormat.inline(upcoming, now, true, zone, locale))
        assertEquals("2:00 PM Busy", EventTextFormat.inline(upcoming, now, false, zone, locale))
        assertEquals("Busy", EventTextFormat.title(upcoming, sensitiveContent = false))

        // The compact line separates the events with a bullet.
        val allDay = event(allDay = true)
        assertEquals(
            "All day Design review \u2022 2:00 PM Design review",
            EventTextFormat.inlineLine(listOf(allDay, upcoming), now, true, zone, locale)
        )
    }

    @Test
    fun ongoingAndAllDayEvents() {
        val ongoing = event(startHour = 9, startMinute = 0, endHour = 10, endMinute = 15)
        assertEquals("Now – 10:15 AM", EventTextFormat.detailTime(ongoing, now, zone, locale))
        assertEquals("Now Design review", EventTextFormat.inline(ongoing, now, true, zone, locale))

        val allDay = event(allDay = true)
        assertEquals("All day", EventTextFormat.detailTime(allDay, now, zone, locale))
        assertEquals("All day Design review", EventTextFormat.inline(allDay, now, true, zone, locale))
    }

    @Test
    fun tomorrowAndCrossNoonFormatting() {
        val tomorrow = event(startDayOffset = 1)
        assertEquals("Tomorrow, 2:00 – 3:00 PM", EventTextFormat.detailTime(tomorrow, now, zone, locale))
        assertEquals("Tomorrow 2:00 PM Design review", EventTextFormat.inline(tomorrow, now, true, zone, locale))

        val crossNoon = event(startHour = 11, startMinute = 30, endHour = 12, endMinute = 30)
        assertEquals("11:30 AM – 12:30 PM", EventTextFormat.detailTime(crossNoon, now, zone, locale))
    }

    @Test
    fun leaveByUsesBufferAndWindow() {
        val upcoming = event()
        assertEquals(
            "Leave by 1:40 PM for Design review",
            EventTextFormat.leaveBy(upcoming, now, 20, true, zone, locale)
        )
        assertEquals(
            "Leave by 1:40 PM for Busy",
            EventTextFormat.leaveBy(upcoming, now, 20, false, zone, locale)
        )
        assertNull(EventTextFormat.leaveBy(event(startDayOffset = 1), now, 20, true, zone, locale))
        assertNull(EventTextFormat.leaveBy(event(allDay = true), now, 20, true, zone, locale))

        val soon = event(startHour = 9, startMinute = 50)
        assertEquals("Leave now for Design review", EventTextFormat.leaveBy(soon, now, 30, true, zone, locale))
    }

    @Test
    fun bedtimeShowsOnlyInTheEveningWindow() {
        val evening = at(2026, 10, 14, 18, 30)
        assertEquals(
            "Bedtime at 10:30 PM",
            EventTextFormat.bedtime(true, 22 * 60 + 30, evening, zone, locale)
        )
        assertNull(EventTextFormat.bedtime(false, 22 * 60 + 30, evening, zone, locale))
        assertNull(EventTextFormat.bedtime(true, 22 * 60 + 30, at(2026, 10, 14, 14, 0), zone, locale))
        assertNull(EventTextFormat.bedtime(true, 22 * 60 + 30, at(2026, 10, 14, 23, 0), zone, locale))
    }

    @Test
    fun calendarSwitchesToNextDayAtMidnight() {
        // Oct 14 2026 is a Wednesday. Monday/Tuesday names follow the dates.
        val lateEvent = CalendarEvent(
            "Evening sync",
            at(2026, 10, 14, 23, 0),
            at(2026, 10, 15, 0, 0),
            false,
            null
        )
        val nextDayEvent = CalendarEvent(
            "Standup",
            at(2026, 10, 15, 9, 0),
            at(2026, 10, 15, 10, 0),
            false,
            null
        )
        val events = listOf(lateEvent, nextDayEvent)

        // One minute before midnight the late event is still the next event.
        assertEquals(
            "Evening sync",
            CalendarRepository.pickEvents(events, at(2026, 10, 14, 23, 59), zone).firstOrNull()?.title
        )

        // At 00:00 the old day ends and the new day's first event is picked.
        val midnight = at(2026, 10, 15, 0, 0)
        val picked = CalendarRepository.pickEvents(events, midnight, zone).firstOrNull()
        assertEquals("Standup", picked?.title)
        assertEquals("9:00 – 10:00 AM", EventTextFormat.detailTime(picked!!, midnight, zone, locale))
        assertEquals("9:00 AM Standup", EventTextFormat.inline(picked, midnight, true, zone, locale))

        // A timed event that spans midnight stays while it is still running.
        val spanning = CalendarEvent(
            "Late call",
            at(2026, 10, 14, 23, 0),
            at(2026, 10, 15, 1, 0),
            false,
            null
        )
        assertEquals(
            "Late call",
            CalendarRepository.pickEvents(listOf(spanning, lateEvent, nextDayEvent), at(2026, 10, 15, 0, 30), zone).firstOrNull()?.title
        )
        assertEquals(
            "Standup",
            CalendarRepository.pickEvents(listOf(spanning, lateEvent, nextDayEvent), at(2026, 10, 15, 1, 0), zone).firstOrNull()?.title
        )
    }

    @Test
    fun allDayEventsEndAtLocalMidnight() {
        // Android stores an all-day event as UTC midnights. In UTC+8,
        // 2026-10-14T00:00Z..2026-10-15T00:00Z is 08:00 local on both days,
        // so it must still be treated as the local day Oct 14 only.
        val singapore = ZoneId.of("Asia/Singapore")
        fun sgMillis(day: Int, hour: Int, minute: Int): Long =
            java.time.ZonedDateTime.of(2026, 10, day, hour, minute, 0, 0, singapore)
                .toInstant().toEpochMilli()

        val mondayAllDay = CalendarEvent(
            "Holiday",
            at(2026, 10, 14, 0, 0),
            at(2026, 10, 15, 0, 0),
            true,
            null
        )
        val tuesdayAllDay = CalendarEvent(
            "Team offsite",
            at(2026, 10, 15, 0, 0),
            at(2026, 10, 16, 0, 0),
            true,
            null
        )

        // During local Oct 14 the all-day event is shown.
        assertEquals(
            "Holiday",
            CalendarRepository.pickEvents(listOf(mondayAllDay), sgMillis(14, 12, 0), singapore).firstOrNull()?.title
        )

        // At local 00:00 on Oct 15 it is gone, even though the raw UTC end
        // is not until 08:00 local. The new day's all-day event takes over.
        assertEquals(
            "Team offsite",
            CalendarRepository.pickEvents(listOf(mondayAllDay, tuesdayAllDay), sgMillis(15, 0, 0), singapore).firstOrNull()?.title
        )
        assertTrue(
            CalendarRepository.pickEvents(listOf(mondayAllDay), sgMillis(15, 0, 1), singapore).isEmpty()
        )

        // In UTC-8 the raw UTC start falls before local midnight. The
        // localized event still starts on its own local date.
        val losAngeles = ZoneId.of("America/Los_Angeles")
        val localized = CalendarRepository.localizeAllDay(mondayAllDay, losAngeles)
        assertEquals(
            java.time.ZonedDateTime.of(2026, 10, 14, 0, 0, 0, 0, losAngeles).toInstant().toEpochMilli(),
            localized.begin
        )
        assertEquals(
            java.time.ZonedDateTime.of(2026, 10, 15, 0, 0, 0, 0, losAngeles).toInstant().toEpochMilli(),
            localized.end
        )
    }

    @Test
    fun allEventsTodayShowAllDayFirstThenTimedInOrder() {
        val allDayToday = event(title = "Team offsite", allDay = true)
        val allDayTomorrow = CalendarEvent(
            "Holiday",
            at(2026, 10, 15, 0, 0),
            at(2026, 10, 16, 0, 0),
            true,
            null
        )
        val ended = event(title = "Ended", startHour = 8, startMinute = 0, endHour = 9, endMinute = 0)
        val morning = event(title = "Standup", startHour = 10, startMinute = 0, endHour = 10, endMinute = 15)
        val afternoon = event(title = "Design review", startHour = 14, startMinute = 0, endHour = 15, endMinute = 0)
        val evening = event(title = "Gym", startHour = 18, startMinute = 0, endHour = 19, endMinute = 0)
        val tomorrow = event(title = "Tomorrow", startHour = 9, startMinute = 0, endHour = 10, endMinute = 0, startDayOffset = 1)

        // Input order is mixed on purpose. All-day events come first, then
        // today's timed events by start time. Ended and tomorrow events drop.
        val picked = CalendarRepository.pickEvents(
            listOf(evening, tomorrow, afternoon, allDayTomorrow, morning, ended, allDayToday),
            now,
            zone
        )
        assertEquals(
            listOf("Team offsite", "Standup", "Design review", "Gym"),
            picked.map { it.title }
        )
        assertEquals("All day", EventTextFormat.detailTime(picked.first(), now, zone, locale))
    }

    @Test
    fun allDaySettingAndLeadTimeControlWhichEventsShow() {
        val allDay = event(title = "Team offsite", allDay = true)
        val ongoing = event(title = "Call", startHour = 9, startMinute = 0, endHour = 9, endMinute = 45)
        val in10 = event(title = "Design review", startHour = 9, startMinute = 40, endHour = 10, endMinute = 40)
        val in25 = event(title = "Standup", startHour = 9, startMinute = 55, endHour = 10, endMinute = 25)
        val in45 = event(title = "Lunch", startHour = 10, startMinute = 15, endHour = 11, endMinute = 0)
        val in90 = event(title = "Gym", startHour = 11, startMinute = 0, endHour = 12, endMinute = 0)
        val all = listOf(in90, allDay, in45, ongoing, in25, in10)

        // Static shows all of today's events. All-day comes first, then timed
        // events in start order, including an event that is already running.
        assertEquals(
            listOf("Team offsite", "Call", "Design review", "Standup", "Lunch", "Gym"),
            CalendarRepository.pickEvents(all, now, zone, showAllDay = true, leadTime = EventLeadTime.STATIC)
                .map { it.title }
        )

        // Turning all-day events off hides only the all-day event.
        assertEquals(
            listOf("Call", "Design review", "Standup", "Lunch", "Gym"),
            CalendarRepository.pickEvents(all, now, zone, showAllDay = false, leadTime = EventLeadTime.STATIC)
                .map { it.title }
        )

        // The lead time hides timed events that start later. A running event
        // stays visible, and all-day events follow the all-day setting.
        assertEquals(
            listOf("Team offsite", "Call", "Design review"),
            CalendarRepository.pickEvents(all, now, zone, leadTime = EventLeadTime.FIFTEEN_MINUTES)
                .map { it.title }
        )
        assertEquals(
            listOf("Team offsite", "Call", "Design review", "Standup"),
            CalendarRepository.pickEvents(all, now, zone, leadTime = EventLeadTime.THIRTY_MINUTES)
                .map { it.title }
        )
        assertEquals(
            listOf("Team offsite", "Call", "Design review", "Standup", "Lunch"),
            CalendarRepository.pickEvents(all, now, zone, leadTime = EventLeadTime.ONE_HOUR)
                .map { it.title }
        )
        assertEquals(
            listOf("Call", "Design review"),
            CalendarRepository.pickEvents(
                all,
                now,
                zone,
                showAllDay = false,
                leadTime = EventLeadTime.FIFTEEN_MINUTES
            ).map { it.title }
        )

        // Stored keys fall back to Static, and each option knows its minutes.
        assertEquals(EventLeadTime.STATIC, EventLeadTime.fromKey(null))
        assertEquals(EventLeadTime.STATIC, EventLeadTime.fromKey("unknown"))
        assertEquals(EventLeadTime.ONE_HOUR, EventLeadTime.fromKey("1h"))
        assertNull(EventLeadTime.STATIC.minutes)
        assertEquals(60, EventLeadTime.ONE_HOUR.minutes)
        assertEquals(30, EventLeadTime.THIRTY_MINUTES.minutes)
        assertEquals(15, EventLeadTime.FIFTEEN_MINUTES.minutes)
    }

    @Test
    fun showAllEventsOffLeavesOnlyTheFirstEvent() {
        val allDay = event(title = "Team offsite", allDay = true)
        val in10 = event(title = "Design review", startHour = 9, startMinute = 40, endHour = 10, endMinute = 40)
        val in25 = event(title = "Standup", startHour = 9, startMinute = 55, endHour = 10, endMinute = 25)
        val all = listOf(in25, allDay, in10)

        // The default lists every event that the other settings return.
        assertEquals(
            listOf("Team offsite", "Design review", "Standup"),
            CalendarRepository.pickEvents(all, now, zone, showAllEvents = true).map { it.title }
        )
        // When off, only the first event stays.
        assertEquals(
            listOf("Team offsite"),
            CalendarRepository.pickEvents(all, now, zone, showAllEvents = false).map { it.title }
        )
        // With all-day events hidden, the first timed event stays.
        assertEquals(
            listOf("Design review"),
            CalendarRepository.pickEvents(
                all,
                now,
                zone,
                showAllDay = false,
                showAllEvents = false
            ).map { it.title }
        )
        // The lead time still filters before the single event is picked.
        assertEquals(
            listOf("Design review"),
            CalendarRepository.pickEvents(
                all,
                now,
                zone,
                showAllDay = false,
                leadTime = EventLeadTime.FIFTEEN_MINUTES,
                showAllEvents = false
            ).map { it.title }
        )
    }

    @Test
    fun fitnessStepsTextAndDayRollover() {
        assertEquals("6,240 steps today", FitnessRepository.stepsLabel(6240))
        assertEquals("0 steps today", FitnessRepository.stepsLabel(0))

        val midnight = at(2026, 10, 14, 0, 0)
        assertEquals(midnight, FitnessRepository.startOfDay(at(2026, 10, 14, 23, 59), zone))
        assertEquals(
            at(2026, 10, 15, 0, 0),
            FitnessRepository.startOfDay(at(2026, 10, 15, 0, 0), zone)
        )

        val cached = CachedSteps(steps = 6240, dayStart = midnight)
        assertEquals("6,240 steps today", FitnessRepository.widgetText(cached, at(2026, 10, 14, 23, 59), zone))
        // A new local day resets the count until the next read finishes.
        assertEquals("Updating steps…", FitnessRepository.widgetText(cached, at(2026, 10, 15, 0, 1), zone))
        assertEquals(
            "Connect fitness in settings",
            FitnessRepository.widgetText(CachedSteps(), at(2026, 10, 15, 0, 1), zone)
        )
    }

    @Test
    fun timerAndCommuteText() {
        assertEquals("Timer · 4:32 remaining", TimerText.parse("Timer", "4:32 remaining"))
        assertEquals("Stopwatch · 00:12.34", TimerText.parse("Stopwatch", "00:12.34"))
        assertEquals("Timer", TimerText.parse("Timer", "Timer"))
        assertNull(TimerText.parse("Alarm", "7:00 AM"))
        assertNull(TimerText.parse("Design review", "Now"))

        // Connected devices: a brief alert shows, then dismisses itself.
        assertEquals("Pixel Buds connected", com.ataglance.widget.data.ConnectedDevicesRepository.connectedAlert("Pixel Buds"))
        val until = now + com.ataglance.widget.data.ConnectedDevicesRepository.ALERT_DURATION_MS
        assertEquals(
            "Pixel Buds connected",
            com.ataglance.widget.data.ConnectedDevicesRepository.alertText("Pixel Buds connected", until, now)
        )
        assertEquals(
            "Pixel Buds connected",
            com.ataglance.widget.data.ConnectedDevicesRepository.alertText("Pixel Buds connected", until, until - 1)
        )
        assertNull(
            com.ataglance.widget.data.ConnectedDevicesRepository.alertText("Pixel Buds connected", until, until)
        )
        assertNull(com.ataglance.widget.data.ConnectedDevicesRepository.alertText(null, until, now))

        assertEquals("Home to work · 24 min", com.ataglance.widget.data.CommuteRepository.homeWorkText(24, true))
        assertEquals("Work to home · 24 min", com.ataglance.widget.data.CommuteRepository.homeWorkText(24, false))
        assertEquals("Commute · 24 min by car", com.ataglance.widget.data.CommuteRepository.commuteText(24))
    }

    @Test
    fun bedtimeFormattingAndRelativeTime() {
        assertEquals("12:00 AM", WidgetTextFormat.formatBedtime(0, locale))
        assertEquals("10:30 PM", WidgetTextFormat.formatBedtime(22 * 60 + 30, locale))
        assertEquals("1:05 PM", WidgetTextFormat.formatBedtime(13 * 60 + 5, locale))
        assertEquals("Not updated yet", WidgetTextFormat.relativeTime(0L, now))
        assertEquals("5 min ago", WidgetTextFormat.relativeTime(now - 5 * 60_000L, now))
        assertEquals("2 hr ago", WidgetTextFormat.relativeTime(now - 2 * 3_600_000L, now))
    }
}
