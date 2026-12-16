package com.monogluco.app.presentation.history

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.monogluco.app.domain.model.DoseRecord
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

object HistoryReportExporter {

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    suspend fun sharePdfReport(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ): Result<Unit> = try {
        val pdfFile = withContext(ioDispatcher) {
            generatePdfFile(context, records, stats, params, period)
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

    private fun generatePdfFile(
        context: Context,
        records: List<DoseRecord>,
        stats: HistoryStats,
        params: InsulinParameters,
        period: HistoryPeriodFilter
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        purgeStaleReports(reportsDir)
        val stamp = LocalDateTime.now().format(fileStampFormatter)
        val pdfFile = File(reportsDir, "MonoGluco_Reporte_$stamp.pdf")

        val document = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint().apply {
                color = Color.rgb(136, 14, 79)
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subtitlePaint = Paint().apply {
                color = Color.rgb(90, 65, 78)
                textSize = 10.5f
                isAntiAlias = true
            }
            val headerPaint = Paint().apply {
                color = Color.rgb(43, 23, 33)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(43, 23, 33)
                textSize = 9.5f
                isAntiAlias = true
            }
            val notePaint = Paint().apply {
                color = Color.rgb(120, 40, 82)
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.rgb(235, 198, 214)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = margin + 10f

            // Encabezado del reporte
            canvas.drawText("MonoGluco — Reporte de Controles", margin, y, titlePaint)
            y += 18f
            val generatedAt = LocalDateTime.now().format(dateTimeFormatter)
            canvas.drawText("Período: ${period.label}   |   Generado: $generatedAt", margin, y, subtitlePaint)
            y += 14f
            if (params.useTimeSlotParameters) {
                canvas.drawText(
                    "Rango normal: ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl} mg/dL  |  Objetivo: ${params.targetGlucoseMgDl} mg/dL  |  Esquema por horario:",
                    margin,
                    y,
                    subtitlePaint
                )
                y += 13f
                canvas.drawText(
                    "Mañana: 1 U = -${params.morningIsf}/${params.morningCarbRatio}g  |  Tarde: -${params.afternoonIsf}/${params.afternoonCarbRatio}g  |  Noche: -${params.nightIsf}/${params.nightCarbRatio}g",
                    margin,
                    y,
                    subtitlePaint
                )
            } else {
                canvas.drawText(
                    "Rango normal: ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl} mg/dL  |  Objetivo: ${params.targetGlucoseMgDl}  |  1 U = -${params.sensitivityFactorMgDlPerUnit} mg/dL o ${params.carbRatioGramsPerUnit} g",
                    margin,
                    y,
                    subtitlePaint
                )
            }
            y += 16f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 16f

            // Resumen estadístico
            canvas.drawText("Resumen del período", margin, y, headerPaint)
            y += 15f
            canvas.drawText(
                "Controles: ${stats.totalControls}   |   Promedio glucemia: ${stats.averageGlucoseMgDl} mg/dL   |   Total insulina: ${UnitsFormatter.format(stats.totalAppliedUnits)} U",
                margin,
                y,
                bodyPaint
            )
            y += 14f
            canvas.drawText(
                "En rango: ${stats.inRangePercent}% (${stats.inRangeCount})   |   Bajas: ${stats.lowPercent}% (${stats.lowCount})   |   Altas: ${stats.highPercent}% (${stats.highCount})",
                margin,
                y,
                bodyPaint
            )
            y += 16f

            // Patrones por momento del día
            val activePatterns = stats.momentPatterns.filter { it.count > 0 }
            if (activePatterns.isNotEmpty()) {
                canvas.drawText("Patrones por momento del día", margin, y, headerPaint)
                y += 14f
                val patternSummary = activePatterns.joinToString("  |  ") { p ->
                    "${p.moment.label}: ${p.averageGlucoseMgDl} mg/dL (${p.inRangePercent}% en rango, n=${p.count})"
                }
                wrapText(patternSummary, 92).forEach { line ->
                    canvas.drawText(line, margin, y, bodyPaint)
                    y += 13f
                }
                y += 4f
            }

            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 16f

            fun drawTableHeader() {
                canvas.drawText("Fecha y hora", margin, y, headerPaint)
                canvas.drawText("Glucemia", margin + 115f, y, headerPaint)
                canvas.drawText("Estado", margin + 190f, y, headerPaint)
                canvas.drawText("Dosis", margin + 255f, y, headerPaint)
                canvas.drawText("Detalle / Comida y Nota", margin + 310f, y, headerPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 14f
            }

            fun ensureSpace(requiredHeight: Float) {
                if (y + requiredHeight > pageHeight - margin) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin + 10f
                    drawTableHeader()
                }
            }

            drawTableHeader()

            records.forEach { rec ->
                val mealLines = wrapText(rec.mealSummary, 40)
                val noteLines = if (rec.note.isNotBlank()) wrapText("Nota: ${rec.note}", 40) else emptyList()
                val totalRowLines = maxOf(1, mealLines.size + noteLines.size)
                val rowHeight = (totalRowLines * 13f) + 5f
                ensureSpace(rowHeight)

                val dateStr = Instant.ofEpochMilli(rec.timestampEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(dateTimeFormatter)
                val statusStr = when {
                    rec.glucoseMgDl < params.normalRangeMinMgDl -> "Baja"
                    rec.glucoseMgDl <= params.normalRangeMaxMgDl -> "En rango"
                    else -> "Alta"
                }

                canvas.drawText(dateStr, margin, y, bodyPaint)
                val trendSuffix = rec.glucoseTrend?.let { " ${it.symbol}" }.orEmpty()
                canvas.drawText("${rec.glucoseMgDl}$trendSuffix mg/dL", margin + 115f, y, bodyPaint)
                canvas.drawText(statusStr, margin + 190f, y, bodyPaint)
                canvas.drawText("${UnitsFormatter.format(rec.appliedUnits)} U", margin + 255f, y, bodyPaint)

                var detailY = y
                mealLines.forEach { line ->
                    canvas.drawText(line, margin + 310f, detailY, bodyPaint)
                    detailY += 13f
                }
                noteLines.forEach { line ->
                    canvas.drawText(line, margin + 310f, detailY, notePaint)
                    detailY += 13f
                }
                y += rowHeight
            }

            document.finishPage(page)
            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
        return pdfFile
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

    private fun wrapText(text: String, maxCharsPerLine: Int): List<String> {
        val trimmed = text.trim()
        if (trimmed.length <= maxCharsPerLine) return listOf(trimmed)
        val result = mutableListOf<String>()
        var remaining = trimmed
        while (remaining.length > maxCharsPerLine) {
            val splitIndex = remaining.lastIndexOf(' ', startIndex = maxCharsPerLine)
                .takeIf { it > maxCharsPerLine / 2 } ?: maxCharsPerLine
            result.add(remaining.substring(0, splitIndex).trimEnd())
            remaining = remaining.substring(splitIndex).trimStart()
        }
        if (remaining.isNotEmpty()) result.add(remaining)
        return result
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
}
