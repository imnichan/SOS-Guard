package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.data.hardware.LocationData
import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.model.User
import com.example.sosguard.domain.repository.AuthRepository
import com.example.sosguard.domain.repository.EmergencyRepository
import com.example.sosguard.domain.repository.HardwareRepository
import com.example.sosguard.domain.usecase.TriggerEmergencyUseCase
import com.example.sosguard.ui.EmergencyState
import com.example.sosguard.util.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val triggerEmergencyUseCase: TriggerEmergencyUseCase,
    private val hardwareRepository: HardwareRepository,
    private val authRepository: AuthRepository,
    private val emergencyRepository: EmergencyRepository,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.getSavedUser()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val alertsFeed: StateFlow<List<EmergencyAlert>> = combine(
        authRepository.getSavedUser(),
        emergencyRepository.getAlertHistory()
    ) { user, allAlerts ->
        val isContact = user?.role?.trim()?.uppercase() == "CONTACT"
        if (isContact) {
            val contactEmail = user?.email?.lowercase() ?: ""
            if (contactEmail.isBlank()) {
                emptyList()
            } else {
                allAlerts.filter { alert ->
                    val authorized = alert.authorizedContactEmails.lowercase()
                    authorized.contains(contactEmail)
                }
            }
        } else {
            // Protected user sees their own sent alerts
            val email = user?.email?.lowercase() ?: ""
            allAlerts.filter { it.senderEmail.lowercase() == email }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow<EmergencyState>(EmergencyState.Idle)
    val uiState: StateFlow<EmergencyState> = _uiState.asStateFlow()

    private val _currentLocation = MutableStateFlow<LocationData?>(null)
    val currentLocation: StateFlow<LocationData?> = _currentLocation.asStateFlow()

    val isTorchOn: StateFlow<Boolean> = hardwareRepository.getIsTorchOn()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isSosFlashing: StateFlow<Boolean> = hardwareRepository.getIsSosFlashing()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val gForce: StateFlow<Float> = hardwareRepository.getGForce()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)

    private var countdownJob: Job? = null
    private val notifiedAlertIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val user = currentUser.value
            if (user?.role?.trim()?.uppercase() == "CONTACT") {
                hardwareRepository.stopFallDetection()
                hardwareRepository.turnOffFlashlight()
            } else {
                hardwareRepository.observeFallEvents().collect {
                    if (_uiState.value is EmergencyState.Monitoring || _uiState.value is EmergencyState.Idle) {
                        startCountdown()
                    }
                }
            }
        }
        refreshAlerts()

        // 5-second polling for CONTACT role
        viewModelScope.launch {
            while (isActive) {
                delay(5000L)
                val user = currentUser.value
                if (user?.role?.trim()?.uppercase() == "CONTACT") {
                    refreshAlertsAndNotify(user.email)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        turnOffFlashlight()
    }

    fun startMonitoring() {
        val user = currentUser.value
        if (user?.role?.trim()?.uppercase() == "CONTACT") {
            stopMonitoring()
            turnOffFlashlight()
            return
        }
        hardwareRepository.startFallDetection()
        _uiState.value = EmergencyState.Monitoring
    }

    fun stopMonitoring() {
        hardwareRepository.stopFallDetection()
        if (_uiState.value is EmergencyState.Monitoring) {
            _uiState.value = EmergencyState.Idle
        }
    }

    fun startCountdown() {
        val user = currentUser.value
        if (user?.role?.trim()?.uppercase() == "CONTACT") return
        if (_uiState.value is EmergencyState.Countdown || _uiState.value is EmergencyState.Active) return

        countdownJob?.cancel()
        _uiState.value = EmergencyState.Countdown(10)

        countdownJob = viewModelScope.launch {
            for (seconds in 10 downTo 1) {
                _uiState.value = EmergencyState.Countdown(seconds)
                delay(1000)
            }
            executeTriggerEmergency()
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        hardwareRepository.stopSosFlashing()
        _uiState.value = EmergencyState.Monitoring
    }

    fun executeTriggerEmergency() {
        val user = currentUser.value
        if (user?.role?.trim()?.uppercase() == "CONTACT") return
        countdownJob?.cancel()
        countdownJob = null
        viewModelScope.launch {
            val alert = triggerEmergencyUseCase("¡Emergencia activada desde SOS Guard!")
            _uiState.value = EmergencyState.Active(alert)
        }
    }

    fun resetToMonitoring() {
        countdownJob?.cancel()
        countdownJob = null
        hardwareRepository.stopSosFlashing()
        _uiState.value = EmergencyState.Monitoring
    }

    fun toggleTorch() {
        hardwareRepository.toggleTorch()
    }

    fun turnOffFlashlight() {
        try {
            hardwareRepository.turnOffFlashlight()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun simulateFall() {
        val user = currentUser.value
        if (user?.role?.trim()?.uppercase() == "CONTACT") return
        hardwareRepository.simulateFall()
        startCountdown()
    }

    fun refreshAlerts() {
        viewModelScope.launch {
            try {
                val user = currentUser.value
                if (user?.role?.trim()?.uppercase() == "CONTACT") {
                    refreshAlertsAndNotify(user.email)
                } else {
                    emergencyRepository.fetchActiveAlertsFromRemote()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            refreshLocation()
        }
    }

    private fun refreshAlertsAndNotify(contactEmail: String) {
        viewModelScope.launch {
            try {
                val result = emergencyRepository.fetchActiveAlertsFromRemote()
                result.onSuccess { alerts ->
                    val emailLower = contactEmail.lowercase()
                    for (alert in alerts) {
                        val authorized = alert.authorizedContactEmails.lowercase()
                        if (authorized.contains(emailLower) && alert.status.equals("ACTIVE", ignoreCase = true) && !notifiedAlertIds.contains(alert.id)) {
                            notifiedAlertIds.add(alert.id)
                            notificationHelper.showEmergencyNotification(
                                title = "🚨 Alerta SOS de ${alert.senderName}",
                                message = "${alert.message} (Ubicación disponible)",
                                notificationId = alert.id.hashCode()
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun refreshLocation() {
        viewModelScope.launch {
            val loc = hardwareRepository.getCurrentLocation()
            _currentLocation.value = loc
        }
    }
}
