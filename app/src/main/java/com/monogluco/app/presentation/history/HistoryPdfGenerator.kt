package com.monogluco.app.presentation.history

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.usecase.UnitsFormatter
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal object HistoryPdfGenerator {

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val tableDateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm")
    val fileStampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    private enum class GlucoseRangeStatus { LOW, IN_RANGE, HIGH }

    private data class PreparedTableRow(
        val dateStr: String,
        val glucoseText: String,
        val trend: GlucoseTrend?,
        val status: GlucoseRangeStatus,
        val appliedText: String,
        val doseBreakdown: String,
        val mealLines: List<String>,
        val noteLines: List<String>,
        val height: Float
    )

    fun generatePdfFile(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter,
        lastBasalTimestamp: Long?
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        HistoryReportExporter.purgeStaleReports(reportsDir)
        val stamp = LocalDateTime.now().format(fileStampFormatter)
        val pdfFile = File(reportsDir, "MonoGluco_Reporte_$stamp.pdf")

        val document = PdfDocument()
        try {
            val pageWidth = 595f
            val pageHeight = 842f
            val margin = 36f
            val rightEdge = pageWidth - margin
            val contentWidth = rightEdge - margin
            val footerLineY = pageHeight - margin - 14f
            val footerTextY = pageHeight - margin - 2f
            val contentBottomY = footerLineY - 8f

            // Colores clínicos armónicos con MonoGluco
            val berryDark = Color.rgb(136, 14, 79)
            val berryAccent = Color.rgb(216, 27, 96)
            val roseBannerBg = Color.rgb(252, 228, 236)
            val roseHeaderBg = Color.rgb(248, 232, 239)
            val roseBorder = Color.rgb(235, 198, 214)
            val zebraBg = Color.rgb(252, 247, 250)
            val cardSurface = Color.rgb(255, 251, 253)
            val inkPrimary = Color.rgb(43, 23, 33)
            val inkSecondary = Color.rgb(98, 72, 85)

            val greenText = Color.rgb(15, 138, 95)
            val greenContainer = Color.rgb(220, 252, 231)
            val amberText = Color.rgb(180, 83, 9)
            val redText = Color.rgb(220, 38, 38)
            val redContainer = Color.rgb(254, 226, 226)
            val highContainer = Color.rgb(252, 231, 243)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = berryDark
                textSize = 15.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val periodBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = berryDark
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 9f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkPrimary
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 7.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkPrimary
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = berryDark
                textSize = 8.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkPrimary
                textSize = 8.8f
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkPrimary
                textSize = 9.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 7.8f
            }
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = berryDark
                textSize = 8.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 7.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 7.8f
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = roseBorder
                strokeWidth = 0.9f
            }
            val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            // Calculamos la altura del resumen de página 1 antes de empezar para paginar con exactitud "Página X de N"
            val zone = ZoneId.systemDefault()
            val generatedAt = LocalDateTime.now().format(dateTimeFormatter)
            val paramLines = HistoryPdfChartRenderer.wrapTextByWidth(HistoryReportExporter.buildParametersSummaryText(params), subtitlePaint, contentWidth)
            val hasBasal = lastBasalTimestamp != null
            val bannerHeight = if (hasBasal) 56f else 44f
            val hasChart = stats.chartPoints.size >= 2
            val activePatterns = stats.momentPatterns.filter { it.count > 0 }
            val hasPatterns = activePatterns.isNotEmpty()

            // Altura acumulada del bloque superior en página 1:
            var page1SummaryEndY = margin + bannerHeight + 10f
            page1SummaryEndY += (paramLines.size * 11.5f) + 10f
            page1SummaryEndY += 46f + 12f // 4 tarjetas KPI
            page1SummaryEndY += 28f + 10f // Barra TIR + leyenda
            if (hasChart) {
                page1SummaryEndY += 120f + 12f
            }
            if (hasPatterns) {
                page1SummaryEndY += 14f + 46f + 12f
            }
            page1SummaryEndY += 16f // título de tabla

            // Columnas de la tabla (total = 523 pt)
            val colDateX = margin + 4f
            val colGlucoseX = margin + 84f
            val colStatusX = margin + 158f
            val colStatusW = 54f
            val colDoseX = margin + 220f
            val colDetailX = margin + 306f
            val detailWidth = rightEdge - colDetailX - 4f
            val tableHeaderHeight = 20f

            val preparedRows = records.map { rec ->
                val dateStr = Instant.ofEpochMilli(rec.timestampEpochMillis)
                    .atZone(zone)
                    .format(tableDateTimeFormatter)
                val status = when {
                    rec.glucoseMgDl < params.normalRangeMinMgDl -> GlucoseRangeStatus.LOW
                    rec.glucoseMgDl <= params.normalRangeMaxMgDl -> GlucoseRangeStatus.IN_RANGE
                    else -> GlucoseRangeStatus.HIGH
                }
                val appliedText = "${UnitsFormatter.format(rec.appliedUnits)} U"
                val breakdown = HistoryReportExporter.buildDoseBreakdownLabel(rec)
                val mealLines = HistoryPdfChartRenderer.wrapTextByWidth(rec.mealSummary, bodyPaint, detailWidth)
                val noteLines = if (rec.note.isNotBlank()) {
                    HistoryPdfChartRenderer.wrapTextByWidth("Nota: ${rec.note}", notePaint, detailWidth)
                } else {
                    emptyList()
                }
                val doseLinesCount = if (breakdown.isNotEmpty()) 2 else 1
                val detailLinesCount = maxOf(1, mealLines.size + noteLines.size)
                val contentLines = maxOf(doseLinesCount, detailLinesCount)
                val rowHeight = maxOf(22f, (contentLines * 11.5f) + 8f)
                PreparedTableRow(
                    dateStr = dateStr,
                    glucoseText = "${rec.glucoseMgDl}",
                    trend = rec.glucoseTrend,
                    status = status,
                    appliedText = appliedText,
                    doseBreakdown = breakdown,
                    mealLines = mealLines,
                    noteLines = noteLines,
                    height = rowHeight
                )
            }

            // Pre-paginamos las filas para conocer totalPages exacto
            val pagesOfRows = mutableListOf<List<PreparedTableRow>>()
            var currentPageRows = mutableListOf<PreparedTableRow>()
            var cursorY = page1SummaryEndY
            var tableHeaderOnCurrentPage = false

            if (preparedRows.isEmpty()) {
                pagesOfRows.add(emptyList())
            } else {
                preparedRows.forEach { row ->
                    val neededWithHeader = if (!tableHeaderOnCurrentPage) tableHeaderHeight + row.height else row.height
                    if (cursorY + neededWithHeader > contentBottomY) {
                        pagesOfRows.add(currentPageRows)
                        currentPageRows = mutableListOf()
                        cursorY = margin + tableHeaderHeight
                        tableHeaderOnCurrentPage = true
                    } else if (!tableHeaderOnCurrentPage) {
                        cursorY += tableHeaderHeight
                        tableHeaderOnCurrentPage = true
                    }
                    currentPageRows.add(row)
                    cursorY += row.height
                }
                pagesOfRows.add(currentPageRows)
            }
            val totalPages = maxOf(1, pagesOfRows.size)

            fun drawFooter(canvas: Canvas, pageNumber: Int) {
                canvas.drawLine(margin, footerLineY, rightEdge, footerLineY, borderPaint)
                footerPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "MonoGluco · Herramienta personal de apoyo. No reemplaza la indicación médica.",
                    margin,
                    footerTextY,
                    footerPaint
                )
                footerPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    "Página $pageNumber de $totalPages",
                    rightEdge,
                    footerTextY,
                    footerPaint
                )
            }

            fun drawTableHeader(canvas: Canvas, topY: Float): Float {
                fillPaint.color = roseHeaderBg
                canvas.drawRoundRect(
                    RectF(margin, topY, rightEdge, topY + tableHeaderHeight),
                    5f,
                    5f,
                    fillPaint
                )
                val textY = topY + 13.5f
                canvas.drawText("Fecha y hora", colDateX, textY, tableHeaderPaint)
                canvas.drawText("Glucemia", colGlucoseX, textY, tableHeaderPaint)
                canvas.drawText("Estado", colStatusX + 4f, textY, tableHeaderPaint)
                canvas.drawText("Dosis", colDoseX, textY, tableHeaderPaint)
                canvas.drawText("Detalle / Comida y Nota", colDetailX, textY, tableHeaderPaint)
                return topY + tableHeaderHeight
            }

            // Renderizamos página 1 (resumen clínico + vector chart + primera parte de tabla)
            var pageNumber = 1
            var page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageNumber).create()
            )
            var canvas = page.canvas
            var y = margin

            // 1. Banner encabezado
            fillPaint.color = roseBannerBg
            canvas.drawRoundRect(RectF(margin, y, rightEdge, y + bannerHeight), 10f, 10f, fillPaint)
            fillPaint.color = berryAccent
            canvas.drawRoundRect(RectF(margin, y, margin + 5f, y + bannerHeight), 3f, 3f, fillPaint)

            canvas.drawText("MonoGluco — Reporte Clínico", margin + 14f, y + 19f, titlePaint)
            canvas.drawText("Período: ${period.label}", rightEdge - 12f, y + 18f, periodBadgePaint)

            val patientPrefix = params.patientName.trim()
                .takeIf { it.isNotEmpty() }
                ?.let { "Paciente: $it  ·  " }
                .orEmpty()
            canvas.drawText("${patientPrefix}Generado: $generatedAt", margin + 14f, y + 34f, subtitlePaint)
            if (lastBasalTimestamp != null) {
                val basalStr = Instant.ofEpochMilli(lastBasalTimestamp).atZone(zone).format(dateTimeFormatter)
                canvas.drawText("Última insulina lenta (basal): $basalStr", margin + 14f, y + 47f, subtitlePaint)
            }
            y += bannerHeight + 10f

            // 2. Parámetros configurados (con ajuste automático de ancho)
            paramLines.forEach { line ->
                canvas.drawText(line, margin, y + 8f, subtitlePaint)
                y += 11.5f
            }
            y += 10f

            // 3. Cuatro tarjetas KPI
            val kpiGap = 8f
            val kpiCardW = (contentWidth - (kpiGap * 3)) / 4f
            val kpiCardH = 46f

            HistoryPdfChartRenderer.drawKpiCard(
                canvas = canvas,
                left = margin,
                top = y,
                width = kpiCardW,
                height = kpiCardH,
                label = "PROMEDIO",
                value = "${stats.averageGlucoseMgDl} mg/dL",
                caption = "${stats.totalControls} controles",
                valueColor = inkPrimary,
                fillPaint = fillPaint,
                borderPaint = borderPaint,
                surfaceColor = cardSurface,
                labelPaint = kpiLabelPaint,
                valuePaint = kpiValuePaint,
                captionPaint = mutedPaint
            )

            HistoryPdfChartRenderer.drawKpiCard(
                canvas = canvas,
                left = margin + kpiCardW + kpiGap,
                top = y,
                width = kpiCardW,
                height = kpiCardH,
                label = "EN RANGO",
                value = "${stats.inRangePercent}%",
                caption = "${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl} mg/dL",
                valueColor = greenText,
                fillPaint = fillPaint,
                borderPaint = borderPaint,
                surfaceColor = cardSurface,
                labelPaint = kpiLabelPaint,
                valuePaint = kpiValuePaint,
                captionPaint = mutedPaint
            )

            val gmiValue = stats.estimatedGmiPercent?.let { HistoryReportExporter.formatGmi(it) } ?: "—"
            val gmiCaption = if (stats.estimatedGmiPercent != null) "fórmula Bergenstal" else "requiere ≥14 ctrl"
            HistoryPdfChartRenderer.drawKpiCard(
                canvas = canvas,
                left = margin + (kpiCardW + kpiGap) * 2f,
                top = y,
                width = kpiCardW,
                height = kpiCardH,
                label = "HbA1c EST. (GMI)",
                value = gmiValue,
                caption = gmiCaption,
                valueColor = berryDark,
                fillPaint = fillPaint,
                borderPaint = borderPaint,
                surfaceColor = cardSurface,
                labelPaint = kpiLabelPaint,
                valuePaint = kpiValuePaint,
                captionPaint = mutedPaint
            )

            val cvValue = stats.glucoseCvPercent?.let { "$it%" } ?: "—"
            val cvColor = when {
                stats.glucoseCvPercent == null -> inkSecondary
                stats.glucoseCvPercent <= 36 -> greenText
                else -> amberText
            }
            val cvCaption = stats.glucoseStdDevMgDl?.let { "DE ±$it mg/dL" } ?: "requiere ≥3 ctrl"
            HistoryPdfChartRenderer.drawKpiCard(
                canvas = canvas,
                left = margin + (kpiCardW + kpiGap) * 3f,
                top = y,
                width = kpiCardW,
                height = kpiCardH,
                label = "VARIABILIDAD (CV)",
                value = cvValue,
                caption = cvCaption,
                valueColor = cvColor,
                fillPaint = fillPaint,
                borderPaint = borderPaint,
                surfaceColor = cardSurface,
                labelPaint = kpiLabelPaint,
                valuePaint = kpiValuePaint,
                captionPaint = mutedPaint
            )
            y += kpiCardH + 12f

            // 4. Barra TIR tricolor + leyenda
            val barH = 10f
            val totalPctSum = (stats.lowPercent + stats.inRangePercent + stats.highPercent).coerceAtLeast(1)
            val lowW = (contentWidth * stats.lowPercent) / totalPctSum
            val inRangeW = (contentWidth * stats.inRangePercent) / totalPctSum
            val highW = contentWidth - lowW - inRangeW
            canvas.save()
            val barClip = Path().apply {
                addRoundRect(RectF(margin, y, rightEdge, y + barH), barH / 2f, barH / 2f, Path.Direction.CW)
            }
            canvas.clipPath(barClip)
            var barX = margin
            if (lowW > 0f) {
                fillPaint.color = redText
                canvas.drawRect(barX, y, barX + lowW, y + barH, fillPaint)
                barX += lowW
            }
            if (inRangeW > 0f) {
                fillPaint.color = greenText
                canvas.drawRect(barX, y, barX + inRangeW, y + barH, fillPaint)
                barX += inRangeW
            }
            if (highW > 0f) {
                fillPaint.color = berryAccent
                canvas.drawRect(barX, y, rightEdge, y + barH, fillPaint)
            }
            canvas.restore()
            y += barH + 12f

            HistoryPdfChartRenderer.drawTirLegend(
                canvas = canvas,
                left = margin,
                right = rightEdge,
                baselineY = y,
                stats = stats,
                redColor = redText,
                greenColor = greenText,
                highColor = berryAccent,
                fillPaint = fillPaint,
                textPaint = subtitlePaint
            )
            y += 16f

            // 5. Gráfico vectorial de evolución de glucemia
            if (hasChart) {
                val chartH = 120f
                HistoryPdfChartRenderer.drawPdfGlucoseChart(
                    canvas = canvas,
                    left = margin,
                    top = y,
                    width = contentWidth,
                    height = chartH,
                    points = stats.chartPoints,
                    normalMin = params.normalRangeMinMgDl,
                    normalMax = params.normalRangeMaxMgDl,
                    averageGlucose = stats.averageGlucoseMgDl,
                    zone = zone,
                    cardBg = cardSurface,
                    borderPaint = borderPaint,
                    greenColor = greenText,
                    redColor = redText,
                    berryColor = berryAccent,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary
                )
                y += chartH + 12f
            }

            // 6. Patrones por momento del día en 4 tarjetas alineadas
            if (hasPatterns) {
                canvas.drawText("Patrones por momento del día", margin, y + 9f, sectionPaint)
                y += 14f
                val patGap = 8f
                val patW = (contentWidth - patGap * 3) / 4f
                val patH = 46f
                stats.momentPatterns.forEachIndexed { idx, p ->
                    val cardLeft = margin + idx * (patW + patGap)
                    fillPaint.color = cardSurface
                    val rect = RectF(cardLeft, y, cardLeft + patW, y + patH)
                    canvas.drawRoundRect(rect, 7f, 7f, fillPaint)
                    canvas.drawRoundRect(rect, 7f, 7f, borderPaint)

                    val shortHours = when (p.moment) {
                        com.monogluco.app.domain.model.HistoryDayMoment.EARLY_MORNING -> "00–06h"
                        com.monogluco.app.domain.model.HistoryDayMoment.MORNING -> "06–12h"
                        com.monogluco.app.domain.model.HistoryDayMoment.AFTERNOON -> "12–19h"
                        com.monogluco.app.domain.model.HistoryDayMoment.NIGHT -> "19–00h"
                    }
                    canvas.drawText("${p.moment.label} · $shortHours", cardLeft + 7f, y + 12f, mutedPaint)
                    if (p.count == 0) {
                        canvas.drawText("Sin datos", cardLeft + 7f, y + 29f, subtitlePaint)
                    } else {
                        val tone = when {
                            p.averageGlucoseMgDl < params.normalRangeMinMgDl -> redText
                            p.averageGlucoseMgDl <= params.normalRangeMaxMgDl -> greenText
                            else -> berryAccent
                        }
                        val patAvgPaint = Paint(bodyBoldPaint).apply { color = tone; textSize = 10.5f }
                        canvas.drawText("${p.averageGlucoseMgDl} mg/dL", cardLeft + 7f, y + 27f, patAvgPaint)
                        canvas.drawText("${p.inRangePercent}% rango · n=${p.count}", cardLeft + 7f, y + 39f, mutedPaint)
                    }
                }
                y += patH + 12f
            }

            // 7. Sección de tabla detallada
            canvas.drawText("Detalle de controles registrados", margin, y + 10f, sectionPaint)
            y += 16f

            pagesOfRows.forEachIndexed { pageIndex, rows ->
                if (pageIndex > 0) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(
                        PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageNumber).create()
                    )
                    canvas = page.canvas
                    y = margin
                }

                if (rows.isEmpty()) {
                    canvas.drawText("Sin controles registrados en este período.", margin, y + 14f, subtitlePaint)
                } else {
                    y = drawTableHeader(canvas, y)
                    rows.forEachIndexed { rowIdx, row ->
                        if (rowIdx % 2 == 1) {
                            fillPaint.color = zebraBg
                            canvas.drawRect(margin, y, rightEdge, y + row.height, fillPaint)
                        }

                        val rowTextY = y + 13.5f
                        canvas.drawText(row.dateStr, colDateX, rowTextY, bodyPaint)
                        canvas.drawText(row.glucoseText, colGlucoseX, rowTextY, bodyBoldPaint)

                        val trendColor = when (row.status) {
                            GlucoseRangeStatus.LOW -> redText
                            GlucoseRangeStatus.IN_RANGE -> greenText
                            GlucoseRangeStatus.HIGH -> berryAccent
                        }
                        row.trend?.let { trend ->
                            val numWidth = bodyBoldPaint.measureText(row.glucoseText)
                            arrowPaint.color = trendColor
                            HistoryPdfChartRenderer.drawVectorTrendArrow(
                                canvas = canvas,
                                trend = trend,
                                centerX = colGlucoseX + numWidth + 10f,
                                centerY = rowTextY - 3f,
                                halfSize = 3.8f,
                                paint = arrowPaint
                            )
                        }

                        // Píldora de estado
                        val (pillBg, pillFg, pillLabel) = when (row.status) {
                            GlucoseRangeStatus.LOW -> Triple(redContainer, redText, "Baja")
                            GlucoseRangeStatus.IN_RANGE -> Triple(greenContainer, greenText, "En rango")
                            GlucoseRangeStatus.HIGH -> Triple(highContainer, berryAccent, "Alta")
                        }
                        fillPaint.color = pillBg
                        canvas.drawRoundRect(
                            RectF(colStatusX, y + 4f, colStatusX + colStatusW, y + 17.5f),
                            6.5f,
                            6.5f,
                            fillPaint
                        )
                        pillTextPaint.color = pillFg
                        canvas.drawText(pillLabel, colStatusX + (colStatusW / 2f), y + 13.5f, pillTextPaint)

                        // Dosis + desglose
                        canvas.drawText(row.appliedText, colDoseX, rowTextY, bodyBoldPaint)
                        if (row.doseBreakdown.isNotEmpty()) {
                            canvas.drawText(row.doseBreakdown, colDoseX, rowTextY + 10.5f, mutedPaint)
                        }

                        // Comida + nota
                        var detailY = rowTextY
                        row.mealLines.forEach { line ->
                            canvas.drawText(line, colDetailX, detailY, bodyPaint)
                            detailY += 11.5f
                        }
                        row.noteLines.forEach { line ->
                            canvas.drawText(line, colDetailX, detailY, notePaint)
                            detailY += 11.5f
                        }

                        y += row.height
                        canvas.drawLine(margin, y, rightEdge, y, borderPaint.apply { strokeWidth = 0.5f })
                        borderPaint.strokeWidth = 0.9f
                    }
                }
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
        return pdfFile
    }
}
