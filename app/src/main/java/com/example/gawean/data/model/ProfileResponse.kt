package com.example.gawean.data.model

/**
 * Response model untuk GET /user/profile
 */
data class ProfileResponse(
    val success: Boolean,
    val message: String?,
    val data: ProfileData?
)

data class ProfileData(
    val user: ProfileUser,
    val user_profile: UserProfileData?,
    val has_profile: Boolean
)

data class ProfileUser(
    val id: Int,
    val nama: String,
    val email: String,
    val nomor_telepon: String?,
    val foto_profile: String?,
    val alamat: String?
)

data class UserProfileData(
    val id: Int,
    val cv: String?,
    val ijazah_terakhir: String?,
    val ktp: String?,
    val portofolio: String?,
    val certificates: List<CertificateData>?
)

data class CertificateData(
    val id: Int,
    val file_name: String,
    val file_url: String
)

/**
 * Response model untuk POST /user/profile (update profile)
 */
data class UpdateProfileResponse(
    val success: Boolean,
    val message: String?,
    val data: UpdateProfileData?,
    val errors: Map<String, List<String>>?
)

data class UpdateProfileData(
    val user: ProfileUser,
    val user_profile: UserProfileData?
)

