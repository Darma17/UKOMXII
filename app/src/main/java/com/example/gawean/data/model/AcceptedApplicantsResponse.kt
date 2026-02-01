package com.example.gawean.data.model

data class AcceptedApplicantsResponse(
    val success: Boolean,
    val message: String,
    val data: List<AcceptedApplicantItem>? = null
)

data class AcceptedApplicantItem(
    val id: Int,
    val user_id: Int,
    val nama: String,
    val email: String,
    val nomor_telepon: String?,
    val alamat: String?,
    val cv: String?,
    val ktp: String?,
    val ijazah_terakhir: String?,
    val portfolio_link: String?,
    val accepted_at: String?
)

