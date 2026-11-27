package com.example.sosguard.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ContactRequestDto(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("message") val message: String,
    @SerializedName("subject") val subject: String
)
