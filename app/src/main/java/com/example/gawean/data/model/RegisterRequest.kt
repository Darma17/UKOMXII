package com.example.gawean.data.model

data class RegisterRequest(
    val nama: String,
    val email: String,
    val nomor_telepon: String,
    val password: String,
    val alamat: String?
)

