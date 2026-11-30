package com.example.sosguard.data.repository

import com.example.sosguard.data.local.datastore.RegisteredUser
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
                val token = body.jwtToken ?: "jwt_token_${System.currentTimeMillis()}"
                val role = body.userRole
                val userId = body.userId ?: "user_${email.hashCode()}"
                val name = body.userName ?: body.userEmail?.substringBefore("@") ?: email.substringBefore("@")
                val finalEmail = body.userEmail ?: email

                tokenManager.saveAuthSession(token, role, finalEmail, userId, name)
                tokenManager.registerUser(RegisteredUser(finalEmail, password, name, role))
                Result.success(User(userId, name, finalEmail, token, role))
            } else {
                val registered = tokenManager.findUser(email, password)
                if (registered != null) {
                    val token = "jwt_token_${System.currentTimeMillis()}"
                    val userId = "user_${registered.email.hashCode()}"
                    tokenManager.saveAuthSession(token, registered.role, registered.email, userId, registered.name)
                    Result.success(User(userId, registered.name, registered.email, token, registered.role))
                } else {
                    Result.failure(Exception("Usuario no registrado o contraseña incorrecta"))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val registered = tokenManager.findUser(email, password)
            if (registered != null) {
                val token = "jwt_token_${System.currentTimeMillis()}"
                val userId = "user_${registered.email.hashCode()}"
                tokenManager.saveAuthSession(token, registered.role, registered.email, userId, registered.name)
                Result.success(User(userId, registered.name, registered.email, token, registered.role))
            } else {
                Result.failure(Exception("Error de conexión con el servidor AWS y usuario no encontrado localmente"))
            }
        }
    }

    override suspend fun register(name: String, email: String, password: String, role: String): Result<User> {
        val normalizedRole = if (role.trim().equals("CONTACT", ignoreCase = true)) "CONTACT" else "PROTECTED"
        return try {
            val response = apiService.register(RegisterRequestDto(name, email, password, normalizedRole))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val token = body.jwtToken ?: "jwt_token_${System.currentTimeMillis()}"
                val userRole = body.userRole.ifBlank { normalizedRole }
                val userId = body.userId ?: "user_${email.hashCode()}"
                val finalName = body.userName ?: name

                tokenManager.registerUser(RegisteredUser(email, password, finalName, userRole))
                tokenManager.saveAuthSession(token, userRole, email, userId, finalName)
                Result.success(User(userId, finalName, email, token, userRole))
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                val message = if (code == 400 || code == 409 || errorBody.contains("exist", ignoreCase = true)) {
                    "Este correo ya está registrado"
                } else {
                    "Este correo ya está registrado o error en el servidor (Código $code)"
                }
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception("Este correo ya está registrado o error de conexión con AWS"))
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
                val cleanRole = if (role.trim().equals("CONTACT", ignoreCase = true)) "CONTACT" else "PROTECTED"
                User(
                    id = userId ?: "user_saved",
                    name = name ?: email.substringBefore("@"),
                    email = email,
                    token = token,
                    role = cleanRole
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
