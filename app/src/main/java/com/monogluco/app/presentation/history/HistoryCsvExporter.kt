package com.monogluco.app.presentation.history

import android.content.Context
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.usecase.UnitsFormatter
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal object HistoryCsvExporter {

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
    private val CSV_FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun generateCsvFile(
        context: Context,
        records: List<DoseRecord>,
        params: InsulinParameters
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        HistoryReportExporter.purgeStaleReports(reportsDir)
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
        return file
    }

    fun escapeCsvTextField(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        val neutralized = if (cleaned.isNotEmpty() && cleaned[0] in CSV_FORMULA_PREFIXES) {
            "'$cleaned"
        } else {
            cleaned
        }
        return "\"" + neutralized.replace("\"", "\"\"") + "\""
    }
}
