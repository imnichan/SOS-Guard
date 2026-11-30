package com.example.sosguard.presentation.viewmodel

import android.util.Log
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    val alertsFeed: StateFlow<List<EmergencyAlert>> = combine(
        authRepository.getSavedUser(),
        emergencyRepository.getAlertHistory()
    ) { user, allAlerts ->
        val isContact = user?.role?.trim()?.uppercase() == "CONTACT"
        if (isContact) {
            val contactEmail = user?.email?.trim()?.lowercase() ?: ""
            if (contactEmail.isBlank()) {
                emptyList()
            } else {
                allAlerts.filter { alert ->
                    alert.authorizedContactEmails.lowercase().contains(contactEmail)
                }
            }
        } else {
            val email = user?.email?.trim()?.lowercase() ?: ""
            allAlerts.filter { it.senderEmail.trim().lowercase() == email }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow<EmergencyState>(EmergencyState.Idle)
    val uiState: StateFlow<EmergencyState> = _uiState.asStateFlow()

    private val _currentLocation = MutableStateFlow<LocationData?>(null)
    val currentLocation: StateFlow<LocationData?> = _currentLocation.asStateFlow()

    val isTorchOn: StateFlow<Boolean> = hardwareRepository.getIsTorchOn()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isSosFlashing: StateFlow<Boolean> = hardwareRepository.getIsSosFlashing()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val gForce: StateFlow<Float> = hardwareRepository.getGForce()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1.0f)

    private var countdownJob: Job? = null
    private var fallJob: Job? = null
    private val notifiedAlertIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            authRepository.getSavedUser().collect { user ->
                val role = user?.role?.trim()?.uppercase()
                if (role == "CONTACT") {
                    fallJob?.cancel()
                    fallJob = null
                    hardwareRepository.stopFallDetection()
                    hardwareRepository.turnOffFlashlight()
                    _uiState.value = EmergencyState.Idle
                    refreshAlertsAndNotify(user.email)
                } else if (role == "PROTECTED") {
                    if (fallJob == null || fallJob?.isActive != true) {
                        fallJob = launch {
                            hardwareRepository.observeFallEvents().collect {
                                if (_uiState.value is EmergencyState.Monitoring || _uiState.value is EmergencyState.Idle) {
                                    startCountdown()
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sondeo continuo cada 5 segundos en Dispatchers.IO leyendo el usuario actual desde DataStore
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val user = authRepository.getSavedUser().firstOrNull()
                if (user?.role?.trim()?.uppercase() == "CONTACT") {
                    refreshAlertsAndNotify(user.email)
                }
                delay(5000L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        turnOffFlashlight()
    }

    fun startMonitoring() {
        viewModelScope.launch {
            val user = authRepository.getSavedUser().firstOrNull()
            if (user?.role?.trim()?.uppercase() == "CONTACT") {
                hardwareRepository.stopFallDetection()
                hardwareRepository.turnOffFlashlight()
                return@launch
            }
            hardwareRepository.startFallDetection()
            _uiState.value = EmergencyState.Monitoring
        }
    }

    fun stopMonitoring() {
        hardwareRepository.stopFallDetection()
        if (_uiState.value is EmergencyState.Monitoring) {
            _uiState.value = EmergencyState.Idle
        }
    }

    fun startCountdown() {
        if (currentUser.value?.role?.trim()?.uppercase() == "CONTACT") return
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
        if (currentUser.value?.role?.trim()?.uppercase() == "CONTACT") return
        countdownJob?.cancel()
        countdownJob = null
        viewModelScope.launch(Dispatchers.IO) {
            val alert = triggerEmergencyUseCase("¡Emergencia activada desde SOS Guard!")
            withContext(Dispatchers.Main) {
                _uiState.value = EmergencyState.Active(alert)
            }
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
        if (currentUser.value?.role?.trim()?.uppercase() == "CONTACT") return
        hardwareRepository.simulateFall()
        startCountdown()
    }

    fun markAlertAsAttended(alertId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                emergencyRepository.markAlertAsAttended(alertId)
                refreshAlerts()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun refreshAlerts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val user = authRepository.getSavedUser().firstOrNull()
                if (user?.role?.trim()?.uppercase() == "CONTACT") {
                    refreshAlertsAndNotify(user.email)
                } else {
                    emergencyRepository.fetchActiveAlertsFromRemote()
                    refreshLocation()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun refreshAlertsAndNotify(contactEmail: String) = withContext(Dispatchers.IO) {
        try {
            val result = emergencyRepository.fetchActiveAlertsFromRemote()
            result.onSuccess { alerts ->
                val emailLower = contactEmail.trim().lowercase()
                Log.d("SOS_POLL", "Evaluando ${alerts.size} alertas para contacto: $emailLower")
                for (alert in alerts) {
                    val authorized = alert.authorizedContactEmails.lowercase()
                    val isAuthorized = emailLower.isNotBlank() && authorized.contains(emailLower)
                    val isActive = alert.status.equals("ACTIVE", ignoreCase = true)

                    if (isAuthorized && isActive && !notifiedAlertIds.contains(alert.id)) {
                        notifiedAlertIds.add(alert.id)
                        withContext(Dispatchers.Main) {
                            notificationHelper.showEmergencyNotification(alert)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SOS_POLL", "Error en polling de contacto", e)
        }
    }

    fun refreshLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = hardwareRepository.getCurrentLocation()
            withContext(Dispatchers.Main) {
                _currentLocation.value = loc
            }
        }
    }
}
