package com.example.gawean.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request body untuk toggle favorite
 * { "job_id": Int }
 */
data class FavoriteToggleRequest(
    @SerializedName("job_id")
    val jobId: Int
)

/**
 * Response dari toggle favorite
 * {
 *   "success": true,
 *   "message": "Lowongan berhasil ditambahkan/dihapus dari favorit",
 *   "data": {
 *     "is_favorited": true/false,
 *     "favorite": { ... } // optional, hanya saat ditambahkan
 *   }
 * }
 */
data class FavoriteToggleResponse(
    val success: Boolean,
    val message: String? = null,
    val data: FavoriteToggleData? = null
)

/**
 * Data dari response toggle favorite
 */
data class FavoriteToggleData(
    @SerializedName("is_favorited")
    val isFavorited: Boolean
)

/**
 * Response untuk check favorite status
 * {
 *   "success": true,
 *   "data": {
 *     "is_favorited": true/false
 *   }
 * }
 */
data class FavoriteCheckResponse(
    val success: Boolean,
    val data: FavoriteCheckData? = null
)

data class FavoriteCheckData(
    @SerializedName("is_favorited")
    val isFavorited: Boolean
)

/**
 * Response untuk list favorite jobs
 * GET /api/user/favorites
 * {
 *   "success": true,
 *   "message": "Daftar lowongan favorit berhasil diambil",
 *   "data": [
 *     {
 *       "id": 1,
 *       "job_id": 5,
 *       "job": { ... },
 *       "created_at": "..."
 *     }
 *   ]
 * }
 */
data class FavoriteListResponse(
    val success: Boolean,
    val message: String? = null,
    val data: List<FavoriteJobItem>? = null
)

/**
 * Item dalam list favorite
 */
data class FavoriteJobItem(
    val id: Int,
    @SerializedName("job_id")
    val jobId: Int,
    val job: FavoriteJobData? = null,
    @SerializedName("created_at")
    val createdAt: String? = null
)

/**
 * Data job dalam favorite item
 */
data class FavoriteJobData(
    val id: Int,
    val title: String? = null,
    @SerializedName("nama_perusahaan")
    val namaPerusahaan: String? = null,
    @SerializedName("foto_perusahaan")
    val fotoPerusahaan: String? = null,
    val tipe: String? = null,
    val lokasi: String? = null,
    val gaji: String? = null
)

