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
                textSize = 11f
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
                textSize = 10f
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
            y += 15f
            canvas.drawText(
                "Rango normal: ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl} mg/dL  |  Objetivo: ${params.targetGlucoseMgDl}  |  1 U = -${params.sensitivityFactorMgDlPerUnit} mg/dL o ${params.carbRatioGramsPerUnit} g",
                margin,
                y,
                subtitlePaint
            )
            y += 18f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            // Resumen estadístico
            canvas.drawText("Resumen del período", margin, y, headerPaint)
            y += 16f
            canvas.drawText(
                "Controles: ${stats.totalControls}   |   Promedio glucemia: ${stats.averageGlucoseMgDl} mg/dL   |   Total insulina: ${UnitsFormatter.format(stats.totalAppliedUnits)} U",
                margin,
                y,
                bodyPaint
            )
            y += 15f
            canvas.drawText(
                "En rango: ${stats.inRangePercent}% (${stats.inRangeCount})   |   Bajas: ${stats.lowPercent}% (${stats.lowCount})   |   Altas: ${stats.highPercent}% (${stats.highCount})",
                margin,
                y,
                bodyPaint
            )
            y += 20f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            fun drawTableHeader() {
                canvas.drawText("Fecha y hora", margin, y, headerPaint)
                canvas.drawText("Glucemia", margin + 125f, y, headerPaint)
                canvas.drawText("Estado", margin + 205f, y, headerPaint)
                canvas.drawText("Dosis", margin + 275f, y, headerPaint)
                canvas.drawText("Detalle / Comida", margin + 335f, y, headerPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 14f
            }

            drawTableHeader()

            records.forEach { rec ->
                if (y > pageHeight - margin - 24f) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin + 10f
                    drawTableHeader()
                }

                val dateStr = Instant.ofEpochMilli(rec.timestampEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(dateTimeFormatter)
                val statusStr = when {
                    rec.glucoseMgDl < params.normalRangeMinMgDl -> "Baja"
                    rec.glucoseMgDl <= params.normalRangeMaxMgDl -> "En rango"
                    else -> "Alta"
                }
                val cleanMeal = (if (rec.note.isNotBlank()) "${rec.mealSummary} [${rec.note}]" else rec.mealSummary).take(40)

                canvas.drawText(dateStr, margin, y, bodyPaint)
                canvas.drawText("${rec.glucoseMgDl} mg/dL", margin + 125f, y, bodyPaint)
                canvas.drawText(statusStr, margin + 205f, y, bodyPaint)
                canvas.drawText("${UnitsFormatter.format(rec.appliedUnits)} U", margin + 275f, y, bodyPaint)
                canvas.drawText(cleanMeal, margin + 335f, y, bodyPaint)
                y += 16f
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
            val stamp = LocalDateTime.now().format(fileStampFormatter)
            val file = File(reportsDir, "MonoGluco_Historial_$stamp.csv")

            val builder = StringBuilder()
            builder.appendLine("FechaHora,Glucemia_mg_dL,Estado,Correccion_U,Comida_U,Aplicadas_U,ActividadFisica,Detalle,Nota")
            records.forEach { rec ->
                val dateStr = Instant.ofEpochMilli(rec.timestampEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(dateTimeFormatter)
                val statusStr = when {
                    rec.glucoseMgDl < params.normalRangeMinMgDl -> "Baja"
                    rec.glucoseMgDl <= params.normalRangeMaxMgDl -> "En rango"
                    else -> "Alta"
                }
                val escapedMeal = "\"" + rec.mealSummary.replace("\"", "\"\"") + "\""
                val escapedNote = "\"" + rec.note.replace("\"", "\"\"") + "\""
                builder.appendLine(
                    "$dateStr,${rec.glucoseMgDl},$statusStr,${rec.correctionUnits},${rec.mealUnits},${rec.appliedUnits},${if (rec.hadExerciseAdjustment) "Si" else "No"},$escapedMeal,$escapedNote"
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
