package com.monogluco.app.domain.usecase

import kotlin.math.abs
import kotlin.math.round

object UnitsFormatter {
    fun format(units: Double): String {
        val cleaned = if (abs(units) < 0.005) 0.0 else round(units * 100.0) / 100.0
        val asInt = cleaned.toInt()
        return if (abs(cleaned - asInt) < 0.005) {
            asInt.toString()
        } else {
            val oneDecimal = round(cleaned * 10.0) / 10.0
            if (abs(cleaned - oneDecimal) < 0.005) {
                oneDecimal.toString()
            } else {
                cleaned.toString()
            }
        }
    }

    /**
     * Formatea unidades de forma compacta (máximo 1 decimal, sin ".0") para tarjetas y listas visuales.
     */
    fun formatCompact(units: Double): String {
        val cleaned = if (abs(units) < 0.05) 0.0 else round(units * 10.0) / 10.0
        val asInt = cleaned.toInt()
        return if (abs(cleaned - asInt) < 0.05) {
            asInt.toString()
        } else {
            cleaned.toString()
        }
    }

    fun unitWord(units: Double): String {
        return if (abs(units - 1.0) < 0.005) "unidad" else "unidades"
    }

    fun appliedUnitsLabel(units: Double): String {
        val formatted = format(units)
        val unit = unitWord(units)
        val participle = if (unit == "unidad") "aplicada" else "aplicadas"
        return "$formatted $unit $participle"
    }

    fun joinSpanishList(items: List<String>): String {
        val clean = items.map { it.trim() }.filter { it.isNotEmpty() }
        return when (clean.size) {
            0 -> ""
            1 -> clean[0]
            2 -> "${clean[0]} y ${clean[1]}"
            else -> "${clean.dropLast(1).joinToString(", ")} y ${clean.last()}"
        }
    }

    fun sanitizeDecimalInput(raw: String, maxChars: Int = 5): String {
        val builder = StringBuilder()
        var hasSeparator = false
        for (ch in raw) {
            when {
                ch.isDigit() -> builder.append(ch)
                (ch == '.' || ch == ',') && !hasSeparator -> {
                    if (builder.isEmpty()) builder.append('0')
                    builder.append(ch)
                    hasSeparator = true
                }
            }
            if (builder.length >= maxChars) break
        }
        return builder.toString()
    }
}
