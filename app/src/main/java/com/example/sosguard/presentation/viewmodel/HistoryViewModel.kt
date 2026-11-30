package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.repository.AuthRepository
import com.example.sosguard.domain.repository.EmergencyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val emergencyRepository: EmergencyRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val historyAlerts: StateFlow<List<EmergencyAlert>> = authRepository.getSavedUser()
        .flatMapLatest { user ->
            val isContact = user?.role?.trim()?.uppercase() == "CONTACT"
            if (isContact) {
                emergencyRepository.getAlertHistory()
            } else {
                val email = user?.email ?: ""
                emergencyRepository.getAlertHistoryForUser(email)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                emergencyRepository.refreshAlerts()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
