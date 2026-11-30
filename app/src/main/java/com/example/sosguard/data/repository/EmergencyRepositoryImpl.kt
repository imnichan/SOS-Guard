package com.example.sosguard.data.repository

import android.util.Log
import com.example.sosguard.data.local.room.EmergencyDao
import com.example.sosguard.data.local.room.toDomain
import com.example.sosguard.data.local.room.toEntity
import com.example.sosguard.data.mapper.toDto
import com.example.sosguard.data.mapper.toDomain
import com.example.sosguard.data.remote.SOSApiService
import com.example.sosguard.data.remote.dto.ContactRequestDto
import com.example.sosguard.domain.model.ContactForm
import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.repository.EmergencyRepository
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmergencyRepositoryImpl @Inject constructor(
    private val emergencyDao: EmergencyDao,
    private val apiService: SOSApiService
) : EmergencyRepository {

    override suspend fun sendEmergencyAlert(alert: EmergencyAlert): Result<EmergencyAlert> {
        return try {
            val response = apiService.sendEmergencyAlert(alert.toDto())
            if (response.isSuccessful && response.body() != null) {
                val sentAlert = response.body()!!.toDomain()
                emergencyDao.insertAlert(sentAlert.toEntity())
                Result.success(sentAlert)
            } else {
                emergencyDao.insertAlert(alert.toEntity())
                Result.success(alert)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emergencyDao.insertAlert(alert.toEntity())
            Result.success(alert)
        }
    }

    override suspend fun refreshAlerts(): Result<List<EmergencyAlert>> {
        return try {
            val responseBody = apiService.getAlertsRaw()
            val rawJson = responseBody.string()
            Log.d("SOS_RAW", "GET /alerts raw: $rawJson")

            val jsonArray = JsonParser.parseString(rawJson).asJsonArray
            val alerts = mutableListOf<EmergencyAlert>()

            for (element in jsonArray) {
                try {
                    val obj = element.asJsonObject
                    val id = obj.get("id")?.asString ?: UUID.randomUUID().toString()
                    val timestamp = obj.get("timestamp")?.asLong ?: System.currentTimeMillis()
                    val latitude = obj.get("latitude")?.asDouble ?: 0.0
                    val longitude = obj.get("longitude")?.asDouble ?: 0.0
                    val mapsUrl = obj.get("maps_url")?.asString ?: obj.get("mapsUrl")?.asString ?: "https://maps.google.com/?q=$latitude,$longitude"
                    val status = obj.get("status")?.asString ?: "ACTIVE"
                    val message = obj.get("message")?.asString ?: "Emergencia"
                    val senderName = obj.get("sender_name")?.asString ?: obj.get("senderName")?.asString ?: "Usuario Protegido"
                    val senderEmail = obj.get("sender_email")?.asString ?: obj.get("senderEmail")?.asString ?: "usuario@sosguard.app"
                    val authorizedContactEmails = obj.get("authorized_contact_emails")?.asString ?: obj.get("authorizedContactEmails")?.asString ?: ""

                    val alert = EmergencyAlert(
                        id = id,
                        timestamp = timestamp,
                        latitude = latitude,
                        longitude = longitude,
                        mapsUrl = mapsUrl,
                        status = status,
                        message = message,
                        senderName = senderName,
                        senderEmail = senderEmail,
                        authorizedContactEmails = authorizedContactEmails
                    )
                    alerts.add(alert)
                } catch (e: Exception) {
                    Log.e("SOS_PARSE", "Error parsing single alert element", e)
                }
            }

            Log.d("SOS_SYNC", "Descargadas y parseadas ${alerts.size} alertas desde AWS")
            val entities = alerts.map { it.toEntity() }
            emergencyDao.insertAlerts(entities)
            Result.success(alerts)
        } catch (e: Exception) {
            Log.e("SOS_SYNC", "Error leyendo /alerts", e)
            Result.failure(e)
        }
    }

    override suspend fun fetchActiveAlertsFromRemote(): Result<List<EmergencyAlert>> {
        return refreshAlerts()
    }

    override fun getAlertHistory(): Flow<List<EmergencyAlert>> {
        return emergencyDao.getAllAlerts().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAlertHistoryForUser(email: String): Flow<List<EmergencyAlert>> {
        return emergencyDao.getAlertsForUser(email).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun saveAlertToLocal(alert: EmergencyAlert) {
        emergencyDao.insertAlert(alert.toEntity())
    }

    override suspend fun sendContactForm(form: ContactForm): Result<Unit> {
        return try {
            val response = apiService.sendContactForm(
                ContactRequestDto(
                    name = form.name,
                    email = form.email,
                    message = form.message,
                    subject = form.subject
                )
            )
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.success(Unit)
        }
    }
}
