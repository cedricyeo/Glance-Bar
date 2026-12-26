package com.ataglance.widget.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ataglance.widget.R
import com.ataglance.widget.data.AppSettings
import com.ataglance.widget.data.BackgroundPalette
import com.ataglance.widget.data.BackgroundStyle
import com.ataglance.widget.data.CachedWeather
import com.ataglance.widget.data.CalendarEvent
import com.ataglance.widget.data.CalendarRepository
import com.ataglance.widget.data.EventTextFormat
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.FontChoice
import com.ataglance.widget.data.TemperatureUnit
import com.ataglance.widget.data.WeatherCodes
import com.ataglance.widget.data.WidgetMode
import com.ataglance.widget.data.WidgetTextFormat
import com.ataglance.widget.data.drawableRes
import com.ataglance.widget.widget.WidgetLayouts
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

data class PreviewSize(
    val label: String,
    val columns: Int,
    val rows: Int
) {
    val widthDp: Int get() = columns * 72 + 12
    val heightDp: Int get() = if (rows == 1) 88 else 156
}

/** The in-app preview uses the 4×2 reference size. The real widget resizes on the launcher. */
val DEFAULT_PREVIEW_SIZE = PreviewSize("4×2", 4, 2)

fun BackgroundPalette.toComposeColor(): Color = Color(0xFF000000.toInt() or colorRgb)

fun fontFamilyFor(font: FontChoice): FontFamily = when (font) {
    FontChoice.SPACE_GROTESK -> FontFamily(Font(R.font.space_grotesk, weight = FontWeight.Normal))
    FontChoice.INTER -> FontFamily(Font(R.font.inter, weight = FontWeight.Normal))
    FontChoice.ROBOTO -> FontFamily(Font(R.font.roboto_flex, weight = FontWeight.Normal))
    FontChoice.SEGOE_UI -> FontFamily(
        Font(R.font.segoe_ui_regular, weight = FontWeight.Normal),
        Font(R.font.segoe_ui_bold, weight = FontWeight.Bold)
    )

    else -> FontFamily(Font(R.font.google_sans_flex, weight = FontWeight.Normal))
}

