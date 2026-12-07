package com.monogluco.app.domain.repository

import com.monogluco.app.domain.model.BolusCalculationResult

interface VoiceAnnouncementPlayer {
    fun speak(result: BolusCalculationResult)
    fun stop()
}
