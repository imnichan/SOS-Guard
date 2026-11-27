package com.example.sosguard.domain.model

data class EmergencyAlert(
    val id: String,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val mapsUrl: String,
    val status: String,
    val message: String
)
