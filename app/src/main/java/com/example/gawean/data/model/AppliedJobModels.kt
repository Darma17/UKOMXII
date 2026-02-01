package com.example.gawean.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request untuk POST /api/user/applied
 */
data class ApplyJobRequest(
    @SerializedName("job_id")
    val jobId: Int
)

/**
 * Response untuk POST /api/user/applied
 */
data class ApplyJobResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: AppliedJobData?
)

/**
 * Response untuk GET /api/user/applied
 */
data class AppliedJobListResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: List<AppliedJobData>?
)

/**
 * Response untuk GET /api/user/applied/check/{jobId}
 */
data class AppliedCheckResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("data")
    val data: AppliedCheckData?
)

data class AppliedCheckData(
    @SerializedName("is_applied")
    val isApplied: Boolean,

    @SerializedName("status")
    val status: String?,

    @SerializedName("applied_id")
    val appliedId: Int?
)

/**
 * Response untuk GET /api/user/applied/count
 */
data class AppliedCountResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("data")
    val data: AppliedCountData?
)

data class AppliedCountData(
    @SerializedName("count")
    val count: Int,

    @SerializedName("max_limit")
    val maxLimit: Int,

    @SerializedName("remaining")
    val remaining: Int
)

/**
 * Data untuk Applied Job
 */
data class AppliedJobData(
    @SerializedName("id")
    val id: Int,

    @SerializedName("job_id")
    val jobId: Int,

    @SerializedName("status")
    val status: String,

    @SerializedName("job")
    val job: AppliedJobInfo?,

    @SerializedName("applied_at")
    val appliedAt: String?
)

data class AppliedJobInfo(
    @SerializedName("id")
    val id: Int,

    @SerializedName("title")
    val title: String,

    @SerializedName("nama_perusahaan")
    val namaPerusahaan: String?,

    @SerializedName("foto_perusahaan")
    val fotoPerusahaan: String?,

    @SerializedName("lokasi")
    val lokasi: String?,

    @SerializedName("tipe")
    val tipe: String?,

    @SerializedName("gaji")
    val gaji: String?,

    @SerializedName("bidang")
    val bidang: String?,

    @SerializedName("deskripsi")
    val deskripsi: String?
)

