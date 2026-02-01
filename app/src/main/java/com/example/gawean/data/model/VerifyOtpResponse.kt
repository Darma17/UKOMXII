package com.example.gawean.data.model

data class VerifyOtpResponse(
    val success: Boolean,
    val message: String,
    val data: VerifyOtpData?
)

data class VerifyOtpData(
    val user: UserData?,
    val token: String?,
    val token_type: String?
)

data class UserData(
    val id: Int,
    val nama: String,
    val email: String,
    val nomor_telepon: String?,
    val foto_profile: String?,
    val alamat: String?,
    val role: String
)

