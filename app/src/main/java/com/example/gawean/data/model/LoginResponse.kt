package com.example.gawean.data.model

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val data: LoginData?,
    val errors: Map<String, List<String>>?
)

data class LoginData(
    val email: String,
    val otp_expires_in: String
)

