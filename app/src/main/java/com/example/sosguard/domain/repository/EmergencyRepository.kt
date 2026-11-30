package com.example.sosguard.domain.repository

import com.example.sosguard.domain.model.ContactForm
import com.example.sosguard.domain.model.EmergencyAlert
import kotlinx.coroutines.flow.Flow

interface EmergencyRepository {
    suspend fun sendEmergencyAlert(alert: EmergencyAlert): Result<EmergencyAlert>
    suspend fun fetchActiveAlertsFromRemote(): Result<List<EmergencyAlert>>
    suspend fun refreshAlerts(): Result<List<EmergencyAlert>>
    suspend fun markAlertAsAttended(alertId: String): Result<Unit>
    fun getAlertHistory(): Flow<List<EmergencyAlert>>
    fun getAlertHistoryForUser(email: String): Flow<List<EmergencyAlert>>
    suspend fun saveAlertToLocal(alert: EmergencyAlert)
    suspend fun sendContactForm(form: ContactForm): Result<Unit>
    val syncDebugStatus: Flow<String?>
}
