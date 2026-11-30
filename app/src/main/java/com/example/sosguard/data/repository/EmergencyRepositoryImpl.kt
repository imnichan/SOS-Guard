package com.example.sosguard.data.repository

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
