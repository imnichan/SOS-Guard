package com.example.sosguard.domain.repository

import com.example.sosguard.data.hardware.LocationData
import kotlinx.coroutines.flow.Flow

interface HardwareRepository {
    suspend fun getCurrentLocation(): LocationData?
    fun observeFallEvents(): Flow<Unit>
    fun startFallDetection()
    fun stopFallDetection()
    fun simulateFall()
    fun setTorch(enabled: Boolean)
    fun startSosFlashing()
    fun stopSosFlashing()
    fun turnOffFlashlight()
    fun toggleTorch()
    fun getIsTorchOn(): Flow<Boolean>
    fun getIsSosFlashing(): Flow<Boolean>
    fun getGForce(): Flow<Float>
}
