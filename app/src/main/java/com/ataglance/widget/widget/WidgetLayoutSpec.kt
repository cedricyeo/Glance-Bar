package com.ataglance.widget.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import com.ataglance.widget.data.DEFAULT_FONT_SIZE_PERCENT
import com.ataglance.widget.data.DEFAULT_WIDGET_PADDING_DP
import com.ataglance.widget.data.DatePattern
import com.ataglance.widget.data.MAX_FONT_SIZE_PERCENT
import com.ataglance.widget.data.MAX_WIDGET_PADDING_DP
import com.ataglance.widget.data.MIN_FONT_SIZE_PERCENT
import com.ataglance.widget.data.MIN_WIDGET_PADDING_DP
import kotlin.math.roundToInt

enum class WidgetWidthClass { NARROW, MEDIUM, WIDE }

data class WidgetLayoutSpec(
    val compact: Boolean,
    val minimal: Boolean,
    val widthClass: WidgetWidthClass,
    val datePattern: DatePattern,
    val typeScale: Float,
    val dateSp: Float,
    val weatherIconDp: Int,
    val weatherTempSp: Float,
    val timeSp: Float,
    val inlineEventSp: Float,
    val eventTitleSp: Float,
    val eventTimeSp: Float,
    val contextSp: Float,
    val horizontalPaddingDp: Int,
    val verticalPaddingDp: Int
)

/**
 * Chooses a layout for the current cell size.
 * A short widget is compact: two lines, with the events inline beside the
 * time. The widget is compact when the height is below [COMPACT_HEIGHT_DP] or
 * too short for the date line, time line, and one full-size event row, so the
 * events never have to shrink to unreadable text. A taller widget adds an
 * event row and one contextual row.
 *
 * Type scales continuously with the reported width and height, so a larger
 * widget gets larger text and a smaller widget gets smaller text. The manual
 * text size setting then scales text and icons up or down. The widget padding
 * setting controls the left and right inset, so 0 dp lets content use the full
 * screen width. Minimal mode keeps only the short date and weather, with no
 * clock, event row, or context row.
 */
object WidgetLayouts {

    const val DEFAULT_WIDTH_DP = 304
    const val DEFAULT_HEIGHT_DP = 130

    // Typography at the 4x2 reference size (300dp x 156dp).
    private const val REFERENCE_WIDTH_DP = 300f
    private const val REFERENCE_HEIGHT_DP = 156f
    private const val MIN_SCALE = 0.68f
    private const val MAX_SCALE = 1.25f
    private const val COMPACT_HEIGHT_DP = 100f

    private const val BASE_DATE_SP = 20f
    private const val BASE_TEMP_SP = 16f
    private const val BASE_INLINE_EVENT_SP = 12f
    private const val BASE_EVENT_TITLE_SP = 14f
    private const val BASE_EVENT_TIME_SP = 12f
    private const val BASE_CONTEXT_SP = 12f
    private const val BASE_WEATHER_ICON_DP = 20f
    private const val BASE_PADDING_V_DP = 8f

    // Notification rows (calendar events, fitness, live context) keep a fixed
    // icon size and gap. Only the text changes size with the widget, so the
    // row indent stays the same.
    const val NOTIFICATION_ICON_DP = 15
    const val NOTIFICATION_GAP_DP = 6

