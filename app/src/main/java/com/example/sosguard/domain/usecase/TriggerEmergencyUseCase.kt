package com.example.sosguard.domain.usecase

import com.example.sosguard.data.dto.toDomain
import com.example.sosguard.data.local.ContactLocalDataSource
import com.example.sosguard.data.remote.SOSApiService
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
    private val contactLocalDataSource: ContactLocalDataSource,
    private val apiService: SOSApiService
) {
    suspend operator fun invoke(message: String = "Alerta SOS Activada"): EmergencyAlert = withContext(Dispatchers.IO) {
        try {
            val location = try {
                hardwareRepository.getCurrentLocation()
            } catch (e: Exception) {
                null
            }
            val latitude = location?.latitude ?: 0.0
            val longitude = location?.longitude ?: 0.0
            val mapsUrl = location?.mapsUrl ?: "https://maps.google.com/?q=$latitude,$longitude"

            val user = try {
                authRepository.getSavedUser().firstOrNull()
            } catch (e: Exception) {
                null
            }
            val senderName = user?.name.takeUnless { it.isNullOrBlank() } ?: "Usuario Protegido"
            val senderEmail = user?.email.takeUnless { it.isNullOrBlank() } ?: "usuario@sosguard.app"

            var contacts = try {
                contactLocalDataSource.getContacts(senderEmail).firstOrNull() ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }

            if (contacts.isEmpty()) {
                try {
                    val remoteContacts = apiService.getEmergencyContacts()
                    val domainContacts = remoteContacts.map { it.toDomain() }
                    for (c in domainContacts) {
                        contactLocalDataSource.addContact(senderEmail, c)
                    }
                    contacts = domainContacts
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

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

            try {
                hardwareRepository.startSosFlashing()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            try {
                emergencyRepository.sendEmergencyAlert(alert)
            } catch (e: Exception) {
                e.printStackTrace()
                emergencyRepository.saveAlertToLocal(alert)
            }

            return@withContext alert
        } catch (e: Throwable) {
            e.printStackTrace()
            // Fallback safe alert so app never crashes
            val fallbackAlert = EmergencyAlert(
                id = UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                latitude = 0.0,
                longitude = 0.0,
                mapsUrl = "https://maps.google.com/?q=0.0,0.0",
                status = "ACTIVE",
                message = message,
                senderName = "Usuario Protegido",
                senderEmail = "usuario@sosguard.app",
                authorizedContactEmails = ""
            )
            try {
                hardwareRepository.startSosFlashing()
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
            try {
                emergencyRepository.saveAlertToLocal(fallbackAlert)
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
            return@withContext fallbackAlert
        }
    }
}
