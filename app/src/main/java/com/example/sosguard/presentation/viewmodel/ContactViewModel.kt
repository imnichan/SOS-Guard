package com.example.sosguard.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.domain.repository.AuthRepository
import com.example.sosguard.domain.repository.EmergencyRepository
import com.example.sosguard.domain.usecase.SendContactFormUseCase
import com.example.sosguard.util.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val sendContactFormUseCase: SendContactFormUseCase,
    private val emergencyRepository: EmergencyRepository,
    private val authRepository: AuthRepository,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val notifiedAlertIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(5000L)
                getActiveAlerts()
            }
        }
    }

    private fun getActiveAlerts() {
        viewModelScope.launch {
            try {
                val result = emergencyRepository.fetchActiveAlertsFromRemote()
                result.onSuccess { alerts ->
                    Log.d("SOS_CONTACT", "Alertas recibidas: ${alerts.size}")
                    val user = authRepository.getSavedUser().firstOrNull()
                    val contactEmail = user?.email?.lowercase() ?: ""

                    for (alert in alerts) {
                        val authorized = alert.authorizedContactEmails.lowercase()
                        val isForMe = contactEmail.isNotBlank() && authorized.contains(contactEmail)

                        if (isForMe && !notifiedAlertIds.contains(alert.id)) {
                            notifiedAlertIds.add(alert.id)
                            notificationHelper.showEmergencyNotification(
                                title = "🚨 ALERTA SOS DE ${alert.senderName.uppercase()}",
                                message = "${alert.message} • Ubicación: ${alert.latitude}, ${alert.longitude}",
                                alertId = alert.id
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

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
