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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sos_guard_prefs")

class ContactLocalDataSource(private val context: Context, private val gson: Gson) {

    private val contactsKey = stringPreferencesKey("emergency_contacts_json")

    fun getContacts(): Flow<List<EmergencyContact>> {
        return context.dataStore.data.map { preferences ->
            val jsonString = preferences[contactsKey]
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

    suspend fun saveContacts(contacts: List<EmergencyContact>) {
        val jsonString = gson.toJson(contacts)
        context.dataStore.edit { preferences ->
            preferences[contactsKey] = jsonString
        }
    }

    suspend fun addContact(contact: EmergencyContact) {
        val currentList = getContacts().first().toMutableList()
        currentList.removeAll { it.id == contact.id }
        currentList.add(contact)
        saveContacts(currentList)
    }

    suspend fun removeContact(contactId: String) {
        val currentList = getContacts().first().toMutableList()
        currentList.removeAll { it.id == contactId }
        saveContacts(currentList)
    }
}
