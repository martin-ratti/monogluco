package com.monogluco.app.presentation.history

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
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
import java.util.Locale

class NoPdfViewerException : Exception("No se encontró una aplicación para abrir archivos PDF.")

object HistoryReportExporter {

    private const val STALE_REPORT_AGE_MILLIS = 24L * 60L * 60L * 1000L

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
            HistoryPdfGenerator.generatePdfFile(context, records, stats, params, period, lastBasalTimestamp)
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
            HistoryPdfGenerator.generatePdfFile(context, records, stats, params, period, lastBasalTimestamp)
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
            HistoryPdfGenerator.generatePdfFile(context, records, stats, params, period, lastBasalTimestamp)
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

    suspend fun shareCsvReport(
        context: Context,
        records: List<DoseRecord>,
        params: InsulinParameters,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ): Result<Unit> = try {
        val csvFile = withContext(ioDispatcher) {
            HistoryCsvExporter.generateCsvFile(context, records, params)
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

    internal fun escapeCsvTextField(raw: String): String =
        HistoryCsvExporter.escapeCsvTextField(raw)

    internal fun purgeStaleReports(reportsDir: File) {
        val cutoff = System.currentTimeMillis() - STALE_REPORT_AGE_MILLIS
        reportsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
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
