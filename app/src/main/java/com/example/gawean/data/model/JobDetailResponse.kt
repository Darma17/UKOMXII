package com.example.gawean.data.model

import com.google.gson.annotations.SerializedName

/**
 * Response for GET /api/jobs/{id}
 */
data class JobDetailResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: JobDetailData?
)

data class JobDetailData(
    @SerializedName("id")
    val id: Int,

    @SerializedName("title")
    val title: String,

    @SerializedName("nama_perusahaan")
    val namaPerusahaan: String?,

    @SerializedName("foto_perusahaan")
    val fotoPerusahaan: String?,

    @SerializedName("tipe")
    val tipe: String?,

    @SerializedName("lokasi")
    val lokasi: String?,

    @SerializedName("gaji")
    val gaji: String?,

    @SerializedName("bidang")
    val bidang: String?,

    @SerializedName("jumlah_lowongan")
    val jumlahLowongan: Int?,

    @SerializedName("skill_yang_dibutuhkan")
    val skillYangDibutuhkan: String?,

    @SerializedName("jadwal_kerja")
    val jadwalKerja: String?,

    @SerializedName("jam_kerja")
    val jamKerja: String?,

    @SerializedName("deskripsi")
    val deskripsi: String?,

    @SerializedName("created_at")
    val createdAt: String?,

    @SerializedName("perusahaan")
    val perusahaan: CompanyData?
)

data class CompanyData(
    @SerializedName("id")
    val id: Int,

    @SerializedName("nama")
    val nama: String?,

    @SerializedName("email")
    val email: String?,

    @SerializedName("nomor_telepon")
    val nomorTelepon: String?,

    @SerializedName("alamat")
    val alamat: String?,

    @SerializedName("foto_profile")
    val fotoProfile: String?,

    @SerializedName("company_profile")
    val companyProfile: CompanyProfileData?
)

data class CompanyProfileData(
    @SerializedName("deskripsi")
    val deskripsi: String?,

    @SerializedName("website")
    val website: String?
)

