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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val triggerEmergencyUseCase: TriggerEmergencyUseCase,
    private val hardwareRepository: HardwareRepository,
    private val authRepository: AuthRepository,
    private val emergencyRepository: EmergencyRepository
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
        val contactEmail = user?.email?.lowercase() ?: ""
        if (contactEmail.isBlank()) {
            emptyList()
        } else {
            allAlerts.filter { alert ->
                val authorized = alert.authorizedContactEmails.lowercase()
                authorized.contains(contactEmail)
            }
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

    init {
        viewModelScope.launch {
            hardwareRepository.observeFallEvents().collect {
                if (_uiState.value is EmergencyState.Monitoring || _uiState.value is EmergencyState.Idle) {
                    startCountdown()
                }
            }
        }
        refreshLocation()
    }

    override fun onCleared() {
        super.onCleared()
        try {
            hardwareRepository.turnOffFlashlight()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun startMonitoring() {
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

    fun simulateFall() {
        hardwareRepository.simulateFall()
        startCountdown()
    }

    fun refreshLocation() {
        viewModelScope.launch {
            val loc = hardwareRepository.getCurrentLocation()
            _currentLocation.value = loc
        }
    }
}
