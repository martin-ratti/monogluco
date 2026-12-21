package com.monogluco.app.presentation.history

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.monogluco.app.domain.model.GlucoseChartPoint
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.usecase.UnitsFormatter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

internal object HistoryPdfChartRenderer {

    private val chartDateFormatter = DateTimeFormatter.ofPattern("dd/MM")
    private val chartTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun drawKpiCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        caption: String,
        valueColor: Int,
        fillPaint: Paint,
        borderPaint: Paint,
        surfaceColor: Int,
        labelPaint: Paint,
        valuePaint: Paint,
        captionPaint: Paint
    ) {
        val rect = RectF(left, top, left + width, top + height)
        fillPaint.color = surfaceColor
        canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

        canvas.drawText(label, left + 9f, top + 12.5f, labelPaint)
        valuePaint.color = valueColor
        canvas.drawText(value, left + 9f, top + 28.5f, valuePaint)
        canvas.drawText(caption, left + 9f, top + 40f, captionPaint)
    }

    fun drawTirLegend(
        canvas: Canvas,
        left: Float,
        right: Float,
        baselineY: Float,
        stats: HistoryStats,
        redColor: Int,
        greenColor: Int,
        highColor: Int,
        fillPaint: Paint,
        textPaint: Paint
    ) {
        var cursorX = left
        val items = listOf(
            Triple(redColor, "Bajas: ${stats.lowPercent}% (${stats.lowCount})", 8f),
            Triple(greenColor, "En rango: ${stats.inRangePercent}% (${stats.inRangeCount})", 8f),
            Triple(highColor, "Altas: ${stats.highPercent}% (${stats.highCount})", 8f)
        )
        textPaint.textAlign = Paint.Align.LEFT
        items.forEach { (dotColor, label, gap) ->
            fillPaint.color = dotColor
            canvas.drawCircle(cursorX + 3.5f, baselineY - 3f, 3.5f, fillPaint)
            cursorX += 10f
            canvas.drawText(label, cursorX, baselineY, textPaint)
            cursorX += textPaint.measureText(label) + gap + 6f
        }

        val rightPaint = Paint(textPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Insulina total: ${UnitsFormatter.format(stats.totalAppliedUnits)} U",
            right,
            baselineY,
            rightPaint
        )
    }

    fun drawPdfGlucoseChart(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        points: List<GlucoseChartPoint>,
        normalMin: Int,
        normalMax: Int,
        averageGlucose: Int,
        zone: ZoneId,
        cardBg: Int,
        borderPaint: Paint,
        greenColor: Int,
        redColor: Int,
        berryColor: Int,
        inkPrimary: Int,
        inkSecondary: Int
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val rect = RectF(left, top, left + width, top + height)
        fillPaint.color = cardBg
        canvas.drawRoundRect(rect, 9f, 9f, fillPaint)
        canvas.drawRoundRect(rect, 9f, 9f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 8f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Evolución de glucemia (últimos ${points.size} controles)", left + 10f, top + 14f, titlePaint)
        canvas.drawText("Banda verde: $normalMin–$normalMax mg/dL · Prom: $averageGlucose", left + width - 10f, top + 14f, metaPaint)

        val rawMin = minOf(points.minOf { it.glucoseMgDl }, normalMin - 20).coerceAtLeast(30)
        val rawMax = maxOf(points.maxOf { it.glucoseMgDl }, normalMax + 40)
        val minVal = (rawMin / 10) * 10
        val maxVal = ((rawMax + 9) / 10) * 10
        val span = (maxVal - minVal).coerceAtLeast(40).toFloat()

        val plotLeft = left + 34f
        val plotRight = left + width - 14f
        val plotTop = top + 24f
        val plotBottom = top + height - 20f
        val plotW = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotH = (plotBottom - plotTop).coerceAtLeast(1f)

        fun yFor(glucose: Int): Float {
            val norm = ((glucose - minVal).toFloat() / span).coerceIn(0f, 1f)
            return plotTop + plotH * (1f - norm)
        }

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 120, 80, 100)
            strokeWidth = 0.6f
        }
        canvas.drawLine(plotLeft, yFor(maxVal), plotRight, yFor(maxVal), gridPaint)
        canvas.drawLine(plotLeft, yFor(minVal), plotRight, yFor(minVal), gridPaint)

        // Banda de rango normal
        val topNormY = yFor(normalMax)
        val botNormY = yFor(normalMin)
        fillPaint.color = Color.argb(34, 15, 138, 95)
        canvas.drawRect(plotLeft, topNormY, plotRight, botNormY, fillPaint)

        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 15, 138, 95)
            strokeWidth = 0.9f
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        canvas.drawLine(plotLeft, topNormY, plotRight, topNormY, guidePaint)
        canvas.drawLine(plotLeft, botNormY, plotRight, botNormY, guidePaint)

        // Línea de promedio del período
        val avgY = yFor(averageGlucose)
        val avgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 136, 14, 79)
            strokeWidth = 0.9f
            pathEffect = DashPathEffect(floatArrayOf(2.5f, 2.5f), 0f)
        }
        canvas.drawLine(plotLeft, avgY, plotRight, avgY, avgPaint)

        // Etiquetas Y alineadas exactamente con yFor() y sin superposición
        val axisLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 7.2f
            textAlign = Paint.Align.RIGHT
        }
        val normLabelPaint = Paint(axisLabelPaint).apply {
            color = greenColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        fun drawYTick(value: Int, paint: Paint) {
            val tickY = (yFor(value) + 2.5f).coerceIn(plotTop + 4f, plotBottom + 2f)
            canvas.drawText("$value", plotLeft - 5f, tickY, paint)
        }
        drawYTick(normalMax, normLabelPaint)
        drawYTick(normalMin, normLabelPaint)
        if (abs(yFor(maxVal) - topNormY) >= 10f) drawYTick(maxVal, axisLabelPaint)
        if (abs(yFor(minVal) - botNormY) >= 10f) drawYTick(minVal, axisLabelPaint)

        // Coordenadas y curva Bezier suave sin overshoot
        val stepX = if (points.size > 1) plotW / (points.size - 1) else 0f
        val xs = FloatArray(points.size) { idx -> plotLeft + idx * stepX }
        val ys = FloatArray(points.size) { idx -> yFor(points[idx].glucoseMgDl) }

        val curvePath = Path()
        val areaPath = Path()
        curvePath.moveTo(xs[0], ys[0])
        areaPath.moveTo(xs[0], plotBottom)
        areaPath.lineTo(xs[0], ys[0])
        for (i in 1 until points.size) {
            val midX = (xs[i - 1] + xs[i]) / 2f
            curvePath.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i])
            areaPath.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i])
        }
        areaPath.lineTo(xs.last(), plotBottom)
        areaPath.close()

        fillPaint.color = Color.argb(24, 216, 27, 96)
        canvas.drawPath(areaPath, fillPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = berryColor
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(curvePath, linePaint)

        val haloRadius = if (points.size > 22) 2.9f else 3.6f
        val dotRadius = if (points.size > 22) 2.0f else 2.5f
        for (i in points.indices) {
            fillPaint.color = Color.WHITE
            canvas.drawCircle(xs[i], ys[i], haloRadius, fillPaint)
            val g = points[i].glucoseMgDl
            fillPaint.color = when {
                g < normalMin -> redColor
                g <= normalMax -> greenColor
                else -> berryColor
            }
            canvas.drawCircle(xs[i], ys[i], dotRadius, fillPaint)
        }

        // Etiquetas del eje X (inicio, medio, fin)
        val firstZdt = Instant.ofEpochMilli(points.first().timestampEpochMillis).atZone(zone)
        val lastZdt = Instant.ofEpochMilli(points.last().timestampEpochMillis).atZone(zone)
        val xFmt = if (firstZdt.toLocalDate() == lastZdt.toLocalDate()) chartTimeFormatter else chartDateFormatter
        val xLabelY = top + height - 6f
        val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 7.2f
        }
        xPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(firstZdt.format(xFmt), plotLeft, xLabelY, xPaint)

        xPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(lastZdt.format(xFmt), plotRight, xLabelY, xPaint)

        if (points.size >= 5) {
            val midZdt = Instant.ofEpochMilli(points[points.size / 2].timestampEpochMillis).atZone(zone)
            xPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(midZdt.format(xFmt), (plotLeft + plotRight) / 2f, xLabelY, xPaint)
        }
    }

    fun drawVectorTrendArrow(
        canvas: Canvas,
        trend: GlucoseTrend,
        centerX: Float,
        centerY: Float,
        halfSize: Float,
        paint: Paint
    ) {
        val diag = halfSize * 0.78f
        val (dx, dy) = when (trend) {
            GlucoseTrend.RISING_FAST -> 0f to -halfSize
            GlucoseTrend.RISING -> diag to -diag
            GlucoseTrend.STABLE -> halfSize to 0f
            GlucoseTrend.FALLING -> diag to diag
            GlucoseTrend.FALLING_FAST -> 0f to halfSize
        }
        val startX = centerX - dx
        val startY = centerY - dy
        val endX = centerX + dx
        val endY = centerY + dy
        canvas.drawLine(startX, startY, endX, endY, paint)

        val len = kotlin.math.hypot((endX - startX).toDouble(), (endY - startY).toDouble()).toFloat().coerceAtLeast(1f)
        val ux = (endX - startX) / len
        val uy = (endY - startY) / len
        val head = halfSize * 0.65f
        val leftX = endX - ux * head - uy * head * 0.7f
        val leftY = endY - uy * head + ux * head * 0.7f
        val rightX = endX - ux * head + uy * head * 0.7f
        val rightY = endY - uy * head - ux * head * 0.7f
        canvas.drawLine(endX, endY, leftX, leftY, paint)
        canvas.drawLine(endX, endY, rightX, rightY, paint)
    }

    fun wrapTextByWidth(text: String, paint: Paint, maxWidth: Float): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (paint.measureText(trimmed) <= maxWidth) return listOf(trimmed)

        val result = mutableListOf<String>()
        val words = trimmed.split(Regex("\\s+"))
        val current = StringBuilder()

        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current.clear()
                current.append(candidate)
            } else {
                if (current.isNotEmpty()) {
                    result.add(current.toString())
                    current.clear()
                }
                if (paint.measureText(word) <= maxWidth) {
                    current.append(word)
                } else {
                    var slice = word
                    while (slice.isNotEmpty()) {
                        var cut = slice.length
                        while (cut > 1 && paint.measureText(slice.substring(0, cut)) > maxWidth) {
                            cut--
                        }
                        result.add(slice.substring(0, cut))
                        slice = slice.substring(cut)
                    }
                }
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }
}
