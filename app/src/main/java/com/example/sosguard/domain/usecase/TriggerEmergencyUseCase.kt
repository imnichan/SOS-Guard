package com.example.sosguard.domain.usecase

import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.repository.EmergencyRepository
import com.example.sosguard.domain.repository.HardwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class TriggerEmergencyUseCase @Inject constructor(
    private val emergencyRepository: EmergencyRepository,
    private val hardwareRepository: HardwareRepository
) {
    suspend operator fun invoke(message: String = "Alerta SOS Activada"): EmergencyAlert = withContext(Dispatchers.IO) {
        val location = hardwareRepository.getCurrentLocation()
        val latitude = location?.latitude ?: 0.0
        val longitude = location?.longitude ?: 0.0
        val mapsUrl = location?.mapsUrl ?: "https://maps.google.com/?q=$latitude,$longitude"

        val alert = EmergencyAlert(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            latitude = latitude,
            longitude = longitude,
            mapsUrl = mapsUrl,
            status = "ACTIVE",
            message = message
        )

        hardwareRepository.startSosFlashing()
        emergencyRepository.sendEmergencyAlert(alert)

        return@withContext alert
    }
}
