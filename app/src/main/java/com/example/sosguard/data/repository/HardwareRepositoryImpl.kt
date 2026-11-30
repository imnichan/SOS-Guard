package com.example.sosguard.data.repository

import com.example.sosguard.data.hardware.FallDetectorSensor
import com.example.sosguard.data.hardware.FlashlightController
import com.example.sosguard.data.hardware.LocationData
import com.example.sosguard.data.hardware.LocationDataSource
import com.example.sosguard.domain.repository.HardwareRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HardwareRepositoryImpl @Inject constructor(
    private val locationDataSource: LocationDataSource,
    private val fallDetectorSensor: FallDetectorSensor,
    private val flashlightController: FlashlightController
) : HardwareRepository {

    override suspend fun getCurrentLocation(): LocationData? {
        return locationDataSource.getCurrentLocation()
    }

    override fun observeFallEvents(): Flow<Unit> {
        return fallDetectorSensor.fallEvents
    }

    override fun startFallDetection() {
        fallDetectorSensor.startListening()
    }

    override fun stopFallDetection() {
        fallDetectorSensor.stopListening()
    }

    override fun simulateFall() {
        fallDetectorSensor.simulateFall()
    }

    override fun setTorch(enabled: Boolean) {
        flashlightController.setTorch(enabled)
    }

    override fun startSosFlashing() {
        flashlightController.startSosFlashing()
    }

    override fun stopSosFlashing() {
        flashlightController.stopSosFlashing()
    }

    override fun turnOffFlashlight() {
        flashlightController.turnOff()
    }

    override fun toggleTorch() {
        flashlightController.toggleTorch()
    }

    override fun getIsTorchOn(): Flow<Boolean> {
        return flashlightController.isTorchOn
    }

    override fun getIsSosFlashing(): Flow<Boolean> {
        return flashlightController.isSosFlashing
    }

    override fun getGForce(): Flow<Float> {
        return fallDetectorSensor.gForceState
    }
}
