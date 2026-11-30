package com.example.sosguard.domain.usecase

import com.example.sosguard.domain.model.User
import com.example.sosguard.domain.repository.AuthRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(name: String, email: String, password: String, role: String): Result<User> {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Todos los campos son obligatorios."))
        }
        val validRole = if (role.uppercase() == "CONTACT") "CONTACT" else "PROTECTED"
        return authRepository.register(name.trim(), email.trim(), password, validRole)
    }
}
