package com.example.gawean.data.model

data class JobApplicantDetailResponse(
    val success: Boolean,
    val message: String,
    val data: JobApplicantDetail?
)

data class JobApplicantDetail(
    val id: Int,
    val user_id: Int,
    val nama: String,
    val email: String,
    val nomor_telepon: String?,
    val alamat: String?,
    val foto_profile: String?,
    val status: String,
    val applied_at: String,
    val profile: ApplicantProfile?
)

data class ApplicantProfile(
    val cv: String?,
    val ijazah_terakhir: String?,
    val ktp: String?,
    val portfolio_link: String?,
    val certificates: List<ApplicantCertificate>?
)

data class ApplicantCertificate(
    val id: Int,
    val nama_sertifikat: String,
    val file: String?,
    val created_at: String?
)

