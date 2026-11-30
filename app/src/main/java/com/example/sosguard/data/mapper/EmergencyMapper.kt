package com.example.sosguard.data.mapper

import com.example.sosguard.data.dto.EmergencyAlertDto
import com.example.sosguard.domain.model.EmergencyAlert

fun EmergencyAlertDto.toDomain(): EmergencyAlert {
    return EmergencyAlert(
        id = this.id ?: "",
        timestamp = this.timestamp ?: System.currentTimeMillis(),
        latitude = this.latitude ?: 0.0,
        longitude = this.longitude ?: 0.0,
        mapsUrl = this.mapsUrl ?: "",
        status = this.status ?: "PENDING",
        message = this.message ?: "Emergency alert triggered!",
        senderName = this.senderName ?: "Usuario Protegido",
        senderEmail = this.senderEmail ?: "usuario@sosguard.app",
        authorizedContactEmails = this.authorizedContactEmails ?: ""
    )
}

fun EmergencyAlert.toDto(): EmergencyAlertDto {
    return EmergencyAlertDto(
        id = this.id,
        timestamp = this.timestamp,
        latitude = this.latitude,
        longitude = this.longitude,
        mapsUrl = this.mapsUrl,
        status = this.status,
        message = this.message,
        senderName = this.senderName,
        senderEmail = this.senderEmail,
        authorizedContactEmails = this.authorizedContactEmails
    )
}
