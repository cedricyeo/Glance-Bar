package com.ataglance.widget.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.ceil

internal const val WIDGET_COLOR_PRIMARY = 0xFFFFFFFF.toInt()
internal const val WIDGET_COLOR_SECONDARY = 0xE6FFFFFF.toInt()
internal const val WIDGET_COLOR_ALERT = 0xFFFFE08A.toInt()

/**
 * Draws each widget row into a bitmap with the selected font.
 *
 * Android ignores app font resources in launcher-inflated widget layouts, so
 * the text is rendered here, in the app process, and sent to the launcher as
 * an ImageView bitmap. Sizes come from the same [WidgetLayoutSpec] that the
 * in-app preview uses.
 */
internal class WidgetRowRenderer(
    context: Context,
    fontKey: String
) {
    private val density = context.resources.displayMetrics.density
    private val scaledDensity = context.resources.displayMetrics.scaledDensity
    private val regular = FontCatalog.typeface(context, fontKey, 400)
    private val bold = FontCatalog.typeface(context, fontKey, 600)
    private val filterPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    fun primaryRow(
        widthPx: Int,
        spec: WidgetLayoutSpec,
        dateText: String,
        weatherIcon: Bitmap?,
        temperature: String?
    ): Bitmap {
        val datePaint = paint(spec.dateSp, WIDGET_COLOR_PRIMARY, isBold = true)
        val tempPaint = paint(spec.weatherTempSp, WIDGET_COLOR_PRIMARY, isBold = false)
        val pad = paddingPx()
        var height = maxOf(textHeight(datePaint), textHeight(tempPaint)).toInt()
        if (weatherIcon != null && temperature != null) {
            height = maxOf(height, weatherIcon.height)
        }
        height += pad * 2
        val bitmap = newBitmap(widthPx, height)
        val canvas = Canvas(bitmap)
        val cy = height / 2f

        var rightEdge = widthPx.toFloat() - pad
        var dateLimit = rightEdge
        if (weatherIcon != null && temperature != null) {
            val tempWidth = tempPaint.measureText(temperature)
            val tempLeft = rightEdge - tempWidth
            canvas.drawText(
                temperature,
                tempLeft,
                cy - textHeight(tempPaint) / 2f - tempPaint.fontMetrics.ascent,
                tempPaint
            )
            val iconLeft = tempLeft - 3f * density - weatherIcon.width
            canvas.drawBitmap(weatherIcon, iconLeft, cy - weatherIcon.height / 2f, null)
            rightEdge = iconLeft
            dateLimit = iconLeft - 4f * density
        }
        val shown = ellipsize(dateText, datePaint, dateLimit)
        val dateTop = cy - textHeight(datePaint) / 2f
        canvas.drawText(shown.toString(), 0f, dateTop - datePaint.fontMetrics.ascent, datePaint)
        return bitmap
    }

    /** Minimal-mode second line: weather icon followed by the temperature. */
    fun weatherRow(
        widthPx: Int,
        spec: WidgetLayoutSpec,
        icon: Bitmap?,
        temperature: String
    ): Bitmap {
        val tempPaint = paint(spec.weatherTempSp, WIDGET_COLOR_PRIMARY, isBold = false)
        val pad = paddingPx()
        val textH = textHeight(tempPaint)
        var height = textH.toInt()
        if (icon != null) height = maxOf(height, icon.height)
        height += pad * 2
        val bitmap = newBitmap(widthPx, height)
        val canvas = Canvas(bitmap)
        val cy = height / 2f

        var textLeft = 0f
        if (icon != null) {
            canvas.drawBitmap(icon, 0f, cy - icon.height / 2f, null)
            textLeft = icon.width + 6f * density
        }
        val shown = ellipsize(temperature, tempPaint, (widthPx - textLeft - pad).coerceAtLeast(1f))
        val top = cy - textH / 2f
        canvas.drawText(shown.toString(), textLeft, top - tempPaint.fontMetrics.ascent, tempPaint)
        return bitmap
    }

    fun timeRow(
        widthPx: Int,
        spec: WidgetLayoutSpec,
        timeText: String,
        inlineText: String?
    ): Bitmap {
        val timePaint = paint(spec.timeSp, WIDGET_COLOR_PRIMARY, isBold = true)
        val inlinePaint = paint(spec.inlineEventSp, WIDGET_COLOR_SECONDARY, isBold = false)
        val pad = paddingPx()
        val height = maxOf(textHeight(timePaint), textHeight(inlinePaint)).toInt() + pad * 2
        val bitmap = newBitmap(widthPx, height)
        val canvas = Canvas(bitmap)
        val cy = height / 2f

        val timeTop = cy - textHeight(timePaint) / 2f
        canvas.drawText(timeText, 0f, timeTop - timePaint.fontMetrics.ascent, timePaint)
        if (!inlineText.isNullOrEmpty()) {
            val start = timePaint.measureText(timeText) + 7f * density
            val maxWidth = (widthPx - start - pad).coerceAtLeast(1f)
            val shown = ellipsize(inlineText, inlinePaint, maxWidth)
            val top = cy - textHeight(inlinePaint) / 2f
            canvas.drawText(shown.toString(), start, top - inlinePaint.fontMetrics.ascent, inlinePaint)
        }
        return bitmap
    }

    /**
     * Draws one event row: optional icon, then the time label ("All day" or a
     * clock range) in the secondary color, then the event title. [scale]
     * shrinks only the text so all events can fit in the available height.
     * [iconSizePx] keeps the text at the same indent on every row,
     * including rows where [icon] is null.
     */
    fun eventRow(
        widthPx: Int,
        spec: WidgetLayoutSpec,
        icon: Bitmap?,
        iconSizePx: Int,
        label: String?,
        title: String,
        scale: Float = 1f
    ): Bitmap {
        val titlePaint = paint(spec.eventTitleSp * scale, WIDGET_COLOR_PRIMARY, isBold = true)
        val detailPaint = paint(spec.eventTimeSp * scale, WIDGET_COLOR_SECONDARY, isBold = false)
        val pad = paddingPx()
        val height = maxOf(
            textHeight(titlePaint),
            textHeight(detailPaint)
        ).toInt().coerceAtLeast(iconSizePx) + pad * 2
        val bitmap = newBitmap(widthPx, height)
        val canvas = Canvas(bitmap)
        val cy = height / 2f
        val detailTop = cy - textHeight(detailPaint) / 2f

        if (icon != null) {
            val iconTop = cy - iconSizePx / 2f
            canvas.drawBitmap(
                icon,
                null,
                RectF(0f, iconTop, iconSizePx.toFloat(), iconTop + iconSizePx),
                filterPaint
            )
        }
        // The indent uses the fixed notification icon and gap, so it does
        // not change when the widget or the text resizes.
        var textLeft = iconSizePx + WidgetLayouts.NOTIFICATION_GAP_DP * density
        val rightLimit = (widthPx - pad).toFloat()

        if (!label.isNullOrBlank()) {
            val shownLabel = ellipsize(label, detailPaint, (rightLimit - textLeft).coerceAtLeast(1f))
            canvas.drawText(shownLabel.toString(), textLeft, detailTop - detailPaint.fontMetrics.ascent, detailPaint)
            textLeft += detailPaint.measureText(shownLabel, 0, shownLabel.length) +
                WidgetLayouts.NOTIFICATION_GAP_DP * density
        }
        val titleWidth = (rightLimit - textLeft).coerceAtLeast(1f)
        val shown = ellipsize(title, titlePaint, titleWidth)
        val titleTop = cy - textHeight(titlePaint) / 2f
        canvas.drawText(shown.toString(), textLeft, titleTop - titlePaint.fontMetrics.ascent, titlePaint)
        return bitmap
    }

    /** Height of one event row at [scale], without drawing it. */
    fun eventRowHeightPx(spec: WidgetLayoutSpec, icon: Bitmap, scale: Float): Int {
        val titlePaint = paint(spec.eventTitleSp * scale, WIDGET_COLOR_PRIMARY, isBold = true)
        val detailPaint = paint(spec.eventTimeSp * scale, WIDGET_COLOR_SECONDARY, isBold = false)
        val pad = paddingPx()
        return maxOf(
            textHeight(titlePaint),
            textHeight(detailPaint)
        ).toInt().coerceAtLeast(icon.width) + pad * 2
    }

    /**
     * Draws every event row into one bitmap so the widget lists all events in
     * a single ImageView. One calendar icon sits at the start of the first
     * row, and all rows share the same text indent. Rows are stacked with
     * [gapPx] between them.
     */
    fun eventBlock(
        widthPx: Int,
        spec: WidgetLayoutSpec,
        icon: Bitmap,
        rows: List<Pair<String?, String>>,
        scale: Float,
        gapPx: Int
    ): Bitmap {
        // The icon stays at its fixed size; only the text shrinks to fit.
        val iconSizePx = icon.width
        val rowBitmaps = rows.mapIndexed { index, (label, title) ->
            eventRow(
                widthPx = widthPx,
                spec = spec,
                icon = if (index == 0) icon else null,
                iconSizePx = iconSizePx,
                label = label,
                title = title,
                scale = scale
            )
        }
        val totalHeight = rowBitmaps.sumOf { it.height } +
            gapPx * (rowBitmaps.size - 1).coerceAtLeast(0)
        val block = newBitmap(widthPx, totalHeight)
        val canvas = Canvas(block)
        var y = 0f
        for (rowBitmap in rowBitmaps) {
            canvas.drawBitmap(rowBitmap, 0f, y, null)
            y += rowBitmap.height + gapPx
        }
        return block
    }

    fun contextRow(
        widthPx: Int,
        spec: WidgetLayoutSpec,
        icon: Bitmap,
        text: String,
        color: Int
    ): Bitmap {
        val textPaint = paint(spec.contextSp, color, isBold = false)
        val pad = paddingPx()
        val height = maxOf(textHeight(textPaint).toInt(), icon.height) + pad * 2
        val bitmap = newBitmap(widthPx, height)
        val canvas = Canvas(bitmap)
        val cy = height / 2f

        canvas.drawBitmap(icon, 0f, cy - icon.height / 2f, null)
        val textLeft = icon.width + WidgetLayouts.NOTIFICATION_GAP_DP * density
        val shown = ellipsize(text, textPaint, (widthPx - textLeft - pad).coerceAtLeast(1f))
        val top = cy - textHeight(textPaint) / 2f
        canvas.drawText(shown.toString(), textLeft, top - textPaint.fontMetrics.ascent, textPaint)
        return bitmap
    }

    private fun paint(sizeSp: Float, color: Int, isBold: Boolean): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (isBold) bold else regular
            textSize = sizeSp * scaledDensity
            this.color = color
            setShadowLayer(3f * density, 0f, 1f * density, SHADOW_COLOR)
        }

    private fun textHeight(paint: Paint): Float =
        paint.fontMetrics.descent - paint.fontMetrics.ascent

    /** Room above and below the text so the soft shadow is not clipped. */
    private fun paddingPx(): Int = ceil(2f * density).toInt().coerceAtLeast(1)

    private fun newBitmap(width: Int, height: Int): Bitmap =
        Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)

    private fun ellipsize(text: CharSequence, paint: TextPaint, maxWidth: Float): CharSequence {
        if (maxWidth <= 0f) return ""
        if (paint.measureText(text, 0, text.length) <= maxWidth) return text
        return TextUtils.ellipsize(text, TextPaint(paint), maxWidth, TextUtils.TruncateAt.END)
    }

    private companion object {
        const val SHADOW_COLOR = 0x66000000
    }
}
