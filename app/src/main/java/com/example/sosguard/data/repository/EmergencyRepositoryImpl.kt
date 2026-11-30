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
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmergencyRepositoryImpl @Inject constructor(
    private val emergencyDao: EmergencyDao,
    private val apiService: SOSApiService
) : EmergencyRepository {

    private val _syncDebugStatus = MutableStateFlow<String?>(null)
    override val syncDebugStatus: StateFlow<String?> = _syncDebugStatus.asStateFlow()

    private val attendedIdsCache = mutableSetOf<String>()

    override suspend fun sendEmergencyAlert(alert: EmergencyAlert): Result<EmergencyAlert> = withContext(Dispatchers.IO) {
        try {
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

    override suspend fun refreshAlerts(): Result<List<EmergencyAlert>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getAlertsRawResponse()
            if (response.isSuccessful && response.body() != null) {
                val rawJson = response.body()!!.string()
                Log.d("SOS_RAW", "GET /alerts raw: $rawJson")

                val jsonArray = JsonParser.parseString(rawJson).asJsonArray
                val alerts = mutableListOf<EmergencyAlert>()

                for (element in jsonArray) {
                    try {
                        if (element == null || element.isJsonNull || !element.isJsonObject) continue
                        val obj = element.asJsonObject

                        val id = obj.safeString("id") ?: UUID.randomUUID().toString()
                        val timestamp = obj.safeLong("timestamp") ?: System.currentTimeMillis()
                        val latitude = obj.safeDouble("latitude") ?: 0.0
                        val longitude = obj.safeDouble("longitude") ?: 0.0
                        val mapsUrl = obj.safeString("maps_url", "mapsUrl") ?: "https://maps.google.com/?q=$latitude,$longitude"
                        var status = obj.safeString("status") ?: "ACTIVE"
                        val message = obj.safeString("message") ?: "Emergencia"
                        val senderName = obj.safeString("sender_name", "senderName") ?: "Usuario Protegido"
                        val senderEmail = obj.safeString("sender_email", "senderEmail") ?: "usuario@sosguard.app"
                        val authorizedContactEmails = obj.safeString("authorized_contact_emails", "authorizedContactEmails") ?: ""

                        if (attendedIdsCache.contains(id)) {
                            status = "ATTENDED"
                        }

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

                val entities = alerts.map { it.toEntity() }
                emergencyDao.insertAlerts(entities)
                val successMsg = "OK: ${entities.size} alertas guardadas"
                _syncDebugStatus.value = successMsg
                Log.d("SOS_ROOM", successMsg)
                Result.success(alerts)
            } else {
                val errorMsg = "ERROR: HTTP ${response.code()} - ${response.errorBody()?.string() ?: "Unknown"}"
                _syncDebugStatus.value = errorMsg
                Log.e("SOS_SYNC", errorMsg)
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            val errorMsg = "ERROR: ${e.javaClass.simpleName} - ${e.message}"
            _syncDebugStatus.value = errorMsg
            Log.e("SOS_SYNC", errorMsg, e)
            Result.failure(e)
        }
    }

    override suspend fun markAlertAsAttended(alertId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            attendedIdsCache.add(alertId)
            emergencyDao.updateStatus(alertId, "ATTENDED")

            try {
                val response = apiService.markAlertAsAttended(alertId)
                if (!response.isSuccessful) {
                    apiService.updateAlertStatus(alertId, mapOf("status" to "ATTENDED"))
                }
            } catch (e: Exception) {
                try {
                    apiService.updateAlertStatus(alertId, mapOf("status" to "ATTENDED"))
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            emergencyDao.updateStatus(alertId, "ATTENDED")
            Result.success(Unit)
        }
    }

    private fun JsonObject.safeString(vararg keys: String): String? {
        for (key in keys) {
            val element = get(key)
            if (element != null && !element.isJsonNull && element.isJsonPrimitive) {
                return try { element.asString } catch (_: Exception) { null }
            }
        }
        return null
    }

    private fun JsonObject.safeDouble(vararg keys: String): Double? {
        for (key in keys) {
            val element = get(key)
            if (element != null && !element.isJsonNull && element.isJsonPrimitive) {
                return try { element.asDouble } catch (_: Exception) { null }
            }
        }
        return null
    }

    private fun JsonObject.safeLong(vararg keys: String): Long? {
        for (key in keys) {
            val element = get(key)
            if (element != null && !element.isJsonNull && element.isJsonPrimitive) {
                return try { element.asLong } catch (_: Exception) { null }
            }
        }
        return null
    }

    override suspend fun fetchActiveAlertsFromRemote(): Result<List<EmergencyAlert>> = withContext(Dispatchers.IO) {
        refreshAlerts()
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

    override suspend fun saveAlertToLocal(alert: EmergencyAlert) = withContext(Dispatchers.IO) {
        emergencyDao.insertAlert(alert.toEntity())
    }

    override suspend fun sendContactForm(form: ContactForm): Result<Unit> = withContext(Dispatchers.IO) {
        try {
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
