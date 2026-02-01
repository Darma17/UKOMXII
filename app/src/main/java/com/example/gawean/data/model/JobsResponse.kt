package com.example.gawean.data.model

/**
 * Response model untuk GET /jobs
 */
data class JobsResponse(
    val success: Boolean,
    val message: String?,
    val data: List<JobData>?
)

/**
 * Data model untuk setiap item job dari API
 */
data class JobData(
    val id: Int,
    val title: String,
    val nama_perusahaan: String,
    val foto_perusahaan: String?,
    val tipe: String,
    val lokasi: String?,
    val gaji: String?
)

