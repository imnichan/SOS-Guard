package com.example.sosguard.domain.model

data class User(
    val id: String,
    val email: String,
    val token: String,
    val role: String // "PROTECTED" or "CONTACT"
)
