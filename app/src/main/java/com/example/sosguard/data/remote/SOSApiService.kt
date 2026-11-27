package com.example.sosguard.data.remote

import com.example.sosguard.data.dto.EmergencyAlertDto
import com.example.sosguard.data.remote.dto.AuthResponseDto
import com.example.sosguard.data.remote.dto.ContactRequestDto
import com.example.sosguard.data.remote.dto.DeviceTokenRequestDto
import com.example.sosguard.data.remote.dto.LoginRequestDto
import com.example.sosguard.data.remote.dto.RegisterRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface SOSApiService {

    @POST("login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<AuthResponseDto>

    @POST("register")
    suspend fun register(
        @Body request: RegisterRequestDto
    ): Response<AuthResponseDto>

    @POST("alerts")
    suspend fun sendEmergencyAlert(
        @Body alertDto: EmergencyAlertDto
    ): Response<EmergencyAlertDto>

    @POST("contact")
    suspend fun sendContactForm(
        @Body request: ContactRequestDto
    ): Response<Unit>

    @POST("devices")
    suspend fun registerDeviceToken(
        @Body request: DeviceTokenRequestDto
    ): Response<Unit>
}
