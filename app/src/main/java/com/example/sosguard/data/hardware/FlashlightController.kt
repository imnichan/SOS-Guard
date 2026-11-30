package com.example.sosguard.data.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FlashlightController @Inject constructor(
    @ApplicationContext context: Context
) {

    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val cameraId: String? by lazy {
        try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _isSosFlashing = MutableStateFlow(false)
    val isSosFlashing: StateFlow<Boolean> = _isSosFlashing.asStateFlow()

    private var flashingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    fun setTorch(enabled: Boolean) {
        val manager = cameraManager ?: return
        val id = cameraId ?: return
        try {
            manager.setTorchMode(id, enabled)
            _isTorchOn.value = enabled
        } catch (e: Exception) {
            e.printStackTrace()
            _isTorchOn.value = false
        }
    }

    fun startSosFlashing() {
        if (_isSosFlashing.value) return
        if (cameraId == null) return

        _isSosFlashing.value = true

        flashingJob?.cancel()
        flashingJob = scope.launch {
            try {
                while (isActive && _isSosFlashing.value) {
                    repeat(3) {
                        setTorch(true)
                        delay(200)
                        setTorch(false)
                        delay(200)
                    }
                    delay(400)

                    repeat(3) {
                        setTorch(true)
                        delay(600)
                        setTorch(false)
                        delay(200)
                    }
                    delay(400)

                    repeat(3) {
                        setTorch(true)
                        delay(200)
                        setTorch(false)
                        delay(200)
                    }
                    delay(1200)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                setTorch(false)
                _isSosFlashing.value = false
            }
        }
    }

    fun stopSosFlashing() {
        _isSosFlashing.value = false
        flashingJob?.cancel()
        flashingJob = null
        scope.launch {
            setTorch(false)
        }
    }

    fun turnOff() {
        stopSosFlashing()
        setTorch(false)
    }

    fun toggleTorch() {
        if (_isSosFlashing.value) {
            stopSosFlashing()
        } else {
            setTorch(!_isTorchOn.value)
        }
    }
}
