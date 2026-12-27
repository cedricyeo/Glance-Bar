package com.ataglance.widget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.provider.CalendarContract
import android.view.View
import android.widget.RemoteViews
import com.ataglance.widget.MainActivity
import com.ataglance.widget.R
import com.ataglance.widget.data.AppSettings
import com.ataglance.widget.data.BackgroundStyle
import com.ataglance.widget.data.CachedWeather
import com.ataglance.widget.data.CalendarEvent
import com.ataglance.widget.data.CalendarRepository
import com.ataglance.widget.data.CalendarUiState
import com.ataglance.widget.data.CommuteRepository
import com.ataglance.widget.data.ConnectedDevicesRepository
import com.ataglance.widget.data.EventTextFormat
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.FlashlightRepository
import com.ataglance.widget.data.SettingsStore
import com.ataglance.widget.data.WeatherCodes
import com.ataglance.widget.data.WidgetMode
import com.ataglance.widget.data.WidgetTextFormat
import com.ataglance.widget.data.drawableRes
import java.time.ZoneId
import java.util.Locale

object WidgetRenderer {

    private const val CORNER_RADIUS_DP = 24

    // Event rows shrink together to fit the widget, but stay readable.
    private const val MIN_EVENT_SCALE = 0.4f

    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, AtAGlanceWidgetProvider::class.java))
        if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
    }

    fun updateWidgets(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val store = SettingsStore(context)
        val settings = store.load()
        val weather = store.loadWeather()
        val now = System.currentTimeMillis()
        val calendarState = CalendarRepository.readState(
            context = context,
            enabled = settings.isOn(Feature.CALENDAR),
            now = now,
            showAllDay = settings.calendarShowAllDay,
            leadTime = settings.eventLeadTime,
            showAllEvents = settings.calendarShowAllEvents
        )
        val stepsText = if (settings.isOn(Feature.FITNESS)) {
            FitnessRepository.widgetText(store.loadSteps(), now)
        } else {
            null
        }
        for (id in appWidgetIds) {
            val options = manager.getAppWidgetOptions(id)
            manager.updateAppWidget(
                id,
                buildRemoteViews(context, settings, weather, calendarState, now, options, stepsText)
            )
        }
    }

    private data class EventRowData(
        val label: String?,
        val title: String,
        val click: PendingIntent,
        val summary: String?
    )

    fun buildRemoteViews(
        context: Context,
        settings: AppSettings,
        weather: CachedWeather,
        calendarState: CalendarUiState,
        now: Long,
        options: Bundle?,
        fitnessText: String? = null
    ): RemoteViews {
        val widthDp = WidgetLayouts.widthDp(options)
        val heightDp = WidgetLayouts.heightDp(options)
        val spec = WidgetLayouts.forSize(
            widthDp,
            heightDp,
            settings.fontSizePercent,
            settings.widgetPaddingDp,
            minimal = settings.widgetMode == WidgetMode.MINIMAL
        )
        // Android ignores app font resources in launcher-inflated widget
        // layouts, so each row is drawn with the chosen typeface here and
        // sent to the launcher as a bitmap.
        val views = RemoteViews(context.packageName, R.layout.widget_at_a_glance)

        // Round the requested size first so the layout bucket height is what
        // the background bitmap matches.
        val background = backgroundBitmap(
            context = context,
            widthDp = widthDp.coerceAtLeast(96),
            heightDp = heightDp.coerceAtLeast(48),
            backgroundColor = backgroundArgb(settings)
        )
        if (background == null) {
            views.setViewVisibility(R.id.widget_bg, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_bg, View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_bg, background)
        }

        val density = context.resources.displayMetrics.density
        val padH = Math.round(spec.horizontalPaddingDp * density)
        val padV = Math.round(spec.verticalPaddingDp * density)
        views.setViewPadding(R.id.widget_content, padH, padV, padH, padV)
        val contentWidthPx = Math.max(1, Math.round(widthDp.coerceAtLeast(96) * density) - padH * 2)
        val rows = WidgetRowRenderer(context, settings.font.key)

        // Tap the widget to open settings. The calendar rows have their own action.
        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))

        val zone = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        val dateText = WidgetTextFormat.date(now, spec.datePattern, zone, locale)
        val timeText = WidgetTextFormat.clock(now, zone, locale)
        val description = mutableListOf(dateText)

        // Weather badge, drawn at the right side of the date row in full mode
        // and on its own line in minimal mode.
        var weatherIcon: Bitmap? = null
        var temperature: String? = null
        if (settings.isOn(Feature.WEATHER)) {
            val condition = WeatherCodes.condition(weather.weatherCode, weather.isDay)
            weatherIcon = iconBitmap(context, condition.icon.drawableRes(), spec.weatherIconDp)
            temperature = weather.temperature?.let { "$it°" } ?: "—°"
            if (weather.temperature != null) {
                description += "${weather.temperature} degrees, ${condition.label}"
            } else {
                description += "Weather not loaded"
            }
        } else {
            temperature = null
        }

        // Minimal mode follows the reference photo: short date on line one,
        // weather icon and temperature on line two. No clock, event, or context.
        if (settings.widgetMode == WidgetMode.MINIMAL) {
            views.setImageViewBitmap(
                R.id.primary_row,
                rows.primaryRow(contentWidthPx, spec, dateText, null, null)
            )
            if (weatherIcon != null && temperature != null) {
                views.setViewVisibility(R.id.time_row, View.VISIBLE)
                views.setImageViewBitmap(
                    R.id.time_row,
                    rows.weatherRow(contentWidthPx, spec, weatherIcon, temperature)
                )
            } else {
                views.setViewVisibility(R.id.time_row, View.GONE)
            }
            views.setViewVisibility(R.id.event_block, View.GONE)
            views.setViewVisibility(R.id.fitness_row, View.GONE)
            views.setViewVisibility(R.id.context_row, View.GONE)
            views.setContentDescription(R.id.widget_root, description.joinToString(". "))
            return views
        }

        description += timeText
        val primaryBitmap = rows.primaryRow(contentWidthPx, spec, dateText, weatherIcon, temperature)
        views.setImageViewBitmap(R.id.primary_row, primaryBitmap)

        val sensitive = settings.isOn(Feature.SENSITIVE_CONTENT)
        val events = (calendarState as? CalendarUiState.Ready)?.events.orEmpty()

        // Calendar: inline beside the time in compact mode, separated by a
        // bullet, so the text stays readable. Taller widgets list one row per
        // event.
        if (spec.compact) {
            views.setViewVisibility(R.id.event_block, View.GONE)
            val bullet = "\u2022 "
            val inline = when (calendarState) {
                CalendarUiState.PermissionRequired -> bullet + "Allow calendar"
                CalendarUiState.Unavailable -> bullet + "Calendar unavailable"
                is CalendarUiState.Ready -> if (events.isEmpty()) {
                    bullet + "No events today"
                } else {
                    bullet + EventTextFormat.inlineLine(events, now, sensitive, zone, locale)
                }

                CalendarUiState.Off -> null
            }
            views.setImageViewBitmap(
                R.id.time_row,
                rows.timeRow(contentWidthPx, spec, timeText, inline)
            )
            views.setViewVisibility(R.id.fitness_row, View.GONE)
            views.setViewVisibility(R.id.context_row, View.GONE)
            if (inline != null) description += inline.removePrefix(bullet)
            views.setContentDescription(R.id.widget_root, description.joinToString(". "))
            return views
        }

        val timeBitmap = rows.timeRow(contentWidthPx, spec, timeText, inlineText = null)
        views.setImageViewBitmap(R.id.time_row, timeBitmap)

        val store = SettingsStore(context)
        val contexts = liveContexts(context, settings, store, weather, calendarState, now, zone, locale)
        // Alerts, a running timer, or the flashlight win alone. Otherwise the
        // other live items take turns every five minutes.
        val contextInfo = contexts.firstOrNull { it.urgent }
            ?: if (contexts.isEmpty()) null else contexts[((now / 300_000L) % contexts.size).toInt()]
        val contextBitmap: Bitmap? = contextInfo?.let { info ->
            rows.contextRow(
                widthPx = contentWidthPx,
                spec = spec,
                icon = iconBitmap(context, info.iconRes, WidgetLayouts.NOTIFICATION_ICON_DP),
                text = info.text,
                color = if (info.isAlert) WIDGET_COLOR_ALERT else WIDGET_COLOR_SECONDARY
            )
        }
        if (contextInfo != null && contextBitmap != null) {
            views.setViewVisibility(R.id.context_row, View.VISIBLE)
            views.setImageViewBitmap(R.id.context_row, contextBitmap)
            description += contextInfo.text
        } else {
            views.setViewVisibility(R.id.context_row, View.GONE)
        }

        // Fitness complication: today's step count, or a short prompt when no
        // step source is connected yet.
        var fitnessBitmap: Bitmap? = null
        val stepsText = fitnessText?.takeIf { settings.isOn(Feature.FITNESS) }
        if (stepsText != null) {
            fitnessBitmap = rows.contextRow(
                widthPx = contentWidthPx,
                spec = spec,
                icon = iconBitmap(context, R.drawable.ic_fitness, WidgetLayouts.NOTIFICATION_ICON_DP),
                text = stepsText,
                color = WIDGET_COLOR_SECONDARY
            )
            views.setViewVisibility(R.id.fitness_row, View.VISIBLE)
            views.setImageViewBitmap(R.id.fitness_row, fitnessBitmap)
            views.setOnClickPendingIntent(R.id.fitness_row, openAppIntent(context))
            description += stepsText
        } else {
            views.setViewVisibility(R.id.fitness_row, View.GONE)
        }

        if (calendarState is CalendarUiState.Off) {
            views.setViewVisibility(R.id.event_block, View.GONE)
        } else {
            val rowData = calendarRows(context, calendarState, events, sensitive, now, zone, locale)
            val rowIcon = iconBitmap(context, R.drawable.ic_calendar, WidgetLayouts.NOTIFICATION_ICON_DP)
            val totalHeightPx = Math.round(heightDp.coerceAtLeast(48) * density) - padV * 2
            val rowGapPx = Math.round(4f * density)
            var usedPx = primaryBitmap.height + Math.round(2f * density) + timeBitmap.height
            if (fitnessBitmap != null) usedPx += rowGapPx + fitnessBitmap.height
            if (contextBitmap != null) usedPx += rowGapPx + contextBitmap.height
            // Every event from the calendar settings is listed. When the rows
            // are too tall for the space, they shrink together instead of
            // being replaced by a "+N more" count.
            val budgetPx = (totalHeightPx - usedPx - rowGapPx).coerceAtLeast(1)

            fun gapAt(scale: Float): Int =
                Math.round(4f * density * scale).coerceAtLeast(1)
            fun blockHeight(scale: Float): Int {
                val count = rowData.size
                if (count == 0) return 0
                return count * rows.eventRowHeightPx(spec, rowIcon, scale) +
                    (count - 1) * gapAt(scale)
            }

            var eventScale = 1f
            while (blockHeight(eventScale) > budgetPx && eventScale > MIN_EVENT_SCALE) {
                eventScale = (eventScale - 0.02f).coerceAtLeast(MIN_EVENT_SCALE)
            }
            if (rowData.isNotEmpty()) {
                val block = rows.eventBlock(
                    widthPx = contentWidthPx,
                    spec = spec,
                    icon = rowIcon,
                    rows = rowData.map { it.label to it.title },
                    scale = eventScale,
                    gapPx = gapAt(eventScale)
                )
                views.setViewVisibility(R.id.event_block, View.VISIBLE)
                views.setImageViewBitmap(R.id.event_block, block)
                views.setOnClickPendingIntent(R.id.event_block, rowData.first().click)
                rowData.forEach { row -> row.summary?.let { description += it } }
            } else {
                views.setViewVisibility(R.id.event_block, View.GONE)
            }
        }

        views.setContentDescription(R.id.widget_root, description.joinToString(". "))
        return views
    }

    private fun calendarRows(
        context: Context,
        calendarState: CalendarUiState,
        events: List<CalendarEvent>,
        sensitive: Boolean,
        now: Long,
        zone: ZoneId,
        locale: Locale
    ): List<EventRowData> = when (calendarState) {
        CalendarUiState.PermissionRequired -> listOf(
            EventRowData(
                label = null,
                title = "Calendar access needed",
                click = openAppIntent(context),
                summary = "Calendar access needed"
            )
        )

        CalendarUiState.Unavailable -> listOf(
            EventRowData(
                label = null,
                title = "Calendar unavailable",
                click = openAppIntent(context),
                summary = "Calendar unavailable"
            )
        )

        is CalendarUiState.Ready -> {
            if (events.isEmpty()) {
                listOf(
                    EventRowData(
                        label = null,
                        title = "No events today",
                        click = openCalendarIntent(context),
                        summary = "No events today"
                    )
                )
            } else {
                events.map { event ->
                    val eventLabel = EventTextFormat.detailTime(event, now, zone, locale)
                    val eventTitle = EventTextFormat.title(event, sensitive)
                    EventRowData(
                        label = eventLabel,
                        title = eventTitle,
                        click = openCalendarIntent(context),
                        summary = "$eventLabel, $eventTitle"
                    )
                }
            }
        }

        CalendarUiState.Off -> emptyList()
    }

    private fun backgroundArgb(settings: AppSettings): Int {
        val alpha = if (settings.backgroundStyle == BackgroundStyle.NONE) {
            0
        } else {
            Math.round(settings.backgroundOpacity.coerceIn(0, 100) * 255f / 100f)
        }
        val rgb = settings.backgroundPalette.colorRgb
        return Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
    }

    /**
     * Draws the optional rounded, translucent backdrop into a bitmap because
     * RemoteViews has no shape-color setter. Returns null for a clear backdrop.
     */
    private fun backgroundBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        backgroundColor: Int
    ): Bitmap? {
        if (Color.alpha(backgroundColor) == 0) return null

        val scale = context.resources.displayMetrics.density.coerceIn(1f, 2f)
        val width = Math.round(widthDp.coerceIn(80, 520) * scale).coerceAtLeast(1)
        val height = Math.round(heightDp.coerceIn(40, 260) * scale).coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
            style = Paint.Style.FILL
        }
        val radius = CORNER_RADIUS_DP * scale
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), radius, radius, paint)
        return bitmap
    }

    /**
     * Draws a vector icon into a bitmap at the scaled dp size. The layout uses
     * wrap_content for icons, so the bitmap size sets the icon size and the
     * icon grows with the widget on every Android version.
     */
    private fun iconBitmap(context: Context, resId: Int, sizeDp: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val px = Math.max(1, Math.round(sizeDp.coerceIn(10, 40) * density))
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val drawable = context.getDrawable(resId) ?: return bitmap
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, px, px)
        drawable.draw(canvas)
        return bitmap
    }

    private data class ContextInfo(
        val iconRes: Int,
        val text: String,
        val isAlert: Boolean = false,
        val urgent: Boolean = false
    )

    private fun liveContexts(
        context: Context,
        settings: AppSettings,
        store: SettingsStore,
        weather: CachedWeather,
        calendarState: CalendarUiState,
        now: Long,
        zone: ZoneId,
        locale: Locale
    ): List<ContextInfo> {
        if (settings.isOn(Feature.ALERTS) && !weather.alert.isNullOrBlank()) {
            return listOf(ContextInfo(R.drawable.ic_alert_amber, weather.alert, isAlert = true, urgent = true))
        }

        val items = mutableListOf<ContextInfo>()
        if (settings.isOn(Feature.TIMER)) {
            store.loadTimerText()?.let { items += ContextInfo(R.drawable.ic_timer, it, urgent = true) }
        }
        if (settings.isOn(Feature.FLASHLIGHT) && store.isFlashlightConnected()) {
            if (FlashlightRepository.isTorchOn(context) == true) {
                items += ContextInfo(R.drawable.ic_flashlight, "Flashlight is on", urgent = true)
            }
        }
        if (settings.isOn(Feature.CONNECTED_DEVICES)) {
            ConnectedDevicesRepository.alertText(
                store.loadDeviceAlert(),
                store.loadDeviceAlertUntil(),
                now
            )?.let { items += ContextInfo(R.drawable.ic_headphones, it, urgent = true) }
        }

        val events = (calendarState as? CalendarUiState.Ready)?.events.orEmpty()
        val event = events.firstOrNull { !it.allDay }
        if (event != null && settings.isOn(Feature.TIME_TO_LEAVE)) {
            val leaveBy = EventTextFormat.leaveBy(
                event = event,
                now = now,
                bufferMinutes = settings.commuteBufferMinutes,
                sensitiveContent = settings.isOn(Feature.SENSITIVE_CONTENT),
                zone = zone,
                locale = locale
            )
            if (leaveBy != null) items += ContextInfo(R.drawable.ic_leave, leaveBy)
        }

        val commuteMinutes = store.loadCommuteMinutes()
        if (commuteMinutes != null) {
            val toWork = store.loadCommuteToWork()
            if (settings.isOn(Feature.HOME_WORK)) {
                items += ContextInfo(
                    R.drawable.ic_home_work,
                    CommuteRepository.homeWorkText(commuteMinutes, toWork)
                )
            }
            if (settings.isOn(Feature.COMMUTE)) {
                items += ContextInfo(R.drawable.ic_commute, CommuteRepository.commuteText(commuteMinutes))
            }
        }

        val bedtime = EventTextFormat.bedtime(
            enabled = settings.isOn(Feature.BEDTIME),
            bedtimeMinutes = settings.bedtimeMinutes,
            now = now,
            zone = zone,
            locale = locale
        )
        if (bedtime != null) items += ContextInfo(R.drawable.ic_bedtime, bedtime)

        return items
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            500,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openCalendarIntent(context: Context): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            501,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
