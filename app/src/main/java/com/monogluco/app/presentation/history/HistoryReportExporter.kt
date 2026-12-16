package com.monogluco.app.presentation.history

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseChartPoint
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.usecase.UnitsFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class NoPdfViewerException : Exception("No se encontró una aplicación para abrir archivos PDF.")

object HistoryReportExporter {

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val tableDateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm")
    private val chartDateFormatter = DateTimeFormatter.ofPattern("dd/MM")
    private val chartTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    suspend fun sharePdfReport(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter,
        lastBasalTimestamp: Long? = null,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ): Result<Unit> = try {
        val pdfFile = withContext(ioDispatcher) {
            generatePdfFile(context, records, stats, params, period, lastBasalTimestamp)
        }
        withContext(mainDispatcher) {
            shareFile(context, pdfFile, "application/pdf", "Compartir reporte PDF")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun openPdfReport(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter,
        lastBasalTimestamp: Long? = null,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ): Result<Unit> = try {
        val pdfFile = withContext(ioDispatcher) {
            generatePdfFile(context, records, stats, params, period, lastBasalTimestamp)
        }
        withContext(mainDispatcher) {
            openPdfFile(context, pdfFile)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoPdfViewerException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createPdfForPreview(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter,
        lastBasalTimestamp: Long? = null,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> = try {
        val pdfFile = withContext(ioDispatcher) {
            generatePdfFile(context, records, stats, params, period, lastBasalTimestamp)
        }
        Result.success(pdfFile)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun shareExistingPdf(context: Context, pdfFile: File): Result<Unit> = runCatching {
        shareFile(context, pdfFile, "application/pdf", "Compartir reporte PDF")
    }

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

    private fun generatePdfFile(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter,
        lastBasalTimestamp: Long?
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        purgeStaleReports(reportsDir)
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
            val paramLines = wrapTextByWidth(buildParametersSummaryText(params), subtitlePaint, contentWidth)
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
                val breakdown = buildDoseBreakdownLabel(rec)
                val mealLines = wrapTextByWidth(rec.mealSummary, bodyPaint, detailWidth)
                val noteLines = if (rec.note.isNotBlank()) {
                    wrapTextByWidth("Nota: ${rec.note}", notePaint, detailWidth)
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

            drawKpiCard(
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

            drawKpiCard(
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

            val gmiValue = stats.estimatedGmiPercent?.let { formatGmi(it) } ?: "—"
            val gmiCaption = if (stats.estimatedGmiPercent != null) "fórmula Bergenstal" else "requiere ≥14 ctrl"
            drawKpiCard(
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
            drawKpiCard(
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

            drawTirLegend(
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
                drawPdfGlucoseChart(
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
                            drawVectorTrendArrow(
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

    private fun drawKpiCard(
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

    private fun drawTirLegend(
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

    private fun drawPdfGlucoseChart(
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

    private fun drawVectorTrendArrow(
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

    internal fun buildParametersSummaryText(params: InsulinParameters): String {
        val scheme = if (params.useTimeSlotParameters) {
            "Franjas: Mañana -${params.morningIsf}/${params.morningCarbRatio}g · Tarde -${params.afternoonIsf}/${params.afternoonCarbRatio}g · Noche -${params.nightIsf}/${params.nightCarbRatio}g"
        } else {
            "1 U = -${params.sensitivityFactorMgDlPerUnit} mg/dL o ${params.carbRatioGramsPerUnit} g carb"
        }
        val iobStr = if (params.activeInsulinEnabled) "IOB activa (${UnitsFormatter.format(params.activeInsulinDurationHours)} h)" else "IOB desactivada"
        val trendStr = if (params.trendAdjustmentEnabled) "Flecha: ajusta dosis" else "Flecha: solo consejos"
        return "Rango normal: ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl} mg/dL  ·  Objetivo: ${params.targetGlucoseMgDl} mg/dL  ·  $scheme  ·  Lapicera: ${params.penStepUnits.label}  ·  $iobStr  ·  $trendStr"
    }

    internal fun buildDoseBreakdownLabel(record: DoseRecord): String {
        val parts = mutableListOf<String>()
        if (record.correctionUnits > 0.005) {
            parts.add("Corr ${UnitsFormatter.format(record.correctionUnits)}")
        }
        if (record.mealUnits > 0.005) {
            parts.add("Com ${UnitsFormatter.format(record.mealUnits)}")
        }
        if (record.hadExerciseAdjustment) {
            parts.add("Act. física")
        }
        return parts.joinToString(" · ")
    }

    internal fun formatGmi(gmiPercent: Double): String =
        String.format(Locale.US, "%.1f%%", gmiPercent)

    private fun wrapTextByWidth(text: String, paint: Paint, maxWidth: Float): List<String> {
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

    suspend fun shareCsvReport(
        context: Context,
        records: List<DoseRecord>,
        params: InsulinParameters,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ): Result<Unit> = try {
        val csvFile = withContext(ioDispatcher) {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            purgeStaleReports(reportsDir)
            val stamp = LocalDateTime.now().format(fileStampFormatter)
            val file = File(reportsDir, "MonoGluco_Historial_$stamp.csv")

            val builder = StringBuilder()
            // UTF-8 BOM para que Excel en Windows respete acentos y caracteres especiales
            builder.append('\uFEFF')
            builder.appendLine("FechaHora,Glucemia_mg_dL,Tendencia,Estado,Correccion_U,Comida_U,Aplicadas_U,ActividadFisica,Detalle,Nota")
            records.forEach { rec ->
                val dateStr = Instant.ofEpochMilli(rec.timestampEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(dateTimeFormatter)
                val statusStr = when {
                    rec.glucoseMgDl < params.normalRangeMinMgDl -> "Baja"
                    rec.glucoseMgDl <= params.normalRangeMaxMgDl -> "En rango"
                    else -> "Alta"
                }
                val trendSymbol = rec.glucoseTrend?.symbol.orEmpty()
                val escapedMeal = escapeCsvTextField(rec.mealSummary)
                val escapedNote = escapeCsvTextField(rec.note)
                builder.appendLine(
                    "$dateStr,${rec.glucoseMgDl},$trendSymbol,$statusStr,${UnitsFormatter.format(rec.correctionUnits)},${UnitsFormatter.format(rec.mealUnits)},${UnitsFormatter.format(rec.appliedUnits)},${if (rec.hadExerciseAdjustment) "Si" else "No"},$escapedMeal,$escapedNote"
                )
            }

            file.writeText(builder.toString(), Charsets.UTF_8)
            file
        }
        withContext(mainDispatcher) {
            shareFile(context, csvFile, "text/csv", "Compartir historial CSV")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    internal fun escapeCsvTextField(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        val neutralized = if (cleaned.isNotEmpty() && cleaned[0] in CSV_FORMULA_PREFIXES) {
            "'$cleaned"
        } else {
            cleaned
        }
        return "\"" + neutralized.replace("\"", "\"\"") + "\""
    }

    private fun purgeStaleReports(reportsDir: File) {
        val cutoff = System.currentTimeMillis() - STALE_REPORT_AGE_MILLIS
        reportsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    private val CSV_FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')
    private const val STALE_REPORT_AGE_MILLIS = 24L * 60L * 60L * 1000L

    private fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Historial de controles — MonoGluco")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    private fun openPdfFile(
        context: Context,
        file: File
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            throw NoPdfViewerException()
        }
    }
}
