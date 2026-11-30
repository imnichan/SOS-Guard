package com.example.sosguard.data.remote

import com.example.sosguard.data.dto.EmergencyAlertDto
import com.example.sosguard.data.dto.EmergencyContactDto
import com.example.sosguard.data.remote.dto.AuthResponseDto
import com.example.sosguard.data.remote.dto.ContactRequestDto
import com.example.sosguard.data.remote.dto.DeviceTokenRequestDto
import com.example.sosguard.data.remote.dto.LoginRequestDto
import com.example.sosguard.data.remote.dto.RegisterRequestDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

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

    @GET("alerts")
    suspend fun getAlertsRawResponse(): Response<ResponseBody>

    @PATCH("alerts/{id}/attend")
    suspend fun markAlertAsAttended(
        @Path("id") alertId: String
    ): Response<ResponseBody>

    @PATCH("alerts/{id}")
    suspend fun updateAlertStatus(
        @Path("id") alertId: String,
        @Body body: Map<String, String>
    ): Response<ResponseBody>

    @GET("alerts")
    suspend fun getActiveAlerts(): List<EmergencyAlertDto> {
        return emptyList()
    }

    @GET("emergency-contacts")
    suspend fun getEmergencyContacts(): List<EmergencyContactDto>

    @POST("emergency-contacts")
    suspend fun addEmergencyContact(
        @Body contact: EmergencyContactDto
    ): EmergencyContactDto

    @POST("contact")
    suspend fun sendContactForm(
        @Body request: ContactRequestDto
    ): Response<Unit>

    @POST("devices")
    suspend fun registerDeviceToken(
        @Body request: DeviceTokenRequestDto
    ): Response<Unit>
}
