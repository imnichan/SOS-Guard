package com.example.sosguard.domain.model

data class EmergencyContact(
    val id: String,
    val name: String,
    val email: String,
    val phoneNumber: String,
    val relationship: String
)
