package com.example.gawean.data.model

data class JobRequest(
    val title: String,
    val lokasi_kerja: String,
    val tipe: String, // "onsite" or "remote"
    val jumlah_lowongan: Int,
    val bidang: String,
    val skill_yang_dibutuhkan: String,
    val gaji: String? = null,
    val jadwal_kerja: String? = null,
    val jam_kerja: String? = null,
    val deskripsi: String? = null
)

