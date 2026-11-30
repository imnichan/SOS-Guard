package com.example.sosguard.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("role") val role: String? = null
)

data class AuthResponseDto(
    @SerializedName("token") val token: String? = null,
    @SerializedName("accessToken") val accessToken: String? = null,
    @SerializedName("user") val user: UserDto? = null,
    @SerializedName("id") val rootId: String? = null,
    @SerializedName("name") val rootName: String? = null,
    @SerializedName("email") val rootEmail: String? = null,
    @SerializedName("role") val rootRole: String? = null
) {
    val jwtToken: String? get() = token ?: accessToken
    val userId: String? get() = user?.id ?: rootId
    val userName: String? get() = user?.name ?: rootName
    val userEmail: String? get() = user?.email ?: rootEmail
    val userRole: String get() {
        val rawRole = user?.role ?: rootRole ?: "PROTECTED"
        return if (rawRole.trim().equals("CONTACT", ignoreCase = true)) "CONTACT" else "PROTECTED"
    }
}
