package com.example.gawean.data.model

data class JobStoreResponse(
    val success: Boolean,
    val message: String,
    val data: JobStoreData? = null
)

data class JobStoreData(
    val id: Int,
    val title: String,
    val lokasi_kerja: String,
    val tipe: String,
    val jumlah_lowongan: Int,
    val bidang: String,
    val skill_yang_dibutuhkan: String,
    val gaji: String?,
    val jadwal_kerja: String?,
    val jam_kerja: String?,
    val deskripsi: String?,
    val user_id: Int,
    val created_at: String,
    val updated_at: String
)
