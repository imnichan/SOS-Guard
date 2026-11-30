package com.example.sosguard.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EmergencyDao {
    @Query("SELECT * FROM emergency_alerts ORDER BY timestamp DESC")
    fun getAllAlerts(): Flow<List<EmergencyAlertEntity>>

    @Query("SELECT * FROM emergency_alerts WHERE senderEmail = :email ORDER BY timestamp DESC")
    fun getAlertsForUser(email: String): Flow<List<EmergencyAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAlert(alert: EmergencyAlertEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAlerts(alerts: List<EmergencyAlertEntity>)

    @Query("DELETE FROM emergency_alerts")
    fun clearAlerts(): Int
}
