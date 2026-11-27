package com.example.sosguard.ui

import com.example.sosguard.domain.model.EmergencyAlert

sealed interface EmergencyState {
    object Idle : EmergencyState
    object Monitoring : EmergencyState
    data class Countdown(val secondsRemaining: Int) : EmergencyState
    data class Active(val alert: EmergencyAlert) : EmergencyState
}
