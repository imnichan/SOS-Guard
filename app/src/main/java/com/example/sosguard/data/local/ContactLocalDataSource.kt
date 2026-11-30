package com.example.sosguard.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.sosguard.domain.model.EmergencyContact
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sos_guard_prefs")

@Singleton
class ContactLocalDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson
) {

    private fun getContactsKey(ownerEmail: String): Preferences.Key<String> {
        val sanitized = ownerEmail.lowercase().replace(Regex("[^a-z0-9]"), "_")
        return stringPreferencesKey("emergency_contacts_$sanitized")
    }

    fun getContacts(ownerEmail: String): Flow<List<EmergencyContact>> {
        if (ownerEmail.isBlank()) return flowOf(emptyList())
        val key = getContactsKey(ownerEmail)
        return context.dataStore.data.map { preferences ->
            val jsonString = preferences[key]
            if (jsonString.isNullOrEmpty()) {
                emptyList()
            } else {
                try {
                    val type = object : TypeToken<List<EmergencyContact>>() {}.type
                    gson.fromJson(jsonString, type) ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }
            }
        }
    }

    suspend fun saveContacts(ownerEmail: String, contacts: List<EmergencyContact>) {
        if (ownerEmail.isBlank()) return
        val key = getContactsKey(ownerEmail)
        val jsonString = gson.toJson(contacts)
        context.dataStore.edit { preferences ->
            preferences[key] = jsonString
        }
    }

    suspend fun addContact(ownerEmail: String, contact: EmergencyContact) {
        if (ownerEmail.isBlank()) return
        val currentList = getContacts(ownerEmail).first().toMutableList()
        currentList.removeAll { it.id == contact.id || it.email.lowercase() == contact.email.lowercase() }
        currentList.add(contact)
        saveContacts(ownerEmail, currentList)
    }

    suspend fun removeContact(ownerEmail: String, contactId: String) {
        if (ownerEmail.isBlank()) return
        val currentList = getContacts(ownerEmail).first().toMutableList()
        currentList.removeAll { it.id == contactId }
        saveContacts(ownerEmail, currentList)
    }
}
