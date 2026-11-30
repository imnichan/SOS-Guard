package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.domain.usecase.SendContactFormUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val sendContactFormUseCase: SendContactFormUseCase
) : ViewModel() {

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    fun sendContactForm(
        name: String,
        email: String,
        message: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isSending.value = true
            val result = sendContactFormUseCase(name, email, message)
            _isSending.value = false

            result.onSuccess {
                onSuccess()
            }.onFailure { exception ->
                onError(exception.message ?: "Error al enviar el formulario")
            }
        }
    }
}
