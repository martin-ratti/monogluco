package com.monogluco.app.data.repository

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.repository.VoiceAnnouncementPlayer

/**
 * Implementación silenciosa para el MVP (v0.1.0).
 * En la Fase 2 se reemplazará por el reproductor de audios pregrabados reales.
 */
class NoOpVoicePlayer : VoiceAnnouncementPlayer {
    override fun speak(result: BolusCalculationResult) = Unit
    override fun stop() = Unit
}
