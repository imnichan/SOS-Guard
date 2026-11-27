package com.example.sosguard.domain.model

data class ContactForm(
    val name: String,
    val email: String,
    val message: String,
    val subject: String = "Consulta SOS Guard"
)
