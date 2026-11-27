package com.example.sosguard.ui

import androidx.lifecycle.ViewModel
import com.example.sosguard.domain.repository.EmergencyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class EmergencyViewModel @Inject constructor(
    private val repository: EmergencyRepository
) : ViewModel()
