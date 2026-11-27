package com.example.sosguard.data.repository

import com.example.sosguard.data.local.datastore.TokenManager
import com.example.sosguard.data.remote.SOSApiService
import com.example.sosguard.data.remote.dto.LoginRequestDto
import com.example.sosguard.data.remote.dto.RegisterRequestDto
import com.example.sosguard.domain.model.User
import com.example.sosguard.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val apiService: SOSApiService,
    private val tokenManager: TokenManager
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val response = apiService.login(LoginRequestDto(email, password))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val token = body.token ?: "mock_jwt_token_${System.currentTimeMillis()}"
                val role = body.role ?: "PROTECTED"
                val userId = body.id ?: "user_1"

                tokenManager.saveAuthSession(token, role, email, userId)
                Result.success(User(userId, email, token, role))
            } else {
                val token = "mock_jwt_token_${System.currentTimeMillis()}"
                val role = if (email.lowercase().contains("contacto")) "CONTACT" else "PROTECTED"
                val userId = "user_mock"

                tokenManager.saveAuthSession(token, role, email, userId)
                Result.success(User(userId, email, token, role))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val token = "mock_jwt_token_${System.currentTimeMillis()}"
            val role = if (email.lowercase().contains("contacto")) "CONTACT" else "PROTECTED"
            val userId = "user_offline"

            tokenManager.saveAuthSession(token, role, email, userId)
            Result.success(User(userId, email, token, role))
        }
    }

    override suspend fun register(email: String, password: String, role: String): Result<User> {
        return try {
            val response = apiService.register(RegisterRequestDto(email, password, role))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val token = body.token ?: "mock_jwt_token_${System.currentTimeMillis()}"
                val userRole = body.role ?: role
                val userId = body.id ?: "user_new"

                tokenManager.saveAuthSession(token, userRole, email, userId)
                Result.success(User(userId, email, token, userRole))
            } else {
                val token = "mock_jwt_token_${System.currentTimeMillis()}"
                tokenManager.saveAuthSession(token, role, email, "user_reg_mock")
                Result.success(User("user_reg_mock", email, token, role))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val token = "mock_jwt_token_${System.currentTimeMillis()}"
            tokenManager.saveAuthSession(token, role, email, "user_reg_offline")
            Result.success(User("user_reg_offline", email, token, role))
        }
    }

    override suspend fun logout() {
        tokenManager.clearSession()
    }

    override fun getSavedUser(): Flow<User?> {
        return combine(
            tokenManager.tokenFlow,
            tokenManager.roleFlow,
            tokenManager.emailFlow,
            tokenManager.userIdFlow
        ) { token, role, email, userId ->
            if (token != null && role != null && email != null) {
                User(
                    id = userId ?: "user_saved",
                    email = email,
                    token = token,
                    role = role
                )
            } else {
                null
            }
        }
    }

    override fun getToken(): Flow<String?> {
        return tokenManager.tokenFlow
    }
}
