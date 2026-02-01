package com.example.gawean.data.model

data class JobApplicantsResponse(
    val success: Boolean,
    val message: String,
    val data: List<JobApplicant>? = null
)

data class UpdateApplicantStatusResponse(
    val success: Boolean,
    val message: String,
    val data: JobApplicant
)

data class JobApplicant(
    val id: Int,
    val user_id: Int,
    val nama: String,
    val email: String,
    val nomor_telepon: String?,
    val foto_profile: String?,
    val alamat: String?,
    val status: String,
    val applied_at: String
)
