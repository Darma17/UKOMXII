package com.example.gawean.data.model

data class CompanyJobsListResponse(
    val success: Boolean,
    val message: String?,
    val data: List<CompanyJobItem>?
)

data class CompanyJobItem(
    val id: Int,
    val title: String,
    val lokasi_kerja: String,
    val tipe: String,
    val jumlah_lowongan: Int,
    val bidang: String,
    val skill_yang_dibutuhkan: String,
    val gaji: String,
    val jadwal_kerja: String,
    val jam_kerja: String,
    val deskripsi: String,
    val total_applicants: Int,
    val created_at: String
)
