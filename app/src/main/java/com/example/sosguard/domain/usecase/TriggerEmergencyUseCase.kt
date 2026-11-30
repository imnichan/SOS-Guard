package com.example.sosguard.domain.usecase

import com.example.sosguard.data.local.ContactLocalDataSource
import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.repository.AuthRepository
import com.example.sosguard.domain.repository.EmergencyRepository
import com.example.sosguard.domain.repository.HardwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class TriggerEmergencyUseCase @Inject constructor(
    private val emergencyRepository: EmergencyRepository,
    private val hardwareRepository: HardwareRepository,
    private val authRepository: AuthRepository,
    private val contactLocalDataSource: ContactLocalDataSource
) {
    suspend operator fun invoke(message: String = "Alerta SOS Activada"): EmergencyAlert = withContext(Dispatchers.IO) {
        val location = hardwareRepository.getCurrentLocation()
        val latitude = location?.latitude ?: 0.0
        val longitude = location?.longitude ?: 0.0
        val mapsUrl = location?.mapsUrl ?: "https://maps.google.com/?q=$latitude,$longitude"

        val user = authRepository.getSavedUser().firstOrNull()
        val senderName = user?.name.takeUnless { it.isNullOrBlank() } ?: "Usuario Protegido"
        val senderEmail = user?.email.takeUnless { it.isNullOrBlank() } ?: "usuario@sosguard.app"

        val contacts = contactLocalDataSource.getContacts(senderEmail).firstOrNull() ?: emptyList()
        val authorizedContactEmails = contacts.flatMap { listOf(it.email, it.phoneNumber) }.joinToString(",")

        val alert = EmergencyAlert(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            latitude = latitude,
            longitude = longitude,
            mapsUrl = mapsUrl,
            status = "ACTIVE",
            message = message,
            senderName = senderName,
            senderEmail = senderEmail,
            authorizedContactEmails = authorizedContactEmails
        )

        hardwareRepository.startSosFlashing()
        emergencyRepository.sendEmergencyAlert(alert)

        return@withContext alert
    }
}
