package com.example.sosguard.data.repository

import com.example.sosguard.data.local.datastore.RegisteredUser
import com.example.sosguard.data.local.datastore.TokenManager
import com.example.sosguard.data.remote.SOSApiService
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
            val registered = tokenManager.findUser(email, password)
            if (registered != null) {
                val token = "jwt_token_${System.currentTimeMillis()}"
                val userId = "user_${registered.email.hashCode()}"
                tokenManager.saveAuthSession(token, registered.role, registered.email, userId, registered.name)
                Result.success(User(userId, registered.name, registered.email, token, registered.role))
            } else {
                Result.failure(Exception("Usuario no registrado o contraseña incorrecta"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception(e.message ?: "Usuario no registrado o contraseña incorrecta"))
        }
    }

    override suspend fun register(name: String, email: String, password: String, role: String): Result<User> {
        return try {
            val registeredUser = RegisteredUser(email, password, name, role)
            val success = tokenManager.registerUser(registeredUser)
            if (success || tokenManager.findUser(email, password) != null) {
                val token = "jwt_token_${System.currentTimeMillis()}"
                val userId = "user_${email.hashCode()}"
                tokenManager.saveAuthSession(token, role, email, userId, name)
                Result.success(User(userId, name, email, token, role))
            } else {
                Result.failure(Exception("El correo ya está registrado en este dispositivo"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception(e.message ?: "Error en el registro"))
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
            tokenManager.userIdFlow,
            tokenManager.userNameFlow
        ) { token, role, email, userId, name ->
            if (token != null && role != null && email != null) {
                User(
                    id = userId ?: "user_saved",
                    name = name ?: email.substringBefore("@"),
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
