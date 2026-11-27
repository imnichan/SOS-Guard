package com.example.sosguard.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "sos_guard_auth_prefs")

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val jwtTokenKey = stringPreferencesKey("jwt_token")
    private val userRoleKey = stringPreferencesKey("user_role")
    private val userEmailKey = stringPreferencesKey("user_email")
    private val userIdKey = stringPreferencesKey("user_id")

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

    suspend fun saveAuthSession(token: String, role: String, email: String, userId: String) {
        context.authDataStore.edit { preferences ->
            preferences[jwtTokenKey] = token
            preferences[userRoleKey] = role
            preferences[userEmailKey] = email
            preferences[userIdKey] = userId
        }
    }

    suspend fun clearSession() {
        context.authDataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
