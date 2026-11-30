package com.example.sosguard.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "sos_guard_auth_prefs")

data class RegisteredUser(
    val email: String,
    val password: String,
    val name: String,
    val role: String
)

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson
) {

    private val jwtTokenKey = stringPreferencesKey("jwt_token")
    private val userRoleKey = stringPreferencesKey("user_role")
    private val userEmailKey = stringPreferencesKey("user_email")
    private val userIdKey = stringPreferencesKey("user_id")
    private val userNameKey = stringPreferencesKey("user_name")
    private val registeredUsersKey = stringPreferencesKey("registered_users_json")

    val tokenFlow: Flow<String?> = context.authDataStore.data.map { preferences ->
        preferences[jwtTokenKey]
    }

    val roleFlow: Flow<String?> = context.authDataStore.data.map { preferences ->
        preferences[userRoleKey]
    }

    val emailFlow: Flow<String?> = context.authDataStore.data.map { preferences ->
        preferences[userEmailKey]
    }

    val userIdFlow: Flow<String?> = context.authDataStore.data.map { preferences ->
        preferences[userIdKey]
    }

    val userNameFlow: Flow<String?> = context.authDataStore.data.map { preferences ->
        preferences[userNameKey]
    }

    suspend fun getRegisteredUsers(): List<RegisteredUser> {
        val prefs = context.authDataStore.data.first()
        val json = prefs[registeredUsersKey]
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = object : TypeToken<List<RegisteredUser>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun registerUser(user: RegisteredUser): Boolean {
        val list = getRegisteredUsers().toMutableList()
        if (list.any { it.email.lowercase() == user.email.lowercase() }) {
            return false // Already exists
        }
        list.add(user)
        val json = gson.toJson(list)
        context.authDataStore.edit { preferences ->
            preferences[registeredUsersKey] = json
        }
        return true
    }

    suspend fun findUser(email: String, password: String): RegisteredUser? {
        val list = getRegisteredUsers()
        return list.find { it.email.lowercase() == email.lowercase() && it.password == password }
    }

    suspend fun saveAuthSession(token: String, role: String, email: String, userId: String, name: String) {
        context.authDataStore.edit { preferences ->
            preferences[jwtTokenKey] = token
            preferences[userRoleKey] = role
            preferences[userEmailKey] = email
            preferences[userIdKey] = userId
            preferences[userNameKey] = name
        }
    }

    suspend fun clearSession() {
        context.authDataStore.edit { preferences ->
            preferences.remove(jwtTokenKey)
            preferences.remove(userRoleKey)
            preferences.remove(userEmailKey)
            preferences.remove(userIdKey)
            preferences.remove(userNameKey)
        }
    }
}
