package com.example.sosguard.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.sosguard.domain.model.EmergencyAlert

@Entity(tableName = "emergency_alerts")
data class EmergencyAlertEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val mapsUrl: String,
    val status: String,
    val message: String
)

fun EmergencyAlertEntity.toDomain(): EmergencyAlert {
    return EmergencyAlert(
        id = id,
        timestamp = timestamp,
        latitude = latitude,
        longitude = longitude,
        mapsUrl = mapsUrl,
        status = status,
        message = message
    )
}

fun EmergencyAlert.toEntity(): EmergencyAlertEntity {
    return EmergencyAlertEntity(
        id = id,
        timestamp = timestamp,
        latitude = latitude,
        longitude = longitude,
        mapsUrl = mapsUrl,
        status = status,
        message = message
    )
}
