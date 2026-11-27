package com.example.sosguard.data.remote

import com.example.sosguard.data.dto.EmergencyAlertDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface EmergencyApi {
    @POST("api/emergency/alert")
    suspend fun sendEmergencyAlert(
        @Body alertDto: EmergencyAlertDto
    ): Response<EmergencyAlertDto>
}