    fun forSize(
        widthDp: Int,
        heightDp: Int,
        fontSizePercent: Int = DEFAULT_FONT_SIZE_PERCENT,
        widgetPaddingDp: Int = DEFAULT_WIDGET_PADDING_DP,
        minimal: Boolean = false
    ): WidgetLayoutSpec {
        val width = widthDp.coerceAtLeast(96)
        val height = heightDp.coerceAtLeast(48)
        val widthClass = when {
            width < 200 -> WidgetWidthClass.NARROW
            width < 280 -> WidgetWidthClass.MEDIUM
            else -> WidgetWidthClass.WIDE
        }

        // Width matters most; height adds a small amount so a taller widget
        // in the same column count also gets a little larger type.
        val widgetScale = (0.85f * (width / REFERENCE_WIDTH_DP) +
            0.15f * (height / REFERENCE_HEIGHT_DP)).coerceIn(MIN_SCALE, MAX_SCALE)
        // The user text size setting multiplies text and icons, but not padding.
        val userScale = fontSizePercent
            .coerceIn(MIN_FONT_SIZE_PERCENT, MAX_FONT_SIZE_PERCENT) / 100f
        // Side padding follows the same widget size scale, but the user can
        // override the base value down to 0 dp for an edge-to-edge layout.
        val basePadH = widgetPaddingDp
            .coerceIn(MIN_WIDGET_PADDING_DP, MAX_WIDGET_PADDING_DP).toFloat()

        val dateSp = sp(BASE_DATE_SP, widgetScale, floor = 13.5f, userScale = userScale)
        // The clock uses the same font and size as the day/date line.
        val timeSp = dateSp
        val eventTitleSp = sp(BASE_EVENT_TITLE_SP, widgetScale, floor = 12f, userScale = userScale)
        val verticalPaddingDp = (BASE_PADDING_V_DP * widgetScale).roundToInt().coerceIn(7, 12)
        // One-row heights on real launchers can be 100-115dp, so the height
        // alone is not enough. When the date line, the time line, and one
        // full-size event row do not fit, the events go inline beside the
        // time instead of shrinking to fit below it.
        val compact = height < COMPACT_HEIGHT_DP ||
            height < stackedHeightDp(dateSp, timeSp, eventTitleSp, verticalPaddingDp)

        return WidgetLayoutSpec(
            compact = compact,
            minimal = minimal,
            widthClass = widthClass,
            // Two-cell widths can be as narrow as 130dp on some launchers.
            // Minimal mode always uses the short date, like the reference photo.
            datePattern = if (minimal || widthClass == WidgetWidthClass.NARROW) DatePattern.SHORT else DatePattern.FULL,
            typeScale = widgetScale * userScale,
            dateSp = dateSp,
            weatherIconDp = iconDp(BASE_WEATHER_ICON_DP, widgetScale, userScale, floor = 15f),
            weatherTempSp = sp(BASE_TEMP_SP, widgetScale, floor = 12f, userScale = userScale),
            timeSp = timeSp,
            inlineEventSp = sp(BASE_INLINE_EVENT_SP, widgetScale, floor = 10.5f, userScale = userScale),
            eventTitleSp = eventTitleSp,
            eventTimeSp = sp(BASE_EVENT_TIME_SP, widgetScale, floor = 11f, userScale = userScale),
            contextSp = sp(BASE_CONTEXT_SP, widgetScale, floor = 11f, userScale = userScale),
            horizontalPaddingDp = (basePadH * widgetScale).roundToInt().coerceIn(0, 32),
            verticalPaddingDp = verticalPaddingDp
        )
    }

    /**
     * Height in dp for the stacked layout at full event size: vertical
     * padding, date line, time line, one event row, and the gaps. Line
     * heights include the row padding and a little room for the shadow.
     */
    private fun stackedHeightDp(
        dateSp: Float,
        timeSp: Float,
        eventTitleSp: Float,
        verticalPaddingDp: Int
    ): Float {
        val dateLine = dateSp * 1.4f + 4f
        val timeLine = timeSp * 1.4f + 4f
        val eventLine = maxOf(eventTitleSp, NOTIFICATION_ICON_DP.toFloat()) * 1.4f + 4f
        return 2f * verticalPaddingDp + dateLine + 2f + timeLine + 4f + eventLine + 4f
    }

    private fun sp(base: Float, widgetScale: Float, floor: Float, userScale: Float): Float {
        val atWidgetSize = (base * widgetScale).coerceAtLeast(floor)
        return ((atWidgetSize * userScale) * 10f).roundToInt() / 10f
    }

    private fun iconDp(base: Float, widgetScale: Float, userScale: Float, floor: Float): Int =
        (base * widgetScale * userScale).roundToInt()
            .coerceAtLeast((floor * userScale).roundToInt())


    fun widthDp(options: Bundle?): Int {
        if (options == null) return DEFAULT_WIDTH_DP
        val min = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val max = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        return when {
            min > 0 -> min
            max > 0 -> max
            else -> DEFAULT_WIDTH_DP
        }
    }

    fun heightDp(options: Bundle?): Int {
        if (options == null) return DEFAULT_HEIGHT_DP
        val min = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val max = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return when {
            min > 0 -> min
            max > 0 -> max
            else -> DEFAULT_HEIGHT_DP
        }
    }
}
