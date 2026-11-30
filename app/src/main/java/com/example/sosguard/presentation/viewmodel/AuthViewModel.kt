package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.domain.model.User
import com.example.sosguard.domain.repository.AuthRepository
import com.example.sosguard.domain.repository.HardwareRepository
import com.example.sosguard.domain.usecase.LoginUseCase
import com.example.sosguard.domain.usecase.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val authRepository: AuthRepository,
    private val hardwareRepository: HardwareRepository
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.getSavedUser()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _isSessionLoading = MutableStateFlow(true)
    val isSessionLoading: StateFlow<Boolean> = _isSessionLoading.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.getSavedUser().firstOrNull()
            _isSessionLoading.value = false
        }
    }

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun login(
        email: String,
        password: String,
        onSuccess: (User) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = loginUseCase(email, password)
            _isLoading.value = false

            result.onSuccess { user ->
                onSuccess(user)
            }.onFailure { exception ->
                onError(exception.message ?: "Error al iniciar sesión")
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        role: String,
        onSuccess: (User) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = registerUseCase(name, email, password, role)
            _isLoading.value = false

            result.onSuccess { user ->
                onSuccess(user)
            }.onFailure { exception ->
                onError(exception.message ?: "Error en el registro")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                hardwareRepository.turnOffFlashlight()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            authRepository.logout()
        }
    }
}
