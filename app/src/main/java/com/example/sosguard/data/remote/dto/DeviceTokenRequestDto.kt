package com.example.sosguard.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DeviceTokenRequestDto(
    @SerializedName("fcm_token") val fcmToken: String
)
