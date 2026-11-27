package com.example.sosguard.domain.usecase

import com.example.sosguard.domain.model.ContactForm
import com.example.sosguard.domain.repository.EmergencyRepository
import javax.inject.Inject

class SendContactFormUseCase @Inject constructor(
    private val emergencyRepository: EmergencyRepository
) {
    suspend operator fun invoke(name: String, email: String, message: String): Result<Unit> {
        if (name.isBlank() || email.isBlank() || message.isBlank()) {
            return Result.failure(IllegalArgumentException("Todos los campos del formulario deben completarse."))
        }
        val form = ContactForm(
            name = name.trim(),
            email = email.trim(),
            message = message.trim()
        )
        return emergencyRepository.sendContactForm(form)
    }
}
