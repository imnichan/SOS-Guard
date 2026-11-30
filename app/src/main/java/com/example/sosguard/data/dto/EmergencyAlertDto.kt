package com.example.sosguard.data.dto

import com.google.gson.annotations.SerializedName

data class EmergencyAlertDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("timestamp")
    val timestamp: Long? = null,
    @SerializedName("latitude")
    val latitude: Double? = null,
    @SerializedName("longitude")
    val longitude: Double? = null,
    @SerializedName("maps_url", alternate = ["mapsUrl"])
    val mapsUrl: String? = null,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("sender_name", alternate = ["senderName"])
    val senderName: String? = null,
    @SerializedName("sender_email", alternate = ["senderEmail"])
    val senderEmail: String? = null,
    @SerializedName("authorized_contact_emails", alternate = ["authorizedContactEmails"])
    val authorizedContactEmails: String? = null
)
