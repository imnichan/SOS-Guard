package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LinkedContact(
    val id: String,
    val name: String,
    val detail: String,
    val status: String // "Vinculado" or "Pendiente"
)

data class ProtectionRequest(
    val id: String,
    val name: String,
    val initials: String,
    val message: String
)

@HiltViewModel
class EmergencyContactsViewModel @Inject constructor() : ViewModel() {

    private val _inviteInput = MutableStateFlow("")
    val inviteInput: StateFlow<String> = _inviteInput.asStateFlow()

    private val _contacts = MutableStateFlow<List<LinkedContact>>(
        listOf(
            LinkedContact("1", "Carlos Mendoza", "Hermano • +52 55 4189 2210", "Vinculado"),
            LinkedContact("2", "Lucía Torres", "Madre • lucia.torres@correo.mx", "Vinculado"),
            LinkedContact("3", "Andrés Navarro", "Pareja • andres.n@correo.mx", "Pendiente")
        )
    )
    val contacts: StateFlow<List<LinkedContact>> = _contacts.asStateFlow()

    private val _requests = MutableStateFlow<List<ProtectionRequest>>(
        listOf(
            ProtectionRequest("r1", "Mariana Ríos", "MR", "Quiere agregarte como su contacto de respuesta")
        )
    )
    val requests: StateFlow<List<ProtectionRequest>> = _requests.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun updateInviteInput(input: String) {
        _inviteInput.value = input
    }

    fun sendInvite(onSuccess: () -> Unit) {
        if (_inviteInput.value.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            delay(600) // Simulate network call
            val newContact = LinkedContact(
                id = System.currentTimeMillis().toString(),
                name = _inviteInput.value,
                detail = "Invitación enviada",
                status = "Pendiente"
            )
            _contacts.value = _contacts.value + newContact
            _inviteInput.value = ""
            _isLoading.value = false
            onSuccess()
        }
    }

    fun removeContact(id: String) {
        _contacts.value = _contacts.value.filter { it.id != id }
    }

    fun acceptRequest(id: String) {
        _requests.value = _requests.value.filter { it.id != id }
    }

    fun rejectRequest(id: String) {
        _requests.value = _requests.value.filter { it.id != id }
    }
}
