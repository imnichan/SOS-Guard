package com.example.sosguard.domain.usecase

import com.example.sosguard.domain.model.EmergencyAlert
import com.example.sosguard.domain.repository.EmergencyRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetEmergencyHistoryUseCase @Inject constructor(
    private val emergencyRepository: EmergencyRepository
) {
    operator fun invoke(): Flow<List<EmergencyAlert>> {
        return emergencyRepository.getAlertHistory()
    }
}
