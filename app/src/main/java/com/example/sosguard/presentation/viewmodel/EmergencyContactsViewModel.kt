package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.data.dto.toDomain
import com.example.sosguard.data.dto.toDto
import com.example.sosguard.data.local.ContactLocalDataSource
import com.example.sosguard.data.remote.SOSApiService
import com.example.sosguard.domain.model.EmergencyContact
import com.example.sosguard.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EmergencyContactsViewModel @Inject constructor(
    private val contactLocalDataSource: ContactLocalDataSource,
    private val authRepository: AuthRepository,
    private val apiService: SOSApiService
) : ViewModel() {

    val contacts: StateFlow<List<EmergencyContact>> = authRepository.getSavedUser()
        .flatMapLatest { user ->
            val email = user?.email ?: ""
            contactLocalDataSource.getContacts(email)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _nameInput = MutableStateFlow("")
    val nameInput: StateFlow<String> = _nameInput.asStateFlow()

    private val _emailInput = MutableStateFlow("")
    val emailInput: StateFlow<String> = _emailInput.asStateFlow()

    private val _phoneInput = MutableStateFlow("")
    val phoneInput: StateFlow<String> = _phoneInput.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        fetchRemoteContacts()
    }

    private fun fetchRemoteContacts() {
        viewModelScope.launch {
            try {
                val user = authRepository.getSavedUser().firstOrNull()
                val ownerEmail = user?.email ?: ""
                if (ownerEmail.isNotBlank()) {
                    val remoteList = apiService.getEmergencyContacts()
                    val domainList = remoteList.map { it.toDomain() }
                    for (c in domainList) {
                        contactLocalDataSource.addContact(ownerEmail, c)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun updateNameInput(value: String) {
        _nameInput.value = value
        clearError()
    }

    fun updateEmailInput(value: String) {
        _emailInput.value = value
        clearError()
    }

    fun updatePhoneInput(value: String) {
        _phoneInput.value = value
        clearError()
    }

    fun addContact(onSuccess: () -> Unit) {
        val name = _nameInput.value.trim()
        val email = _emailInput.value.trim().lowercase()
        val phone = _phoneInput.value.trim()

        if (name.isBlank() || email.isBlank() || phone.isBlank()) {
            _errorMessage.value = "Todos los campos (Nombre, Correo y Teléfono) son obligatorios."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val user = authRepository.getSavedUser().firstOrNull()
                val ownerEmail = user?.email ?: ""
                if (ownerEmail.isBlank()) {
                    _errorMessage.value = "Sesión no iniciada"
                    _isLoading.value = false
                    return@launch
                }

                val newContact = EmergencyContact(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    email = email,
                    phoneNumber = phone,
                    relationship = "Respuesta"
                )
                contactLocalDataSource.addContact(ownerEmail, newContact)

                try {
                    apiService.addEmergencyContact(newContact.toDto())
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                _nameInput.value = ""
                _emailInput.value = ""
                _phoneInput.value = ""
                _isLoading.value = false
                onSuccess()
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.message ?: "Error al agregar contacto"
            }
        }
    }

    fun removeContact(id: String) {
        viewModelScope.launch {
            try {
                val user = authRepository.getSavedUser().firstOrNull()
                val ownerEmail = user?.email ?: ""
                if (ownerEmail.isNotBlank()) {
                    contactLocalDataSource.removeContact(ownerEmail, id)
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al eliminar contacto"
            }
        }
    }
}
