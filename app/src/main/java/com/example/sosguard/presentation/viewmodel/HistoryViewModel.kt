package com.example.sosguard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.usecase.GetEmergencyHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    getEmergencyHistoryUseCase: GetEmergencyHistoryUseCase
) : ViewModel() {

    val historyAlerts: StateFlow<List<EmergencyAlert>> = getEmergencyHistoryUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
