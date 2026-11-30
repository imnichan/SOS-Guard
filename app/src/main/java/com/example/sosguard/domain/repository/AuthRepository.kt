package com.example.sosguard.domain.repository

import com.example.sosguard.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(name: String, email: String, password: String, role: String): Result<User>
    suspend fun logout()
    fun getSavedUser(): Flow<User?>
    fun getToken(): Flow<String?>
}