/** A Compose copy of the home-screen widget for the in-app live preview. */
@Composable
fun WidgetPreviewSurface(
    settings: AppSettings,
    weather: CachedWeather,
    size: PreviewSize,
    now: Long,
    opacityOverride: Int?,
    contextTick: Long,
    fontSizeOverride: Int? = null,
    paddingOverride: Int? = null,
    fitnessSteps: Int? = null,
    modifier: Modifier = Modifier
) {
    val minimal = settings.widgetMode == WidgetMode.MINIMAL
    val spec = WidgetLayouts.forSize(
        size.widthDp,
        size.heightDp,
        fontSizeOverride ?: settings.fontSizePercent,
        paddingOverride ?: settings.widgetPaddingDp,
        minimal = minimal
    )
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()
    val family = fontFamilyFor(settings.font)
    val opacity = (opacityOverride ?: settings.backgroundOpacity).coerceIn(0, 100)
    val background = if (settings.backgroundStyle == BackgroundStyle.NONE) {
        Color.Transparent
    } else {
        settings.backgroundPalette.toComposeColor().copy(alpha = opacity / 100f)
    }
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.38f),
        offset = Offset(0f, 1.5f),
        blurRadius = 4f
    )

    fun style(sizeSp: Float, weight: FontWeight, color: Color = Color.White): TextStyle = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = sizeSp.sp,
        color = color,
        shadow = textShadow,
        letterSpacing = 0.sp
    )

    val dateText = WidgetTextFormat.date(now, spec.datePattern, zone, locale)
    val timeText = WidgetTextFormat.clock(now, zone, locale)
    val showWeather = settings.isOn(Feature.WEATHER)
    val condition = if (weather.temperature != null) {
        WeatherCodes.condition(weather.weatherCode, weather.isDay)
    } else {
        WeatherCodes.condition(2, isDay = true)
    }
    val sampleTemperature = if (settings.weatherUnit == TemperatureUnit.FAHRENHEIT) 72 else 22
    val temperature = weather.temperature ?: sampleTemperature
    val showCalendar = settings.isOn(Feature.CALENDAR)
    val sensitive = settings.isOn(Feature.SENSITIVE_CONTENT)
    val eventLabel = if (sensitive) "Design review" else "Busy"
    val events = if (showCalendar) {
        CalendarRepository.pickEvents(
            events = sampleEvents(now, zone),
            now = now,
            zone = zone,
            showAllDay = settings.calendarShowAllDay,
            leadTime = settings.eventLeadTime,
            showAllEvents = settings.calendarShowAllEvents
        )
    } else {
        emptyList()
    }
    val inlineEvent = if (events.isEmpty()) {
        "· No events today"
    } else {
        "· " + events.joinToString(" · ") { EventTextFormat.inline(it, now, sensitive, zone, locale) }
    }

    val contexts = buildList {
        if (settings.isOn(Feature.ALERTS)) {
            add(PreviewContext(R.drawable.ic_alert, "Coastal Flood Warning", isAlert = true))
        }
        if (settings.isOn(Feature.TIME_TO_LEAVE)) {
            add(PreviewContext(R.drawable.ic_leave, "Leave by 1:40 PM for $eventLabel"))
        }
        if (settings.isOn(Feature.BEDTIME)) {
            add(
                PreviewContext(
                    R.drawable.ic_bedtime,
                    "Bedtime at ${WidgetTextFormat.formatBedtime(settings.bedtimeMinutes, locale)}"
                )
            )
        }
        if (settings.isOn(Feature.TIMER)) add(PreviewContext(R.drawable.ic_timer, "Timer · 4:32 remaining"))
        if (settings.isOn(Feature.CONNECTED_DEVICES)) {
            add(PreviewContext(R.drawable.ic_headphones, "Pixel Buds connected"))
        }
        if (settings.isOn(Feature.FLASHLIGHT)) add(PreviewContext(R.drawable.ic_flashlight, "Flashlight is on"))
        if (settings.isOn(Feature.HOME_WORK)) add(PreviewContext(R.drawable.ic_home_work, "Home to work · 24 min"))
        if (settings.isOn(Feature.COMMUTE)) add(PreviewContext(R.drawable.ic_commute, "Commute · 24 min by car"))
    }
    val activeContext = if (!minimal && !spec.compact && contexts.isNotEmpty()) {
        contexts[(contextTick % contexts.size).toInt()]
    } else {
        null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .padding(horizontal = spec.horizontalPaddingDp.dp, vertical = spec.verticalPaddingDp.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateText,
                    style = style(spec.dateSp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showWeather && !minimal) {
                    Spacer(Modifier.width(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(condition.icon.drawableRes()),
                            contentDescription = null,
                            modifier = Modifier.size(spec.weatherIconDp.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "$temperature°",
                            style = style(spec.weatherTempSp, FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
            }

            // Notification rows keep a fixed icon and gap, so the text
            // indent does not change when the widget or the text resizes.
            val notificationIconDp = WidgetLayouts.NOTIFICATION_ICON_DP.toFloat()
            val notificationGapDp = WidgetLayouts.NOTIFICATION_GAP_DP.toFloat()

            // Minimal mode: weather icon and temperature on line two, then stop.
            if (minimal) {
                if (showWeather) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(condition.icon.drawableRes()),
                            contentDescription = null,
                            modifier = Modifier.size(spec.weatherIconDp.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "$temperature°",
                            style = style(spec.weatherTempSp, FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
            } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeText,
                    style = style(spec.timeSp, FontWeight.SemiBold),
                    maxLines = 1
                )
                if (spec.compact && showCalendar) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = inlineEvent,
                        style = style(spec.inlineEventSp, FontWeight.Normal, Color.White.copy(alpha = 0.9f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!spec.compact && showCalendar) {
                val rowContentDp = maxOf(spec.eventTitleSp, notificationIconDp) * 1.4f
                val rowGapDp = 3f
                val reservedContextDp = if (activeContext != null) spec.contextSp * 1.4f + rowGapDp else 0f
                val availableDp = (size.heightDp - 2f * spec.verticalPaddingDp -
                    spec.dateSp * 1.35f - 2f - spec.timeSp * 1.35f - reservedContextDp).coerceAtLeast(1f)
                // One row per event: time label first ("All day" or a clock
                // range), then the event title. Every event shows; when the
                // rows are too tall for the space they shrink together.
                val rowsData: List<Pair<String?, String>> = if (events.isEmpty()) {
                    listOf(null to "No events today")
                } else {
                    events.map { event -> eventRowText(event, sensitive, now, zone, locale) }
                }
                val neededDp = rowsData.size * rowContentDp +
                    (rowsData.size - 1).coerceAtLeast(0) * rowGapDp
                val rowScale = if (neededDp > availableDp) {
                    (availableDp / neededDp).coerceIn(0.4f, 1f)
                } else {
                    1f
                }
                // The icon and gap stay fixed, so the indent does not change
                // when the widget or the text resizes.
                val titleSp = (spec.eventTitleSp * rowScale).coerceAtLeast(6f)
                val timeSp = (spec.eventTimeSp * rowScale).coerceAtLeast(6f)
                rowsData.forEachIndexed { index, (label, title) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // One calendar icon for the whole list. Every row
                        // keeps the same indent after it.
                        if (index == 0) {
                            Icon(
                                painter = painterResource(R.drawable.ic_calendar),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(notificationIconDp.dp)
                            )
                        } else {
                            Spacer(Modifier.width(notificationIconDp.dp))
                        }
                        Spacer(Modifier.width(notificationGapDp.dp))
                        if (label != null) {
                            Text(
                                text = label,
                                style = style(timeSp, FontWeight.Normal, Color.White.copy(alpha = 0.9f)),
                                maxLines = 1
                            )
                            Spacer(Modifier.width(notificationGapDp.dp))
                        }
                        Text(
                            text = title,
                            style = style(titleSp, FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Fitness complication: real cached steps when connected, sample
            // steps in the preview otherwise.
            if (!spec.compact && settings.isOn(Feature.FITNESS)) {
                val stepsText = fitnessSteps?.let { FitnessRepository.stepsLabel(it) }
                    ?: "6,240 steps today"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_fitness),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.size(notificationIconDp.dp)
                    )
                    Spacer(Modifier.width(notificationGapDp.dp))
                    Text(
                        text = stepsText,
                        style = style(spec.contextSp, FontWeight.Normal, Color.White.copy(alpha = 0.9f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeContext != null) {
                val contextColor = if (activeContext.isAlert) Color(0xFFFFE08A) else Color.White.copy(alpha = 0.9f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(activeContext.iconRes),
                        contentDescription = null,
                        tint = contextColor,
                        modifier = Modifier.size(notificationIconDp.dp)
                    )
                    Spacer(Modifier.width(notificationGapDp.dp))
                    Text(
                        text = activeContext.text,
                        style = style(spec.contextSp, FontWeight.Normal, contextColor),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }
        }
    }
}

private fun eventRowText(
    event: CalendarEvent,
    sensitive: Boolean,
    now: Long,
    zone: ZoneId,
    locale: Locale
): Pair<String?, String> {
    val title = EventTextFormat.title(event, sensitive)
    val label = EventTextFormat.detailTime(event, now, zone, locale)
    return label to title
}

/** Sample events for the preview, relative to [now] so the settings are visible. */
private fun sampleEvents(now: Long, zone: ZoneId): List<CalendarEvent> {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val minute = 60_000L
    return listOf(
        CalendarEvent("Team offsite", dayStart, dayEnd, true, null),
        CalendarEvent("Design review", now + 10 * minute, now + 70 * minute, false, null),
        CalendarEvent("Standup", now + 25 * minute, now + 55 * minute, false, null),
        CalendarEvent("Lunch", now + 45 * minute, now + 75 * minute, false, null),
        CalendarEvent("Gym", now + 90 * minute, now + 120 * minute, false, null)
    )
}

private data class PreviewContext(
    val iconRes: Int,
    val text: String,
    val isAlert: Boolean = false
)

/** Wallpaper-like stage with the widget preview centered inside. */
@Composable
fun WallpaperPreviewCard(
    settings: AppSettings,
    weather: CachedWeather,
    size: PreviewSize,
    now: Long,
    opacityOverride: Int?,
    contextTick: Long,
    fontSizeOverride: Int? = null,
    paddingOverride: Int? = null,
    fitnessSteps: Int? = null,
    modifier: Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF2A3F53)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF7A91A5), Color(0xFF4B6075), Color(0xFF24374A))
                    )
                )
        ) {
            Canvas(Modifier.matchParentSize()) {
                val w = this.size.width
                val h = this.size.height
                val back = Path().apply {
                    moveTo(0f, h * 0.82f)
                    cubicTo(w * 0.18f, h * 0.70f, w * 0.34f, h * 0.92f, w * 0.56f, h * 0.82f)
                    cubicTo(w * 0.72f, h * 0.74f, w * 0.88f, h * 0.86f, w, h * 0.78f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(back, Color(0xFF1A2D3F).copy(alpha = 0.72f))
                val front = Path().apply {
                    moveTo(0f, h * 0.90f)
                    cubicTo(w * 0.25f, h * 0.84f, w * 0.48f, h * 0.96f, w * 0.70f, h * 0.90f)
                    cubicTo(w * 0.82f, h * 0.86f, w * 0.92f, h * 0.92f, w, h * 0.90f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(front, Color(0xFF0E1D2B).copy(alpha = 0.82f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = w * 0.22f,
                    center = Offset(w * 0.87f, h * 0.10f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp)
            ) {
                StatusBarMock(now, zone, locale)
                Spacer(Modifier.height(12.dp))
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val naturalWidth = size.widthDp.dp
                    val naturalHeight = size.heightDp.dp
                    val scale = (maxWidth / naturalWidth).coerceAtMost(1f).coerceAtLeast(0.35f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(naturalHeight * scale),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        WidgetPreviewSurface(
                            settings = settings,
                            weather = weather,
                            size = size,
                            now = now,
                            opacityOverride = opacityOverride,
                            contextTick = contextTick,
                            fontSizeOverride = fontSizeOverride,
                            paddingOverride = paddingOverride,
                            fitnessSteps = fitnessSteps,
                            modifier = Modifier
                                .requiredSize(naturalWidth, naturalHeight)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Widget preview · sample data",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun StatusBarMock(now: Long, zone: ZoneId, locale: Locale) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = WidgetTextFormat.clock24(now, zone, locale),
            color = Color.White.copy(alpha = 0.95f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "5G",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(5.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(4, 6, 8, 10).forEach { barHeight ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(barHeight.dp)
                        .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(1.dp))
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(10.dp)
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                .padding(1.5.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.68f)
                    .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(1.dp))
            )
        }
    }
}
