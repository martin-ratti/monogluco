package com.monogluco.app.domain.model

enum class GlucoseTrend(
    val symbol: String,
    val label: String,
    val rateDescription: String,
    val projectedDeltaMgDl: Double
) {
    RISING_FAST("↑", "Subiendo rápido", "> +2 mg/dL/min", 45.0),
    RISING("↗", "Subiendo", "+1 a +2 mg/dL/min", 25.0),
    STABLE("→", "Estable", "< 1 mg/dL/min", 0.0),
    FALLING("↘", "Bajando", "-1 a -2 mg/dL/min", -25.0),
    FALLING_FAST("↓", "Bajando rápido", "> -2 mg/dL/min", -45.0);

    val isRising: Boolean get() = this == RISING_FAST || this == RISING
    val isFalling: Boolean get() = this == FALLING_FAST || this == FALLING

    companion object {
        fun fromNameOrNull(raw: String?): GlucoseTrend? =
            raw?.let { name -> entries.firstOrNull { it.name == name } }
    }
}
