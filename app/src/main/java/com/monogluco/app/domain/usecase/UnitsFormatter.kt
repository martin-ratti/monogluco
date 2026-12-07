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

    fun unitWord(units: Double): String {
        return if (abs(units - 1.0) < 0.005) "unidad" else "unidades"
    }
}
