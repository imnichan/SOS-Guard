package com.example.sosguard.data.dto

import com.example.sosguard.domain.model.EmergencyContact
import com.google.gson.annotations.SerializedName

data class EmergencyContactDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("email")
    val email: String? = null,
    @SerializedName("phone_number")
    val phoneNumber: String? = null,
    @SerializedName("relationship")
    val relationship: String? = null
)

fun EmergencyContactDto.toDomain(): EmergencyContact {
    return EmergencyContact(
        id = this.id ?: "",
        name = this.name ?: "",
        email = this.email ?: "",
        phoneNumber = this.phoneNumber ?: "",
        relationship = this.relationship ?: "Respuesta"
    )
}

fun EmergencyContact.toDto(): EmergencyContactDto {
    return EmergencyContactDto(
        id = this.id,
        name = this.name,
        email = this.email,
        phoneNumber = this.phoneNumber,
        relationship = this.relationship
    )
}
